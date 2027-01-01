package com.archos.mediacenter.video.player;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.view.*;
import android.view.PixelCopy;
import android.widget.*;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.diagnostics.ScreenRate;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;
import com.archos.mediacenter.video.leanback.OfficialTitleArtwork;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewUtilityBackground;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;

/** Cached artwork only. Visibility follows the existing player preparation timer. */
final class PreviewPlaybackLoading extends FrameLayout {
    private final ImageView artwork;
    private final TextView title, episode;
    private Uri cachedArtwork, source, fileSource;
    private boolean requestedArtwork;

    PreviewPlaybackLoading(Context context, Intent intent) {
        this(context, intent, false);
    }

    /** R55: {@code curtain} is the copy raised over the pressed page on OK; it hands its parts to the player's. */
    PreviewPlaybackLoading(Context context, Intent intent, boolean curtain) {
        super(context);
        this.curtain = curtain;
        sourceKind = Diagnostics.sourceType(intent == null ? null : intent.getData());
        setId(R.id.progress_indicator);
        setVisibility(VISIBLE);
        setBackground(new PreviewUtilityBackground(context));
        setFocusable(false);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        artwork = new ImageView(context);
        artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        addView(artwork, new LayoutParams(-1, -1));
        // Owner decision (2 Nov 2026): the artwork is shown crystal clear, with no tint or
        // gradient over it. Text legibility comes from a shadow on the text itself (see text()).
        labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        // PP3 / PL1 (agreed 18 Nov 2026): one title block for Preparing playback and the player, in the player's
        // place (top left) and sizes: the title or logo in a two-line box, then the details line, badge first.
        LayoutParams labelsParams = new LayoutParams(dp(560), -2, Gravity.START | Gravity.TOP);
        labelsParams.leftMargin = dp(28);
        labelsParams.topMargin = dp(20);
        addView(labels, labelsParams);
        // R217 (owner, 18 Dec): the block's top is level with the clock's; the title is as tall as its logo or name.
        title = text(new TitleBlockTitle(context), "", 23);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        ((TitleBlockTitle) title).setBox(dp(64));
        labels.addView(title, new LinearLayout.LayoutParams(dp(380), -2));
        episode = text("", 13);
        episode.setTextColor(0xFFCCDFEA);
        episode.setMaxLines(1);
        episode.setEllipsize(TextUtils.TruncateAt.END);
        episode.setPadding(0, dp(4), 0, dp(2));
        // PP1: the line keeps its height from the start, so the badge arriving never moves anything.
        episode.setMinLines(1);
        TitleBlockLine.style(episode);
        labels.addView(episode);
        // PLAYER.md title block: the facts line under the episode line, the same as the player's.
        facts = text("", 13);
        facts.setTextColor(0xFFCCDFEA);
        facts.setMaxLines(1);
        facts.setEllipsize(TextUtils.TruncateAt.END);
        facts.setPadding(0, 0, 0, dp(10));
        facts.setMinLines(1);
        TitleBlockLine.style(facts);
        labels.addView(facts);
        // The age rating in its outlined badge on its own line (owner, 12 Nov 2026; player title block).
        age = text("", 14);
        age.setPadding(dp(7), dp(2), dp(7), dp(2));
        android.graphics.drawable.GradientDrawable badge = new android.graphics.drawable.GradientDrawable();
        badge.setCornerRadius(dp(4));
        badge.setStroke(Math.max(1, dp(1)), 0xDDFFFFFF);
        age.setBackground(badge);
        // PP2 (decided 18 Nov 2026): the badge is the first item of the details line; this box is no longer shown.
        age.setVisibility(GONE);
        LinearLayout.LayoutParams ageSize = new LinearLayout.LayoutParams(-2, -2);
        ageSize.bottomMargin = dp(10);
        labels.addView(age, ageSize);
        LinearLayout status = new LinearLayout(context);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(0, dp(18), 0, 0);
        labels.addView(status);
        ProgressBar spinner = new ProgressBar(context, null, android.R.attr.progressBarStyleSmall);
        spinner.setIndeterminateDrawable(new DoubleRingDrawable());
        status.addView(spinner, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView starting = text("Preparing playback…", 16);
        starting.setPadding(dp(14), 0, dp(8), 0);
        status.addView(starting);
        TextView buffer = text("", 13);
        buffer.setId(R.id.buffer_percentage);
        status.addView(buffer);
        Object value = intent.getSerializableExtra(PlayerService.VIDEO);
        if (value instanceof Video) {
            Video video = (Video) value;
            source = video.getUri();
            fileSource = video.getFileUri();
            cachedArtwork = video.getPreviewBackdrop();
            title.setText(video instanceof Episode ? ((Episode) video).getShowName() : video.getName());
            long online = video instanceof Movie ? ((Movie) video).getOnlineId() : 0;
            PreviewLibraryLoader.Snapshot library =
                PreviewLibraryLoader.memoryCache();
            if (cachedArtwork == null)
                cachedArtwork = libraryBackdrop(library, video.getId());
            if (online <= 0 && library != null)
                for (PreviewLibraryLoader.Entry entry : library.episodes)
                    if (((Video) entry.media).getId() == video.getId()) {
                        online = entry.onlineId;
                        break;
                    }
            Episode selected = video instanceof Episode ? (Episode) video : null;
            // The episode's title line; films have none (PLAYER.md title block).
            String line = selected == null ? ""
                : episodeLine(selected.getSeasonNumber(), selected.getEpisodeNumber(), selected.getEpisodeName());
            episodeText = line;
            episode.setText(line);
            episode.setVisibility(line.isEmpty() ? GONE : VISIBLE);
            details = TitleBlockLine.factsFor(video.getId(), video.getDurationMs());
            if (details.isEmpty() && video instanceof Movie && ((Movie) video).getYear() > 0)
                details = String.valueOf(((Movie) video).getYear());
            facts.setText(details);
            TitleBlockLine.remember(video.getId(), details);
            long catalogue = selected != null ? showOnlineId(library, video) : online;
            logoKey = catalogue > 0 ? (selected != null ? "tv/" : "movie/") + catalogue : null;
            videoId = video.getId();
            PlaybackHandOff.Parts handed = curtain ? null : PlaybackHandOff.take(videoId);
            if (handed != null) {
                // R55 + R56: the curtain's finished screen, drawn whole in the first frame; nothing is waited for.
                drawHanded(handed, catalogue);
                return;
            }
            startReveal(cachedArtwork != null, catalogue > 0, true);
            bindLogo();
            loadAge(selected != null, catalogue);
        }
        else {
            episode.setVisibility(VISIBLE);
            startReveal(false, false, false);
        }
    }

    /**
     * R45: the words, badge and backdrop stay hidden until all are ready (at most about 300 ms), then appear together
     * with one fade; the corner shade fades with them. Logs prepare_ready with what was missing, if anything.
     */
    private void startReveal(boolean backdrop, boolean age, boolean logo) {
        labels.setAlpha(0f);
        artwork.setAlpha(0f);
        reveal = new PreparingReveal(createdAt, (why, missing, waited) -> {
            Diagnostics.event("prepare_ready", "why", why, "missing", missing, "waited_ms", waited,
                              "logo", logoKey != null, "backdrop_cached", cachedArtwork != null, "curtain", curtain);
            // #294: a logo not ready in time still comes. Its place stays empty meanwhile, so it is never drawn over
            // the name; the name shows only once there turns out to be no logo.
            if (curtain)
                handOver();
            fadeIn(waited);
        }, logo ? "logo" : null, backdrop ? "backdrop" : null, age ? "age" : null);
        main.postDelayed(() -> reveal.timeout(SystemClock.uptimeMillis()), PreparingReveal.LONGEST_WAIT_MS);
        reveal.start(SystemClock.uptimeMillis());
    }

    /** #294, as Home (#277) and Details (R242): the place stays empty while the logo is on its way. */
    private void bindLogo() {
        OfficialTitleArtwork.quietWhileLoading(title);
        OfficialTitleArtwork.bindCatalogue(title, logoKey, () -> partReady("logo"));
    }

    private void partReady(String part) {
        if (reveal != null)
            reveal.ready(part, SystemClock.uptimeMillis());
    }

    private void fadeIn(long waited) {
        for (View part : new View[] {labels, artwork}) {
            if (waited < 20) {
                // Nothing to wait for: it is all there from the first frame.
                part.setAlpha(1f);
                continue;
            }
            part.animate().cancel();
            part.animate().alpha(1f).setDuration(180).setUpdateListener(a -> invalidate()).start();
        }
    }

    private static Uri libraryBackdrop(PreviewLibraryLoader.Snapshot library, long videoId) {
        if (library == null)
            return null;
        for (java.util.List<PreviewLibraryLoader.Entry> list : java.util.Arrays.asList(library.movies,
                                                                                         library.episodes))
            for (PreviewLibraryLoader.Entry entry : list)
                if (entry.media instanceof Video && ((Video) entry.media).getId() == videoId)
                    return entry.backdrop;
        return null;
    }

    /** R55: true for the copy raised over the pressed page on OK. */
    private final boolean curtain;
    /** The library id of the video shown, or -1. */
    private long videoId = -1;

    /** R55: the curtain's finished parts go to the player's Preparing playback. */
    private void handOver() {
        Bitmap picture = null;
        android.graphics.drawable.Drawable showing = artwork.getDrawable();
        if (showing instanceof android.graphics.drawable.BitmapDrawable)
            picture = ((android.graphics.drawable.BitmapDrawable) showing).getBitmap();
        PlaybackHandOff.give(videoId, picture, title.getForeground(), rating);
    }

    /** R55 + R56: draws the handed-over parts at once; later binds never take them away (see bind). */
    private void drawHanded(PlaybackHandOff.Parts handed, long catalogue) {
        if (handed.backdrop != null) {
            artwork.setImageBitmap(handed.backdrop);
            requestedArtwork = true;
        }
        if (handed.logo != null) {
            title.setForeground(handed.logo);
            title.setTextColor(Color.TRANSPARENT);
        } else
            bindLogo();
        ageFor = catalogue;
        showBadge(handed.rating);
        reveal = new PreparingReveal(createdAt, (why, missing, waited) ->
            Diagnostics.event("prepare_ready", "why", "handed_over", "missing", "", "waited_ms", 0,
                              "logo", handed.logo != null, "backdrop_cached", handed.backdrop != null,
                              "curtain", false));
        reveal.start(SystemClock.uptimeMillis());
        handedOver = true;
    }

    /** R56: true once the curtain's parts were drawn; nothing then replaces or removes them. */
    private boolean handedOver;

    private final LinearLayout labels;
    private TextView age;
    private TextView facts;
    /** R45: the parts Preparing playback waits for before it shows, all at once. */
    private PreparingReveal reveal;
    /** R51: the one catalogue key the logo is bound with ("tv/123"); null when there is none. */
    private String logoKey;
    /** The age rating shown in the badge, kept so a later rebind draws the same lines. */
    private String rating = "";
    /** The catalogue id the age rating was read for, so it is read once per play. */
    private long ageFor = -1;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final long createdAt = SystemClock.uptimeMillis();
    /** P48: the kind of source being played, so the report can say how long each takes to its first picture. */
    private final String sourceKind;
    private long begunAt = SystemClock.uptimeMillis();
    /** The facts line without the badge ("2019 · 2 h 51 min · Drama · Crime"). */
    private String details = "";
    /** The episode's title line without the badge; empty for a film. */
    private String episodeText = "";

    /**
     * "Season 2 · Episode 8 · We Don't Talk Anymore", the same as Details and the player. P66: an episode with no
     * title of its own ("Episode 27") is named once.
     */
    static String episodeLine(int season, int episode, String name) {
        String line = "Season " + season + " · Episode " + episode;
        if (name == null || name.trim().isEmpty() || name.trim().equalsIgnoreCase("Episode " + episode))
            return line;
        return line + " · " + name.trim();
    }

    private final TitleShade titleShade = new TitleShade();

    /** P93: the title block's corner shade over the picture (the first child), under the words. */
    @Override
    protected boolean drawChild(android.graphics.Canvas canvas, View child, long drawingTime) {
        boolean more = super.drawChild(canvas, child, drawingTime);
        if (child == artwork && getChildCount() > 1) {
            View labels = getChildAt(1);
            // P110: the shade reaches down past "Preparing playback…" (the last line of the labels).
            titleShade.draw(canvas, getWidth(), labels.getBottom() + dp(48), labels.getAlpha());
        }
        return more;
    }

    private static long showOnlineId(PreviewLibraryLoader.Snapshot library, Video video) {
        if (library == null)
            return 0;
        for (PreviewLibraryLoader.Entry entry : library.episodes)
            if (((Video) entry.media).getId() == video.getId())
                return entry.onlineId;
        return 0;
    }

    /** Reads the age rating from the metadata cache only: Preparing playback never waits on the network for it. */
    private void loadAge(boolean show, long onlineId) {
        if (onlineId <= 0) {
            partReady("age");
            return;
        }
        if (onlineId == ageFor) {
            showBadge(rating);
            return;
        }
        ageFor = onlineId;
        Context app = getContext().getApplicationContext();
        String kind = show ? "tv" : "movie";
        String country = com.archos.mediacenter.video.streaming.StreamingRepository.country(app);
        com.archos.mediacenter.video.streaming.StreamingRepository.IO.submit(() -> {
            org.json.JSONObject cached = com.archos.mediacenter.video.leanback.PreviewMetadataCache.read(
                app, kind, onlineId, show ? "content_ratings" : "release_dates");
            String omdb = com.archos.mediacenter.video.metadata.OmdbSupplement.rated(app, kind, onlineId);
            String rating = PlaybackAgeOverlay.loadCertificate(cached, country, () -> null, omdb);
            main.post(() -> {
                boolean known = PlaybackAgeOverlay.valid(rating);
                age.setText(known ? rating : "");
                if (reveal == null || reveal.mayDraw("age"))
                    showBadge(known ? rating : "");
                partReady("age");
            });
        });
    }

    /**
     * P106 (owner, 5 Dec): the badge first on one line, never alone on a line of its own: an episode's title line
     * ("[15] Season 1 · Episode 1 · Pilot"); a film's facts line ("[12A] 2026 · 2 h 8 min · Music · Drama").
     */
    void showBadge(String rating) {
        boolean shown = com.archos.mediacenter.video.leanback.LibraryChoices.ageRatings(getContext());
        this.rating = rating == null || !shown ? "" : rating;
        CharSequence[] lines = TitleBlockLine.lines(getContext(), this.rating, episodeText, details);
        episode.setText(lines[0]);
        facts.setText(lines[1]);
    }

    private boolean waitingForFrame;
    private int generation;

    void begin() {
        // R56: the backdrop on the screen is never taken away once Preparing playback has shown.
        if (cachedArtwork == null && !shownAlready()) {
            Picasso.get().cancelRequest(artwork);
            artwork.setImageDrawable(null);
        }
        generation++;
        waitingForFrame = false;
        begunAt = SystemClock.uptimeMillis();
        animate().cancel();
        setAlpha(1f);
        setVisibility(VISIBLE);
    }

    void waitForFrame(View root) {
        if (waitingForFrame || getVisibility() != VISIBLE)
            return;
        waitingForFrame = true;
        final long started = SystemClock.uptimeMillis();
        final int expected = generation;
        final SurfaceView surface = root.findViewById(R.id.surface_view);
        post(new Runnable() {
            @Override
            public void run() {
                if (expected != generation)
                    return;
                if (!isAttachedToWindow() || getVisibility() != VISIBLE) {
                    waitingForFrame = false;
                    return;
                }
                if (Player.sPlayer != null && Player.sPlayer.hasRenderedPreviewFrame()) {
                    reveal("rendered_frame");
                    return;
                }
                if (Build.VERSION.SDK_INT >= 26 && surface != null && surface.isShown()
                    && surface.getHolder().getSurface().isValid()) {
                    Bitmap probe =
                        Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888);
                    try {
                        PixelCopy.request(surface, probe, result -> {
                            if (expected != generation) {
                                probe.recycle();
                                return;
                            }
                            boolean frame = false;
                            if (result == PixelCopy.SUCCESS) {
                                int min = 255, max = 0;
                                for (int y = 0; y < 18; y++)
                                    for (int x = 0; x < 32; x++) {
                                        int pixel = probe.getPixel(x, y),
                                            l = (Color.red(pixel) + Color.green(pixel)
                                                    + Color.blue(pixel))
                                            / 3;
                                        min = Math.min(min, l);
                                        max = Math.max(max, l);
                                    }
                                frame = max > 8 && max - min > 3;
                            }
                            probe.recycle();
                            if (frame)
                                reveal("picture_on_surface");
                            else
                                retry(this, started);
                        }, new Handler(Looper.getMainLooper()));
                        return;
                    } catch (IllegalArgumentException invalid) {
                        probe.recycle();
                    }
                }
                retry(this, started);
            }
        });
    }

