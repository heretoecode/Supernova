package com.archos.mediacenter.video.utils;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.environment.NetworkState;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.MetaFile2Factory;
import com.archos.mediacenter.filecoreextension.UriUtils;
import com.archos.mediacenter.filecoreextension.upnp2.MetaFileFactoryWithUpnp;
import com.archos.mediacenter.utils.MediaUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.R;
import com.archos.medialib.SealedText;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.video.VideoStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;

import static com.archos.filecorelibrary.FileUtils.removeFileSlashSlash;

/**
 * Finding and saving subtitles on OpenSubtitles, with no screen of its own (0.159.4, R213/R214).
 *
 * <p>Taken out of NOVA's old subtitle downloader screen, which hosted the search behind its own dialogs ("No
 * subtitles found…", progress boxes). The one Download subtitles list ({@code OnlineSubtitlesList}) now drives this
 * and shows every state inside itself. Every call here runs off the main thread except where noted.</p>
 */
public final class OnlineSubtitles {
    private static final Logger log = LoggerFactory.getLogger(OnlineSubtitles.class);

    /** What a search found: the results, or why there are none (null when the search simply found nothing). */
    public static final class Found {
        public final List<OpenSubtitlesSearchResult> results;
        public final String problem;
        /** "Three-Body · S1 E27" or the film's name, for results the provider sent no title for (P100). */
        public final String title;

        public Found(List<OpenSubtitlesSearchResult> results, String problem, String title) {
            this.results = results;
            this.problem = problem;
            this.title = title;
        }
    }

    /** What a download did: the saved file's path, or why it failed (null problem when cancelled). */
    public static final class Saved {
        public final String path;
        public final String problem;

        public Saved(String path, String problem) {
            this.path = path;
            this.problem = problem;
        }
    }

    static final String NO_NETWORK = "No network connection";

    static final String UNREACHABLE = "OpenSubtitles can't be reached right now";

    static final String LOGIN_FAILED = "OpenSubtitles refused the login in Settings";

    static final String NOT_SIGNED_IN = "Sign in to OpenSubtitles in Settings first";

    static final String QUOTA = "Today's OpenSubtitles downloads are used up";

    static final String SAVE_FAILED = "The subtitle couldn't be saved";

    private OnlineSubtitles() {
    }

    /** One language's search for {@code fileUrl} (ISO 639-1 code, e.g. "en", "pt-br"). Off the main thread. */
    public static Found search(Context context, String fileUrl, String friendlyName, String language) {
        if (!NetworkState.isNetworkConnected(context))
            return new Found(new ArrayList<>(), NO_NETWORK, friendlyName);
        String problem = logIn(context);
        if (problem != null)
            return new Found(new ArrayList<>(), problem, friendlyName);
        OpenSubtitlesQueryParams query = fileInfo(context, fileUrl, friendlyName);
        String title = title(query, friendlyName);
        ArrayList<OpenSubtitlesSearchResult> results;
        try {
            results = SubtitleDiscovery.manual(context.getApplicationContext(), query, language);
        } catch (Throwable failure) {
            log.warn("search failed ({})", failure.getClass().getSimpleName());
            OpenSubtitlesApiHelper.persistStatus(
                context.getApplicationContext(), OpenSubtitlesApiHelper.OS_STATUS_NETWORK_ERROR, -1, -1, "");
            return new Found(new ArrayList<>(), UNREACHABLE, title);
        }
        if (results == null) {
            int result = OpenSubtitlesApiHelper.getLastQueryResult();
            String why = result == OpenSubtitlesApiHelper.RESULT_CODE_QUOTA_EXCEEDED
                             || result == OpenSubtitlesApiHelper.RESULT_CODE_TOO_MANY_REQUESTS
                             ? QUOTA
                             : result == OpenSubtitlesApiHelper.RESULT_CODE_BAD_CREDENTIALS
                                   || result == OpenSubtitlesApiHelper.RESULT_CODE_TOKEN_EXPIRED
                                   ? LOGIN_FAILED
                                   : result != OpenSubtitlesApiHelper.RESULT_CODE_OK ? UNREACHABLE : null;
            return new Found(new ArrayList<>(), why, title);
        }
        String hearing = com.archos.mediacenter.video.player.HearingSubtitles.choice(context);
        return new Found(
            wholeFirst(com.archos.mediacenter.video.player.HearingSubtitles.order(hearing, results)), null, title);
    }

