package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.LruCache;
import android.widget.TextView;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.ArtworkTrace;
import com.archos.medialib.R;
import com.archos.mediascraper.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import okhttp3.*;
import org.json.*;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

/** Genuine TMDb title logos. All lookup/decode is off the UI thread; playback only reads cache.
 * Text remains the accessibility/fallback title and fixes layout geometry even when artwork loads. */
public final class OfficialTitleArtwork {
    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    /**
     * R218 (owner, 18 Dec: Preparing playback never showed a logo; every showing logged logo false): its cache-only
     * read waited behind Home's logo downloads on IO's two threads, so a logo already on disk missed the 300 ms
     * Preparing playback waits and was left out. Cache-only reads have a queue of their own.
     */
    private static final ExecutorService CACHE = new java.util.concurrent.ThreadPoolExecutor(
        1, 1, 0, java.util.concurrent.TimeUnit.MILLISECONDS, new java.util.concurrent.LinkedBlockingQueue<>());
    /**
     * R243 (19 Dec report: 307 of 559 logo requests never answered, 275 of them for logos held in memory): answers go
     * through the main thread's own queue, never a view's. A view that is rebuilt, recycled or never shown (the
     * neighbouring heroes, prefetches) never ran its queue, so the answer, and its record, vanished.
     */
    private static Handler main;
    /** R243: each view's last answer for the report and tests: logo, none, failed or cancelled. */
    private static final Map<TextView, String> ANSWERS = Collections.synchronizedMap(new WeakHashMap<>());

    /** R292: made by the first download, on its worker; making it takes time that Home's first picture was paying. */
    private static final class Web {
        static final OkHttpClient HTTP = new OkHttpClient.Builder()
                                             .connectTimeout(5, TimeUnit.SECONDS)
                                             .readTimeout(7, TimeUnit.SECONDS)
                                             .callTimeout(10, TimeUnit.SECONDS)
                                             .build();
    }