    private void retry(Runnable check, long started) {
        // R45: the screen went black for about 0.3 s before the first picture: this fall-back let go as soon as the
        // clock passed 250 ms, before the picture was on the screen. It now waits until playback is well under way.
        if (SystemClock.uptimeMillis() - started > 600 && Player.sPlayer != null
            && Player.sPlayer.isPlaying() && Player.sPlayer.getCurrentPosition() > FALLBACK_POSITION_MS) {
            reveal("playing_past_" + FALLBACK_POSITION_MS + "_ms");
            return;
        }
        if (SystemClock.uptimeMillis() - started > 8000) {
            Log.w(
                "NovaPreview", "No first-frame signal; releasing loading overlay to preserve playback controls");
            reveal("timed_out");
        } else
            postDelayed(check, 80);
    }

    /** The fall-back's playback position: by then the first picture is on the screen. */
    static final long FALLBACK_POSITION_MS = 700;
    /** R45: Preparing playback cross-fades into the first picture (it is already under it), never to black. */
    static final long CROSS_FADE_MS = 250;

    private void reveal(String signal) {
        waitingForFrame = false;
        String from = Diagnostics.playedFrom();
        Diagnostics.event("first_frame", "signal", signal, "ms", SystemClock.uptimeMillis() - begunAt,
                          "source", from.isEmpty() ? sourceKind : from, "mode_change_ms", ScreenRate.takeChange());
        animate()
            .alpha(0f)
            .setDuration(CROSS_FADE_MS)
            .withEndAction(() -> {
                setVisibility(GONE);
                setAlpha(1f);
            })
            .start();
    }