    /** "No English subtitles found online" (R213): the one quiet line when a search finds nothing. */
    public static String noneFound(String languageName) {
        return "No " + languageName + " subtitles found online";
    }

    /** The password kept in Settings; "" when there is none, or none that can be opened any more. */
    static String password(SharedPreferences saved) {
        String kept = SealedText.open(saved.getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD, ""));
        return kept == null ? "" : kept;
    }

    private static String logIn(Context context) {
        SharedPreferences saved =
            context.getApplicationContext().getSharedPreferences("opensubtitles_credentials", Context.MODE_PRIVATE);
        String user = saved.getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "");
        String password = password(saved);
        try {
            String key = context.getApplicationContext().getString(R.string.opensubtitles_api_key);
            boolean ok = OpenSubtitlesApiHelper.login(key, user, password);
            if (!ok && !user.isEmpty()) {
                OpenSubtitlesApiHelper.persistStatus(context.getApplicationContext(),
                                                     OpenSubtitlesApiHelper.OS_STATUS_BAD_CREDENTIALS, -1, -1, "");
                return LOGIN_FAILED;
            }
            return null;
        } catch (Throwable failure) {
            log.warn("logIn failed: result={} ({})", OpenSubtitlesApiHelper.getLastQueryResult(),
                     failure.getClass().getSimpleName());
            OpenSubtitlesApiHelper.persistStatus(
                context.getApplicationContext(), OpenSubtitlesApiHelper.OS_STATUS_NETWORK_ERROR, -1, -1, "");
            return UNREACHABLE;
        }
    }

    /** "Three-Body · S1 E27" for an episode, the film's name otherwise (P100: never the bare release name). */
    static String title(OpenSubtitlesQueryParams query, String friendlyName) {
        Integer season = query == null ? null : query.getSeasonNumber();
        Integer episode = query == null ? null : query.getEpisodeNumber();
        String show = query == null ? null : query.getShowTitle();
        if (show != null && !show.trim().isEmpty() && season != null && episode != null)
            return show.trim() + " · S" + season + " E" + episode;
        return friendlyName == null || friendlyName.trim().isEmpty() ? null : friendlyName.trim();
    }

    /**
     * The languages the Language row steps through: the reading languages set in Settings first, then the common
     * OpenSubtitles languages. Codes as OpenSubtitles knows them (zh-cn, pt-pt, pt-br).
     */
    public static List<String> languages(Context context) {
        Set<String> codes = new LinkedHashSet<>(readingLanguages(context));
        for (String common : COMMON)
            codes.add(common);
        return new ArrayList<>(codes);
    }

    static final String[] COMMON = {
        "en", "fr", "es", "de", "it", "pt-pt", "pt-br", "nl", "sv", "da", "no", "fi", "pl", "cs", "el", "hu",
        "ro", "tr", "ru", "uk", "ar", "he", "hi", "ja", "ko", "zh-cn", "zh-tw"
    };

    /** The reading languages from Settings, cured as NOVA did (zh → zh-cn, pt → pt-pt); the device's if unset. */
    public static List<String> readingLanguages(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Set<String> chosen = new HashSet<>(prefs.getStringSet("languages_list", new HashSet<>()));
        if (chosen.isEmpty())
            chosen.add(Locale.getDefault().getLanguage());
        List<String> cured = new ArrayList<>();
        for (String language : chosen) {
            String code = cure(language);
            if (!cured.contains(code))
                cured.add(code);
        }
        java.util.Collections.sort(cured);
        return cured;
    }

    static String cure(String language) {
        String lower = language == null ? "" : language.toLowerCase(Locale.ROOT);
        if (lower.startsWith("zh") && !lower.equals("zh-cn") && !lower.equals("zh-tw"))
            return "zh-cn";
        if (lower.startsWith("pt") && !lower.equals("pt-pt") && !lower.equals("pt-br"))
            return "pt-pt";
        return lower.isEmpty() ? "en" : lower;
    }

    /** Whether two subtitle paths name the same file (a file:// URI and a bare path count as the same). */
    public static boolean sameFile(String first, String second) {
        if (first == null || second == null || first.isEmpty() || second.isEmpty())
            return false;
        Uri a = Uri.parse(first);
        Uri b = Uri.parse(second);
        boolean localA = a.getScheme() == null || "file".equals(a.getScheme());
        boolean localB = b.getScheme() == null || "file".equals(b.getScheme());
        return localA && localB ? java.util.Objects.equals(a.getPath(), b.getPath()) : first.equals(second);
    }

    /** A language code in words: "English", "Portuguese (Brazil)". */
    public static String languageName(String code) {
        Locale locale = Locale.forLanguageTag(code.replace('_', '-'));
        String name = locale.getDisplayLanguage(Locale.UK);
        if (name.isEmpty())
            return code;
        String region = locale.getDisplayCountry(Locale.UK);
        if (!region.isEmpty() && !code.equals("pt-pt"))
            return name + " (" + region + ")";
        return name;
    }

    /**
     * Downloads {@code result} beside the video (or into Supernova's own subtitle folder when the folder can't be
     * written) and returns where it went. {@code host} asks before replacing an existing file. Off the main thread.
     */
    public static Saved download(Activity host, String fileUrl, OpenSubtitlesSearchResult result,
                                 BooleanSupplier cancelled) {
        Context app = host.getApplicationContext();
        String link;
        try {
            link = OpenSubtitlesApiHelper.getDownloadSubtitleLink(result.getFileId());
        } catch (IOException failure) {
            OpenSubtitlesApiHelper.persistStatus(app, OpenSubtitlesApiHelper.OS_STATUS_NETWORK_ERROR, -1, -1, "");
            return new Saved(null, UNREACHABLE);
        }
        if (OpenSubtitlesApiHelper.getLastQueryResult() == OpenSubtitlesApiHelper.RESULT_CODE_QUOTA_EXCEEDED) {
            OpenSubtitlesApiHelper.persistStatus(app, OpenSubtitlesApiHelper.OS_STATUS_QUOTA_EXCEEDED);
            return new Saved(null, QUOTA);
        }
        if (link == null)
            return new Saved(null, OpenSubtitlesApiHelper.isAuthenticated() ? SAVE_FAILED : NOT_SIGNED_IN);
        OpenSubtitlesApiHelper.persistStatus(app, OpenSubtitlesApiHelper.OS_STATUS_OK);
        // The saved file keeps the video's own name so the player pairs it with the video.
        String name = FileUtils.getFileNameWithoutExtension(Uri.parse(fileUrl));
        try {
            String path = save(host, link, fileUrl, name, subtitleLanguage(result),
                               cancelled);
            return new Saved(path, path == null && !cancelled.getAsBoolean() ? SAVE_FAILED : null);
        } catch (IOException | RuntimeException failure) {
            log.warn("download: save failed ({})", failure.getClass().getSimpleName());
            return new Saved(null, SAVE_FAILED);
        }
    }

    /** What the saved file says after the video's name: "en", or "en.sdh" for one with sounds and speakers (#302). */
    static String subtitleLanguage(OpenSubtitlesSearchResult result) {
        if (result.isForeignPartsOnly())
            return "forced." + result.getLanguage();
        return result.getLanguage() + (Boolean.TRUE.equals(result.getHearingImpaired()) ? ".sdh" : "");
    }

    /**
     * #191: with Also translate other languages on, the best of the {@code found} that hold only the lines spoken in
     * another language, for a subtitle just downloaded; null when there is none, or it was one itself.
     */
    public static OpenSubtitlesSearchResult foreignParts(Context context, List<OpenSubtitlesSearchResult> found,
                                                         OpenSubtitlesSearchResult downloaded) {
        boolean wanted = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(
            com.archos.mediacenter.video.player.ForeignPartsOverlay.KEY, true);
        if (!wanted || downloaded.isForeignPartsOnly())
            return null;
        for (OpenSubtitlesSearchResult other : found)
            if (other.isForeignPartsOnly() && java.util.Objects.equals(other.getLanguage(), downloaded.getLanguage()))
                return other;
        return null;
    }

    /** Those with only the lines in another language after the others: they are no subtitle for the whole video. */
    static List<OpenSubtitlesSearchResult> wholeFirst(List<OpenSubtitlesSearchResult> results) {
        List<OpenSubtitlesSearchResult> ordered = new ArrayList<>(results);
        ordered.sort((a, b) -> Boolean.compare(a.isForeignPartsOnly(), b.isForeignPartsOnly()));
        return ordered;
    }

    private static String save(Activity host, String link, String fileUrl, String name, String language,
                               BooleanSupplier cancelled) throws IOException {
        // The whole response lands in private storage before any destination is opened or probed.
        File staged = stage(host, link, cancelled);
        try {
            if (cancelled.getAsBoolean())
                return null;
            Uri video = Uri.parse(fileUrl);
            boolean writable = false;
            if (UriUtils.isImplementedByFileCore(video) && !FileUtils.isSlowRemote(video)) {
                Uri parent = FileUtils.getParentUrl(video);
                if (parent != null) {
                    try {
                        MetaFile2 folder = MetaFile2Factory.getMetaFileForUrl(parent);
                        writable = folder.canWrite();
                    } catch (Exception failure) {
                        writable = false;
                    }
                }
            }
            String beside = fileUrl.substring(0, fileUrl.lastIndexOf('.') + 1) + language + ".srt";
            String own = MediaUtils.getSubsDir(host).getPath() + "/" + name + "." + language + ".srt";
            if (writable)
                writable = canCreate(host, beside, cancelled);
            String target = writable ? beside : own;
            Handler main = new Handler(Looper.getMainLooper());
            if (!writable && FileEditorFactory.getFileEditorForUrl(Uri.parse(target), host).exists()
                && !SubtitleReplacement.confirm(host, main, cancelled))
                return null;
            FileEditor editor = FileEditorFactory.getFileEditorForUrl(Uri.parse(target), host);
            try (InputStream in = new FileInputStream(staged)) {
                OutputStream out = editor.getOutputStream();
                try {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1)
                        out.write(buffer, 0, read);
                } finally {
                    // Closed before any copy: smbj refuses to share a file still open for writing.
                    out.close();
                }
            }
            countSubtitle(host, fileUrl);
            boolean local = FileUtils.isLocal(video);
            if (writable && !local)
                editor.copyFileTo(Uri.parse(own), host);
            return writable && !local ? own : target;
        } catch (Exception failure) {
            if (failure instanceof IOException)
                throw (IOException) failure;
            throw new IOException("Subtitle save failed", failure);
        } finally {
            if (!staged.delete())
                log.warn("download: temporary staging cleanup deferred");
        }
    }

    /**
     * Whether the subtitle can really be written beside the video (the Shield reports some USB drives' folders as
     * read-only and others as writable when they aren't), asking first if one is already there.
     */
    private static boolean canCreate(Activity host, String beside, BooleanSupplier cancelled) {
        try {
            FileEditor editor = FileEditorFactory.getFileEditorForUrl(Uri.parse(beside), host);
            if (editor.exists())
                return SubtitleReplacement.confirm(host, new Handler(Looper.getMainLooper()), cancelled);
            try (OutputStream probe = editor.getOutputStream()) {
                probe.write(0);
                probe.flush();
            }
            return editor.exists();
        } catch (Exception failure) {
            return false;
        }
    }

    private static void countSubtitle(Context context, String fileUrl) {
        ContentResolver resolver = context.getContentResolver();
        VideoDbInfo info = VideoDbInfo.fromUri(resolver, Uri.parse(fileUrl));
        if (info != null) {
            info.nbSubtitles = info.nbSubtitles == -1 ? 1 : info.nbSubtitles + 1;
            ContentValues values = new ContentValues(1);
            values.put(VideoStore.Video.VideoColumns.SUBTITLE_COUNT_EXTERNAL, info.nbSubtitles);
            String where = VideoStore.Video.VideoColumns._ID + " = " + info.id;
            resolver.update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values, where, null);
        }
        try {
            Intent intent = new Intent(ArchosMediaIntent.ACTION_VIDEO_SCANNER_METADATA_UPDATE, Uri.parse(fileUrl));
            intent.setPackage(ArchosUtils.getGlobalContext().getPackageName());
            context.sendBroadcast(intent);
        } catch (RuntimeException ignored) {
            // The library catches up at its next scan.
        }
    }

    private static File stage(Context context, String link, BooleanSupplier cancelled) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(link).openConnection();
        File staged = null;
        boolean complete = false;
        try {
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            String agent = OpenSubtitlesApiHelper.getUserAgent();
            String key = OpenSubtitlesApiHelper.getApiKey();
            if (agent != null)
                connection.setRequestProperty("User-Agent", agent);
            if (key != null)
                connection.setRequestProperty("Api-Key", key);
            if (OpenSubtitlesApiHelper.isAuthenticated()) {
                String token = OpenSubtitlesApiHelper.getAuthToken();
                if (token != null)
                    connection.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK)
                throw new IOException("Subtitle HTTP response rejected");
            staged = File.createTempFile("subtitle-transfer-", ".tmp", context.getCacheDir());
            try (InputStream source = connection.getInputStream();
                 OutputStream target = new FileOutputStream(staged)) {
                long received = SubtitleTransfer.stage(source, target, cancelled);
                long expected = connection.getContentLength();
                if (expected >= 0 && expected != received)
                    throw new IOException("Incomplete subtitle response");
            }
            complete = true;
            return staged;
        } finally {
            connection.disconnect();
            if (!complete && staged != null && !staged.delete())
                log.warn("stage: temporary staging cleanup deferred");
        }
    }

    /** What OpenSubtitles is told about the file: its hash and size, its name, and the library's match. */
    static OpenSubtitlesQueryParams fileInfo(Context context, String fileUrl, String friendlyName) {
        OpenSubtitlesQueryParams query = new OpenSubtitlesQueryParams();
        MetaFile2 file = null;
        if (!fileUrl.startsWith("http://")) {
            try {
                file = MetaFileFactoryWithUpnp.getMetaFileForUrl(Uri.parse(fileUrl));
            } catch (Exception failure) {
                log.warn("fileInfo: file unavailable ({})", failure.getClass().getSimpleName());
            }
            if (file == null)
                return null;
        }
        if (!fileUrl.startsWith("http://") && !fileUrl.startsWith("upnp://")) {
            try {
                Long length = file.length();
                query.setFileLength(length != null ? length : 0);
                if (query.getFileLength() != null && query.getFileLength() > 0)
                    query.setFileHash(OpenSubtitlesHasher.computeHash(Uri.parse(fileUrl), query.getFileLength()));
            } catch (Exception failure) {
                query.setFileHash(null);
            }
        }
        if (friendlyName != null && !friendlyName.isEmpty())
            query.setFileName(friendlyName);
        else
            query.setFileName(FileUtils.getFileNameWithoutExtension(Uri.parse(fileUrl)));
        ContentResolver resolver = context.getContentResolver();
        VideoDbInfo info = VideoDbInfo.fromUri(resolver, Uri.parse(removeFileSlashSlash(fileUrl)));
        if (info != null) {
            // The online id first: a title can be translated.
            query.setOnlineId(OnlineIdUtils.getOnlineId(fileUrl, resolver));
            query.setIsShow(info.isShow);
            if (query.isShow()) {
                // "The Flash (2015)" does not match; the year goes.
                query.setShowTitle(info.scraperTitle.replaceAll(" *\\(\\d*?\\)", ""));
                query.setSeasonNumber(info.scraperSeasonNr);
                query.setEpisodeNumber(info.scraperEpisodeNr);
            }
        }
        return query;
    }
}