    private static final Map<TextView, String> BOUND = new WeakHashMap<>();
    private static final Map<TextView, Boolean> READY = new WeakHashMap<>();
    private static final Map<TextView, ArtworkTrace> TRACES =
        new WeakHashMap<>();
    private static final LruCache<String, Bitmap> ALIASES =
        new LruCache<String, Bitmap>(8 * 1024 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap image) {
                return image.getAllocationByteCount();
            }
        };

    /** R243: the last answer a view's logo request ended with (logo, none, failed, cancelled), or null if pending. */
    static String answer(TextView view) {
        return ANSWERS.get(view);
    }

    /** R220 / R242: views that show nothing while their logo loads (no name as a stand-in); the logo fades in. */
    private static final Map<TextView, Boolean> QUIET = new WeakHashMap<>();
    static final long FADE_MS = 200;

    /**
     * R220 / R242 (owner, 18 Dec): Details never shows the name while the logo loads. The space stays empty, the logo
     * fades in, and the name shows only once the lookup says there is no logo.
     */
    public static void quietWhileLoading(TextView view) {
        QUIET.put(view, true);
    }

    /** R220 / R242: the logo this view shows, or null when it shows its name. */
    public static Bitmap logoBitmap(TextView view) {
        Drawable foreground = view == null ? null : view.getForeground();
        return foreground instanceof Logo ? ((Logo) foreground).bitmap : null;
    }

    /**
     * R220 / R242: shows a logo another page already has on screen (Home's hero) at once, in the first frame. The
     * request already made for this view goes on and puts the kept copy in its place, with no fade.
     */
    public static void adopt(TextView view, Bitmap logo) {
        if (view == null || logo == null || logo.isRecycled())
            return;
        view.setForeground(logoFor(view, logo, "semantic:featured.title".equals(view.getTag())));
        view.setTextColor(Color.TRANSPARENT);
        ANSWERS.put(view, "logo");
    }

    private static void fadeIn(TextView view, Logo logo) {
        logo.setAlpha(0);
        android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofInt(0, 255);
        fade.setDuration(FADE_MS);
        fade.addUpdateListener(step -> {
            logo.setAlpha((Integer) step.getAnimatedValue());
            view.invalidate();
        });
        fade.start();
    }

    public static boolean readyForFirstFrame(TextView view) {
        return !Boolean.FALSE.equals(READY.get(view));
    }

    private static final LruCache<String, Long> PREFETCHED = new LruCache<>(24);

    public static void prefetch(Context c, Base media) {
        String identity = identity(media) + ":" + Locale.getDefault().getLanguage();
        Long requested = PREFETCHED.get(identity);
        if (requested != null && SystemClock.elapsedRealtime() - requested < 60000)
            return;
        PREFETCHED.put(identity, SystemClock.elapsedRealtime());
        bind(new TextView(c), media, false);
    }

    private static String providerIdentity(Base media) {
        // R51 (11 Dec report): an episode asked for its logo under its file's library number first, then under its
        // show's catalogue number (the swap the owner saw). An episode's logo is its show's: one id, the catalogue's.
        if (media instanceof Episode) {
            long show = showCatalogueId((Episode) media);
            return show > 0 ? "tv/" + show : null;
        }
        if (media instanceof Movie) {
            long id = ((Movie) media).getOnlineId();
            return id > 0 ? "movie/" + id : null;
        }
        if (media instanceof Tvshow) {
            Tvshow show = (Tvshow) media;
            ShowTags tags = show.getShowTags();
            if (tags != null && tags.getOnlineId() > 0)
                return "tv/" + tags.getOnlineId();
            PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
            if (snapshot != null)
                for (PreviewLibraryLoader.Entry entry : snapshot.shows)
                    if (entry.media instanceof Tvshow && ((Tvshow) entry.media).getTvshowId() == show.getTvshowId()
                        && entry.onlineId > 0)
                        return "tv/" + entry.onlineId;
        }
        return null;
    }

    /** The show's catalogue (TMDB) id for an episode, from the library in memory; 0 if unknown. */
    public static long showCatalogueId(Episode episode) {
        PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
        if (snapshot != null)
            for (PreviewLibraryLoader.Entry entry : snapshot.episodes)
                if (entry.media instanceof Video && ((Video) entry.media).getId() == episode.getId()
                    && entry.onlineId > 0)
                    return entry.onlineId;
        return 0;
    }

    /**
     * R45 / R51: binds a logo by its catalogue key ("tv/123", "movie/45") from the cache only, and tells
     * {@code settled} once, on the main thread, when the logo is drawn or known to be absent. The same key bound
     * again makes no new request.
     */
    public static void bindCatalogue(TextView view, String key, Runnable settled) {
        if (key == null || !key.matches("(?:movie|tv)/[1-9][0-9]*")) {
            clear(view);
            if (settled != null)
                settled.run();
            return;
        }
        if (settled != null)
            SETTLED.put(view, settled);
        request(view, key, true, () -> key, null);
        SETTLED_ONCE.put(view, true);
        if (readyForFirstFrame(view))
            settle(view);
    }

    private static final Map<TextView, Runnable> SETTLED = new WeakHashMap<>();

    /** R55: a logo not ready when Preparing playback showed is never drawn later; the binding is dropped. */
    public static void forget(TextView view) {
        BOUND.remove(view);
        SETTLED.remove(view);
    }
    /** Views bound by catalogue key for Preparing playback: one request per play, even when no logo exists. */
    private static final Map<TextView, Boolean> SETTLED_ONCE = new WeakHashMap<>();

    private static void settle(TextView view) {
        Runnable settled = SETTLED.remove(view);
        if (settled != null)
            settled.run();
    }

    private static String identity(Base media) {
        String provider = providerIdentity(media);
        return provider != null ? provider : localIdentity(media);
    }

    private static String localIdentity(Base media) {
        return media instanceof Tvshow ? "show-local:" + ((Tvshow) media).getTvshowId()
            : media instanceof Video ? "video-local:" + ((Video) media).getId()
                                       : media.getName();
    }

    /** Freeze typography at transition time; a late network logo never replaces visible text. */
    public static int cachedRevision(Base media) {
        String provider = providerIdentity(media);
        Bitmap image = provider == null ? null : ALIASES.get(provider + ":" + Locale.getDefault().getLanguage());
        return image == null ? 0 : image.getGenerationId();
    }

    public static void bindStable(TextView view, Base media) {
        clear(view);
        String provider = providerIdentity(media);
        Bitmap bitmap = provider == null ? null : ALIASES.get(provider + ":" + Locale.getDefault().getLanguage());
        if (bitmap != null) {
            view.setForeground(logoFor(view, bitmap, true));
            view.setTextColor(Color.TRANSPARENT);
        }
        READY.put(view, true);
    }

    public static void bindRemote(TextView view, String kind, long id) {
        if (id <= 0 || !("movie".equals(kind) || "tv".equals(kind))) {
            clear(view);
            return;
        }
        String key = kind + "/" + id;
        request(view, key, false, () -> key, null);
    }

    private static final LruCache<String, Bitmap> MEMORY =
        new LruCache<String, Bitmap>(8 * 1024 * 1024) {
            @Override
            protected int sizeOf(String key, Bitmap image) {
                return image.getAllocationByteCount();
            }
        };

    public static void bind(TextView view, Base media, boolean cachedOnly) {
        bind(view, media, cachedOnly, null);
    }

    public static void bind(TextView view, Base media, boolean cachedOnly, Runnable changed) {
        if (media == null) {
            clear(view);
            return;
        }
        String provider = providerIdentity(media), identity = provider != null ? provider : localIdentity(media);
        request(view, identity, cachedOnly, () -> {
            if (provider != null)
                return provider;
            BaseTags tags = media.getFullScraperTags(view.getContext().getApplicationContext());
            if (tags instanceof EpisodeTags)
                tags = ((EpisodeTags) tags).getShowTags();
            return tags == null || tags.getOnlineId() <= 0
                ? null
                : (media instanceof Movie ? "movie/" : "tv/") + tags.getOnlineId();
        }, changed);
    }

    public static void bind(TextView view, VideoDbInfo info) {
        String id = info == null ? null : info.isShow ? info.scraperShowId : info.scraperMovieId;
        if (id == null || !id.matches("[1-9][0-9]*")) {
            clear(view);
            return;
        }
        String key = (info.isShow ? "tv/" : "movie/") + id;
        // R219 (owner, 18 Dec: Wild Scandinavia in the house style in the player): the player asks TMDB when the
        // logo is not kept yet, as Home does; the name gives way to the logo once it arrives.
        request(view, key, false, () -> key, null);
    }

    /** R103: the title logos held in memory go back when the app leaves the screen. */
    public static void release() {
        ALIASES.evictAll();
        MEMORY.evictAll();
    }

    private static void clear(TextView view) {
        ArtworkTrace trace = TRACES.remove(view);
        if (trace != null && !trace.isEnded()) {
            trace.cancelled();
            ANSWERS.put(view, "cancelled");
        }
        BOUND.remove(view);
        READY.put(view, true);
        view.setForeground(null);
        view.setTextColor(0xffffffff);
        houseStyle(view);
    }

    private static final Map<TextView, Boolean> STYLED = new WeakHashMap<>();

    /**
     * A title with no logo, in the house style (RULES §19; owner, 18 Nov 2026, style A Modern block): heavy capitals,
     * white, no glow, two lines at most; a colon title shows the part before the colon small (C's split). The words
     * themselves are never changed, only how they look.
     */
    static void houseStyle(TextView view) {
        view.setAllCaps(true);
        view.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        view.setShadowLayer(0, 0, 0, 0);
        view.setLetterSpacing(.005f);
        view.setMaxLines(2);
        view.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if (STYLED.containsKey(view))
            return;
        STYLED.put(view, true);
        colonSplit(view);
        // A new name set later is split at its next layout (callers set the name after binding).
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> colonSplit(view));
    }

    /** "Father Frost: The Movie": "Father Frost:" small above, "The Movie" large (house style, C's colon split). */
    static void colonSplit(TextView view) {
        CharSequence text = view.getText();
        if (text == null || text instanceof android.text.Spanned
            && ((android.text.Spanned) text).getSpans(0, text.length(), SplitMark.class).length > 0)
            return;
        String plain = text.toString();
        int colon = plain.indexOf(": ");
        if (colon <= 0 || colon + 2 >= plain.length())
            return;
        android.text.SpannableString split = new android.text.SpannableString(plain);
        split.setSpan(new android.text.style.RelativeSizeSpan(.34f), 0, colon + 1, 0);
        split.setSpan(new SplitMark(), 0, plain.length(), 0);
        view.setText(split);
    }

    /** Marks a title already split, so the split is applied once. */
    private static final class SplitMark {
    }

    private static void request(
        TextView view, String identity, boolean cachedOnly, Callable<String> resolve, Runnable changed) {
        String language = Locale.getDefault().getLanguage();
        boolean knownProvider = identity.matches("(?:movie|tv)/[1-9][0-9]*");
        String binding = identity + ":" + language + (knownProvider ? "" : ":" + UUID.randomUUID());
        if (binding.equals(BOUND.get(view)) && (!readyForFirstFrame(view) || view.getForeground() != null
                                                || SETTLED_ONCE.containsKey(view)))
            return;
        clear(view);
        BOUND.put(view, binding);
        long media = 0;
        if (identity.matches("(?:video|show)-local:[0-9]+"))
            try {
                media = Long.parseLong(identity.substring(identity.indexOf(':') + 1));
            } catch (NumberFormatException ignored) {
            }
        if (identity.matches("(?:movie|tv)/[0-9]+"))
            try {
                media = Long.parseLong(identity.substring(identity.indexOf('/') + 1));
            } catch (NumberFormatException ignored) {
            }
        ArtworkTrace trace =
            new ArtworkTrace(media,
                cachedOnly ? "playback_loading" : Diagnostics.artworkSurface(),
                "title_logo", cachedOnly ? "cache_only" : "tmdb");
        TRACES.put(view, trace);
        ANSWERS.remove(view);
        String alias = identity + ":" + language;
        Bitmap existing = knownProvider ? ALIASES.get(alias) : null;
        if (existing != null) {
            view.setForeground(logoFor(view, existing, "semantic:featured.title".equals(view.getTag())));
            view.setTextColor(Color.TRANSPARENT);
            READY.put(view, true);
            trace.ready("memory_alias");
            ANSWERS.put(view, "logo");
            if (changed != null)
                changed.run();
            return;
        }
        READY.put(view, false);
        if (QUIET.containsKey(view))
            view.setTextColor(Color.TRANSPARENT);
        Context app = view.getContext().getApplicationContext();
        WeakReference<TextView> weak = new WeakReference<>(view);
        (cachedOnly ? CACHE : IO).execute(() -> {
            boolean submitted = false;
            String cacheLayer = "memory";
            // R243: why a request ended without a logo, so the report tells "this title has no logo" apart.
            String missing = cachedOnly ? "not_cached" : "no_cached_or_available_logo";
            try {
                String key = resolve.call();
                if (key == null) {
                    missing = "no_catalogue_id";
                    return;
                }
                String diskKey = key.replace('/', '_') + "_" + language;
                Bitmap bitmap = MEMORY.get(diskKey);
                File directory = new File(app.getCacheDir(), "official-title-artwork"),
                     file = new File(directory, diskKey + ".png");
                if (bitmap == null && file.isFile()) {
                    bitmap = BitmapFactory.decodeFile(file.getPath());
                    cacheLayer = "disk";
                }
                if (bitmap != null)
                    bitmap = visibleArtwork(bitmap);
                if (bitmap == null && !cachedOnly) {
                    SharedPreferences cache = app.getSharedPreferences("preview_title_logos", 0);
                    long last = cache.getLong(diskKey, 0);
                    cacheLayer = "network";
                    // R243: a title TMDB has no logo for is asked once; "none" is kept until the daily recheck.
                    if (System.currentTimeMillis() - last < 86400000L) {
                        missing = "no_logo_for_title";
                        return;
                    }
                    Uri uri =
                        Uri.parse("https://api.themoviedb.org/3/" + key + "/images")
                            .buildUpon()
                            .appendQueryParameter("api_key", app.getString(R.string.tmdb_api_key))
                            .appendQueryParameter("include_image_language", language + ",en,null")
                            .build();
                    JSONObject result = new JSONObject(
                        new String(download(uri.toString(), 2 * 1024 * 1024, trace.operationId(), "logo_metadata"),
                            StandardCharsets.UTF_8));
                    if (result.optLong("id", -1) != Long.parseLong(key.substring(key.indexOf('/') + 1))
                        || result.optJSONArray("logos") == null)
                        throw new IOException("Invalid artwork metadata");
                    String path = select(result.optJSONArray("logos"), language);
                    // Only a verified absence is negative-cached. Download/decode failures may retry.
                    if (path.isEmpty()) {
                        cache.edit().putLong(diskKey, System.currentTimeMillis()).apply();
                        missing = "no_logo_for_title";
                    }
                    if (!path.isEmpty()) {
                        byte[] bytes = download("https://image.tmdb.org/t/p/w500" + path, 4 * 1024 * 1024,
                            trace.operationId(), "logo_image");
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
                        if (options.outWidth <= 0 || options.outHeight <= 0 || options.outWidth > 4096
                            || options.outHeight > 4096)
                            throw new IOException("Invalid artwork dimensions");
                        bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bitmap == null)
                            throw new IOException("Invalid artwork bitmap");
                        bitmap = visibleArtwork(bitmap);
                        if (bitmap == null)
                            throw new IOException("Artwork has no visible pixels");
                        if (bitmap != null) {
                            directory.mkdirs();
                            AtomicFile atomic = new AtomicFile(file);
                            FileOutputStream out = null;
                            try {
                                out = atomic.startWrite();
                                out.write(bytes);
                                atomic.finishWrite(out);
                            } catch (IOException e) {
                                atomic.failWrite(out);
                            }
                        }
                    }
                }
                if (bitmap == null) {
                    // R218: a logo not kept yet is fetched for next time (the player and the next play show it).
                    if (cachedOnly && knownProvider)
                        warm(app, key);
                    return;
                }
                trimDisk(directory);
                bitmap = visibleArtwork(bitmap);
                if (bitmap == null)
                    return;
                MEMORY.put(diskKey, bitmap);
                ALIASES.put(key + ":" + language, bitmap);
                final Bitmap ready = bitmap;
                final String origin = cacheLayer;
                submitted = mainThread().post(() -> {
                    TextView current = weak.get();
                    if (current == null || !binding.equals(BOUND.get(current))) {
                        trace.cancelled();
                        answered(current, trace, "cancelled");
                        return;
                    }
                    boolean shown = current.getForeground() instanceof Logo;
                    Logo logo = logoFor(current, ready, "semantic:featured.title".equals(current.getTag()));
                    current.setForeground(logo);
                    current.setTextColor(Color.TRANSPARENT);
                    if (QUIET.containsKey(current) && !shown)
                        fadeIn(current, logo);
                    trace.ready(origin);
                    ANSWERS.put(current, "logo");
                    if (changed != null)
                        changed.run();
                });
            } catch (Exception unavailable) {
                trace.failed(unavailable.getClass().getSimpleName(), true);
                mainThread().post(() -> answered(weak.get(), trace, "failed"));
                submitted = true;
            } finally {
                if (!submitted) {
                    trace.fallback(missing);
                    String answer = "no_logo_for_title".equals(missing) ? "none" : "no logo";
                    mainThread().post(() -> answered(weak.get(), trace, answer));
                }
                mainThread().post(() -> {
                    TextView current = weak.get();
                    if (current != null && binding.equals(BOUND.get(current))) {
                        // R242: the name shows only once the lookup has ended without a logo.
                        if (QUIET.containsKey(current) && !(current.getForeground() instanceof Logo))
                            current.setTextColor(0xffffffff);
                        READY.put(current, true);
                        settle(current);
                    }
                });
            }
        });
    }

    /** R218: fetches a logo into the caches with no view waiting for it (one request a minute per title). */
    private static void warm(Context app, String key) {
        String identity = key + ":" + Locale.getDefault().getLanguage();
        Long requested = PREFETCHED.get(identity);
        if (requested != null && SystemClock.elapsedRealtime() - requested < 60000)
            return;
        PREFETCHED.put(identity, SystemClock.elapsedRealtime());
        mainThread().post(() -> request(new TextView(app), key, false, () -> key, null));
    }

    /** R243: a view's answer, only while the view still holds this request (a newer one keeps its own). */
    private static void answered(TextView view, ArtworkTrace trace, String answer) {
        if (view != null && TRACES.get(view) == trace)
            ANSWERS.put(view, answer);
    }

    /** R243: the main thread's queue, made on first use (plain unit tests load this class with no main looper). */
    private static synchronized Handler mainThread() {
        if (main == null)
            main = new Handler(Looper.getMainLooper());
        return main;
    }

    private static void trimDisk(File directory) {
        File[] files = directory.listFiles((dir, name) -> name.endsWith(".png"));
        if (files == null)
            return;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        long bytes = 0;
        for (int i = 0; i < files.length; i++) {
            bytes += files[i].length();
            if (i >= 64 || bytes > 32L * 1024 * 1024)
                files[i].delete();
        }
    }

    static int synopsisWidth(int viewportWidth, float visibleLogoWidth) {
        return Math.round(Math.max(viewportWidth * .25f, Math.min(viewportWidth * .32f, visibleLogoWidth * .9f)));
    }

    public static int synopsisWidth(TextView title, int viewportWidth) {
        int width = title.getWidth() > 0 ? title.getWidth() : title.getLayoutParams().width,
            height = title.getHeight() > 0 ? title.getHeight() : title.getLayoutParams().height;
        float visible = Math.min(width, title.getPaint().measureText(title.getText().toString()));
        if (title.getForeground() instanceof Logo) {
            Bitmap image = ((Logo) title.getForeground()).bitmap;
            visible = image.getWidth() * Math.min(width / (float) image.getWidth(), height / (float) image.getHeight());
        }
        return synopsisWidth(viewportWidth, visible);
    }

    static String select(JSONArray logos, String language) throws JSONException {
        String chosen = "";
        double best = -1;
        if (logos == null)
            return chosen;
        for (int i = 0; i < logos.length(); i++) {
            JSONObject logo = logos.getJSONObject(i);
            String path = logo.optString("file_path"), lang = logo.optString("iso_639_1");
            if (!path.matches("/[A-Za-z0-9._-]+\\.png"))
                continue;
            double score = (language.equals(lang) ? 30
                                   : "en".equals(lang) ? 20
                                   : lang.isEmpty() || "null".equals(lang) ? 10
                                                                           : 0)
                + Math.min(9, logo.optDouble("vote_average", 0));
            if (score > best) {
                best = score;
                chosen = path;
            }
        }
        return chosen;
    }

    private static byte[] download(String url, int limit, String parent, String kind) throws IOException {
        return download(Web.HTTP, url, limit, parent, kind);
    }

    static byte[] download(OkHttpClient client, String url, int limit, String parent, String kind) throws IOException {
        String operation = Diagnostics.operation("artwork_network"), outcome = "transport_failed";
        long started = SystemClock.elapsedRealtime();
        int status = 0;
        try (Response response = client.newCall(new Request.Builder().url(url).build()).execute()) {
            status = response.code();
            if (!response.isSuccessful()) {
                outcome = "http_error";
                throw new IOException("Artwork unavailable");
            }
            if (response.body() == null) {
                outcome = "empty_body";
                throw new IOException("Artwork unavailable");
            }
            try (InputStream in = response.body().byteStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) != -1) {
                    if (Thread.currentThread().isInterrupted()) {
                        outcome = "cancelled";
                        throw new IOException("Artwork cancelled");
                    }
                    if (out.size() + n > limit) {
                        outcome = "size_limit";
                        throw new IOException("Artwork too large");
                    }
                    out.write(b, 0, n);
                }
                outcome = "transport_complete";
                return out.toByteArray();
            }
        } finally {
            Diagnostics.event(
                "transport_complete".equals(outcome) ? "provider_request_complete" : "provider_request_failed",
                "operation_id", operation, "parent_operation_id", parent, "provider", "tmdb", "operation_type", kind,
                "status", status, "outcome", outcome, "duration_ms", SystemClock.elapsedRealtime() - started,
                "retry_number", 0, "connectivity", Diagnostics.connectivity());
            Diagnostics.finishOperation(operation, "artwork_network", started);
        }
    }

    /** Decode-worker only. Ignore near-transparent compression/shadow pixels when finding ink. */
    static Bitmap visibleArtwork(Bitmap bitmap) {
        if (!bitmap.hasAlpha())
            return bitmap;
        int w = bitmap.getWidth(), h = bitmap.getHeight(), left = w, top = h, right = -1, bottom = -1;
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++)
                if ((row[x] >>> 24) >= 24) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = y;
                }
        }
        if (right < left)
            return null;
        int pad = Math.max(1, Math.round(Math.max(right - left, bottom - top) * .015f));
        left = Math.max(0, left - pad);
        top = Math.max(0, top - pad);
        right = Math.min(w - 1, right + pad);
        bottom = Math.min(h - 1, bottom + pad);
        return left == 0 && top == 0 && right == w - 1 && bottom == h - 1
            ? bitmap
            : Bitmap.createBitmap(bitmap, left, top, right - left + 1, bottom - top + 1);
    }

    /**
     * A title view whose text sits at the bottom of its box (the hero) gets its logo drawn at the bottom too, so a
     * wide logo sits just above the metadata whatever its shape (owner, 4 Nov 2026, 0.155 notes #2).
     */
    /** Tests: show this logo on the view as the app would. */
    static void showLogo(TextView view, Bitmap bitmap) {
        view.setForeground(logoFor(view, bitmap, false));
    }

    private static Logo logoFor(TextView view, Bitmap bitmap, boolean contrast) {
        int vertical = view.getGravity() & android.view.Gravity.VERTICAL_GRAVITY_MASK;
        Logo logo = new Logo(bitmap, contrast, vertical == android.view.Gravity.BOTTOM);
        Integer box = BOXES.get(view);
        logo.box = box == null ? 0 : box;
        return logo;
    }

    private static final Map<TextView, Integer> BOXES = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * R217 (owner, 18 Dec): the player's and Preparing playback's title starts at the top of its box and is only as
     * tall as the logo drawn in it, so the lines under it follow the logo. The logo keeps the size the full box
     * ({@code height} px tall) gives it.
     */
    public static void fitFromTop(TextView view, int height) {
        BOXES.put(view, height);
    }

    /** R217: the height of the logo on this view, as drawn in its full box; 0 when it shows no logo. */
    public static int logoHeight(TextView view, int width) {
        Drawable foreground = view.getForeground();
        Integer box = BOXES.get(view);
        if (!(foreground instanceof Logo) || box == null || width <= 0)
            return 0;
        Bitmap bitmap = ((Logo) foreground).bitmap;
        return Math.round(placement(bitmap.getWidth(), bitmap.getHeight(), width, box)[1]);
    }

    private static final class Logo extends Drawable {
        private final Bitmap bitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final boolean contrast;
        private final boolean alignBottom;
        private int opaqueTop = -1;
        /** R217: the full box's height when the view is only as tall as the logo; 0 to use the bounds. */
        private int box;

        Logo(Bitmap bitmap) {
            this(bitmap, false, false);
        }

        Logo(Bitmap bitmap, boolean contrast, boolean alignBottom) {
            this.bitmap = bitmap;
            this.contrast = contrast;
            this.alignBottom = alignBottom;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            int boxHeight = box > 0 ? box : bounds.height();
            float[] size = placement(bitmap.getWidth(), bitmap.getHeight(), bounds.width(), boxHeight);
            float width = size[0];
            float height = size[1];
            int top = alignBottom ? Math.round(bounds.bottom - height) : bounds.top;
            Rect b = new Rect(bounds.left, top, bounds.right, bounds.bottom);
            if (contrast) {
                Paint shadow = new Paint(paint);
                shadow.setColorFilter(new PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN));
                shadow.setAlpha(180);
                for (int[] offset : new int[][] {
                    {
                    -2, 0
                }, {
                    2, 0
                }, {
                    0, -2
                }, {
                    0, 2
                }
                })
                    canvas.drawBitmap(bitmap, null,
                        new RectF(b.left + offset[0], b.top + offset[1], b.left + width + offset[0],
                            b.top + height + offset[1]),
                        shadow);
            }
            canvas.drawBitmap(bitmap, null, new RectF(b.left, b.top, b.left + width, b.top + height), paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * P20 (RULES §14d): how far below the top of its box the title's visible top sits: the logo's drawn top (logos
     * are drawn at the foot of the box; any empty rows above their letters are measured and left out), or the top of the name's capital letters.
     */
    public static int visibleTop(TextView view) {
        int height = view.getHeight();
        if (height <= 0)
            return 0;
        Drawable foreground = view.getForeground();
        if (foreground instanceof Logo) {
            Logo logo = (Logo) foreground;
            if (!logo.alignBottom)
                return 0;
            float[] size = placement(logo.bitmap.getWidth(), logo.bitmap.getHeight(), view.getWidth(), height);
            if (logo.opaqueTop < 0)
                logo.opaqueTop = opaqueTop(logo.bitmap);
            float transparent = logo.opaqueTop * size[1] / Math.max(1, logo.bitmap.getHeight());
            return Math.max(0, Math.round(height - size[1] + transparent));
        }
        android.text.Layout layout = view.getLayout();
        if (layout == null || view.getText().length() == 0)
            return 0;
        int baseline = view.getTotalPaddingTop() + layout.getLineBaseline(0);
        int capitals = Math.round(view.getTextSize() * .72f);
        return Math.max(0, Math.min(height, baseline - capitals));
    }

    /**
     * P20 (owner, 3 Dec): the first row of a logo that is drawn, so a logo file with empty space above its letters
     * still gets the pill 22 px above what you see. A row counts once any pixel in it is more than a quarter opaque.
     */
    static int opaqueTop(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            bitmap.getPixels(row, 0, width, 0, y, width, 1);
            for (int pixel : row)
                if ((pixel >>> 24) > 64)
                    return y;
        }
        return 0;
    }

    /**
     * Logo placement (RULES §19; owner, 18 Nov 2026; title-style/05): every logo the same area, 42% of the title's
     * box (the 900 × 240 box at 1080p on the heroes), wide ones capped by width, tall ones by height.
     */
    static float[] placement(int logoWidth, int logoHeight, int boxWidth, int boxHeight) {
        float ratio = logoWidth / (float) Math.max(1, logoHeight);
        float area = boxWidth * (float) boxHeight * .42f;
        float height = (float) Math.sqrt(area / ratio);
        float width = ratio * height;
        if (width > boxWidth) {
            width = boxWidth;
            height = width / ratio;
        }
        if (height > boxHeight) {
            height = boxHeight;
            width = height * ratio;
        }
        return new float[] {width, height};
    }

    private OfficialTitleArtwork() {
    }
}