    /** R56: true once the screen has shown (or the curtain's parts were drawn). */
    private boolean shownAlready() {
        return handedOver || reveal != null && reveal.shown();
    }

    void bind(VideoDbInfo info, String fallback) {
        if (info == null) {
            if (fallback != null && !shownAlready())
                title.setText(fallback);
            return;
        }
        boolean sameVideo = info.uri != null && (info.uri.equals(source) || info.uri.equals(fileSource))
                            || videoId >= 0 && info.id == videoId;
        if (shownAlready() && sameVideo) {
            // R56 (Three-Body: the backdrop came and went, the text title was swapped for the logo): the same video
            // bound again once shown changes nothing on the screen.
            return;
        }
        String key = catalogueKey(info);
        // R51: one id for the logo: the same catalogue key makes no second request; a different video rebinds.
        if (key == null || !key.equals(logoKey)) {
            logoKey = key;
            bindLogo();
        }
        title.setText(info.isScraped && info.scraperTitle != null ? info.scraperTitle : fallback);
        boolean show = info.isShow && info.scraperSeasonNr >= 0 && info.scraperEpisodeNr >= 0;
        long id = 0;
        try {
            id = Long.parseLong(info.isShow ? info.scraperShowId : info.scraperMovieId);
        } catch (Exception unavailable) {
        }
        // Episodes: "Season 2 · Episode 8 · Title"; films have none and no tagline (PLAYER.md title block).
        episodeText = show ? episodeLine(info.scraperSeasonNr, info.scraperEpisodeNr, info.scraperEpisodeName) : "";
        episode.setVisibility(episodeText.isEmpty() ? GONE : VISIBLE);
        // The lines are drawn with the badge already known, so nothing moves when they are bound again.
        showBadge(rating);
        loadAge(info.isShow, id);
        if (info.uri != null && !info.uri.equals(source) && !info.uri.equals(fileSource)) {
            requestedArtwork = false;
            cachedArtwork = null;
            partReady("backdrop");
            Picasso.get().cancelRequest(artwork);
            artwork.setImageDrawable(null);
        }
    }

    /** "tv/123" or "movie/45" for the video being played, or null when it has no catalogue id. */
    static String catalogueKey(VideoDbInfo info) {
        String id = info.isShow ? info.scraperShowId : info.scraperMovieId;
        if (id == null || !id.matches("[1-9][0-9]*"))
            return null;
        return (info.isShow ? "tv/" : "movie/") + id;
    }

    @Override
    protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (artwork == null)
            return;
        if (visibility == VISIBLE && !requestedArtwork && cachedArtwork != null) {
            RequestCreator request = cachedRequest(Picasso.get(), cachedArtwork);
            if (request != null) {
                requestedArtwork = true;
                final long asked = SystemClock.uptimeMillis();
                // R51: the backdrop request is logged, with where it came from and how long it took.
                request.into(artwork, new com.squareup.picasso.Callback() {
                    @Override
                    public void onSuccess() {
                        Diagnostics.event("prepare_backdrop", "result", "cache", "ms",
                                          SystemClock.uptimeMillis() - asked);
                        partReady("backdrop");
                    }

                    @Override
                    public void onError(Exception e) {
                        Diagnostics.event("prepare_backdrop", "result", "not_in_cache", "ms",
                                          SystemClock.uptimeMillis() - asked);
                        partReady("backdrop");
                    }
                });
            } else
                partReady("backdrop");
        } else if (visibility != VISIBLE) {
            Picasso.get().cancelRequest(artwork);
            requestedArtwork = false;
        }
    }

    /** A remote artwork URI may already exist in Picasso's disk cache. Never fetch it at Play time. */
    static RequestCreator cachedRequest(Picasso picasso, Uri uri) {
        String scheme = uri == null ? null : uri.getScheme();
        boolean remote = "https".equals(scheme) || "http".equals(scheme);
        if (!remote && !"file".equals(scheme) && !"content".equals(scheme))
            return null;
        RequestCreator request = picasso.load(uri).resize(1280, 720).centerCrop().noFade();
        if (remote)
            request.networkPolicy(NetworkPolicy.OFFLINE);
        return request;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        onVisibilityChanged(this, getVisibility());
    }

    @Override
    protected void onDetachedFromWindow() {
        generation++;
        Picasso.get().cancelRequest(artwork);
        super.onDetachedFromWindow();
    }

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size) {
        return text(new TextView(getContext()), value, size);
    }

    private TextView text(TextView t, String value, int size) {
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        // Soft shadow keeps white text readable on bright artwork without dimming the image.
        t.setShadowLayer(dp(6), 0, dp(1), 0xCC000000);
        return t;
    }
}
