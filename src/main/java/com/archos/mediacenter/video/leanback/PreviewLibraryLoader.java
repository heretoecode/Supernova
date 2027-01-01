package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.AtomicFile;
import androidx.loader.content.CursorLoader;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.mappers.*;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.details.PreviewMediaInfo;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.search.SearchLandingCache;
import com.archos.mediacenter.video.leanback.files.BetterCopies;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediacenter.video.utils.backup.MediaMatchReconciler;
import com.archos.mediacenter.video.utils.backup.PreferenceRestoreTransaction;
import com.archos.mediaprovider.video.LibraryCount;
import com.archos.mediaprovider.video.LoaderUtils;
import com.archos.mediaprovider.video.PersonalVideoActions;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoStore;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.*;
import java.util.Arrays;
import java.util.Calendar;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/** Builds an immutable UI snapshot on the loader worker, never querying per card. */
public final class PreviewLibraryLoader extends CursorLoader {
    public static final int ID = 12001;
    public volatile Snapshot snapshot;
    public volatile String loadWarning;
    /** What the library reads for each file on top of {@link LibraryRows}'s usual columns. */
    private static final String[] MORE_COLUMNS = {
        MediaStore.Video.VideoColumns.WIDTH,
        MediaStore.Video.VideoColumns.HEIGHT,
        VideoStore.Video.VideoColumns.ARCHOS_CALCULATED_BEST_AUDIOTRACK_FORMAT,
        VideoStore.Video.VideoColumns.ARCHOS_CALCULATED_VIDEO_FORMAT,
        VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_LARGE_FILE,
        VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_LARGE_URL, VideoStore.Video.VideoColumns.DATE_ADDED,
        VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID, VideoStore.Video.VideoColumns.DATE_MODIFIED,
        VideoStore.Video.VideoColumns.ARCHOS_VIDEO_BITRATE,
        VideoStore.Video.VideoColumns.SCRAPER_M_RELEASE_DATE, VideoStore.Video.VideoColumns.SCRAPER_S_PREMIERED,
        VideoStore.Video.VideoColumns.SCRAPER_S_ONLINE_ID, VideoStore.Video.VideoColumns.SCRAPER_M_GENRES,
        VideoStore.Video.VideoColumns.SCRAPER_S_GENRES, VideoStore.Video.VideoColumns.SCRAPER_ORIGINAL_LANGUAGE,
        VideoStore.Video.VideoColumns.SCRAPER_STUDIOS, "m_coll_name"
    };
    /** Changes closer together than this are one read: the pages stay quick to follow and the database rests. */
    private static final int THROTTLE_MS = 2000;

    public PreviewLibraryLoader(Context context) {
        this(context, LibraryRows.videos(context, MORE_COLUMNS));
    }

    private PreviewLibraryLoader(Context context, LibraryRead read) {
        super(context, read.uri, read.projection, visible(), null, read.sortOrder);
        setUpdateThrottle(THROTTLE_MS);
        PreviewVariants.initialize(context);
    }

    public static final class Entry implements Serializable {
        public final Base media;
        public final long added, show;
        public final String genres;
        public boolean heroEligible, heroSequential;
        public String tagline = "";
        public SharedMetadata.Facts homeMetadata;
        public String language = "", studio = "", collection = "";
        /** R95: a show's episodes watched to the end, counted from its episodes (the show's own count can be 0). */
        public int watchedEpisodes;
        public String secondary = "";
        public boolean active;
        /** Played at all (any episode, for a series): such a title has left Recently Added. */
        public boolean started;
        public long playedAt;
        public String sortTitle = "";
        public String releaseDate = "";
        public long onlineId;
        public transient Uri backdrop;
        public long bytes, runtime, modified, bitrate;
        public int episodes, seasons, knownSizes, files;
        public String resolution = "", hdr = "", audio = "", codec = "", path = "", container = "";
        /** Looked into, for what the library's database doesn't keep; else not again before the time that follows. */
        boolean measured;
        long measureAgainAt;
        /** Its frame rate and languages ({@link TrackFacts}); null until a look has said so. */
        public String tracks;

        /** Looked into: what it doesn't say of its picture, the file doesn't have. */
        public boolean looked() {
            return measured;
        }

        public Entry(Base media, long added, long show, String genres) {
            this.media = media;
            this.playedAt = media instanceof Video ? ((Video) media).getLastPlayed() : 0;
            this.added = added;
            this.show = show;
            this.genres = genres == null ? "" : genres;
            if (media instanceof Movie)
                onlineId = ((Movie) media).getOnlineId();
            if (media instanceof Video)
                backdrop = ((Video) media).getPreviewBackdrop();
            if (media instanceof Video) {
                Video v = (Video) media;
                files = 1;
                bytes = Math.max(0, v.getSize());
                knownSizes = v.getSize() > 0 ? 1 : 0;
                runtime = Math.max(0, v.getDurationMs());
                path = v.getFilePath();
                int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
                resolution = w >= 3840 || h >= 2160 ? "4K"
                    : w >= 1728 || h >= 1040 ? "1080p"
                    : w >= 1200 || h >= 720 ? "720p"
                    : w > 0 && h > 0 ? "SD"
                                                    : "";
                codec =
                    PreviewMediaInfo.format(v.getCalculatedVideoFormat());
                audio = PreviewMediaInfo.format(
                    v.getCalculatedBestAudioFormat());
                String name = v.getFilenameNonCryptic();
                int dot = name == null ? -1 : name.lastIndexOf('.');
                if (dot >= 0 && name.length() - dot <= 6)
                    container = name.substring(dot + 1).toUpperCase(Locale.ROOT);
            }
        }

        public String key() {
            return media instanceof Episode ? "s" + show
                : media instanceof Tvshow ? "s" + ((Tvshow) media).getTvshowId()
                                            : "v" + ((Video) media).getId();
        }

        private void writeObject(ObjectOutputStream out) throws IOException {
            out.defaultWriteObject();
            out.writeObject(backdrop == null ? null : backdrop.toString());
        }

        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject();
            String address = (String) in.readObject();
            backdrop = address == null ? null : Uri.parse(address);
        }

        public int year() {
            if (media instanceof Episode && ((Episode) media).getEpisodeDate() > 0) {
                Calendar date = Calendar.getInstance();
                date.setTimeInMillis(((Episode) media).getEpisodeDate());
                return date.get(Calendar.YEAR);
            }
            if (media instanceof Episode)
                return 0;
            if (media instanceof Movie)
                return ((Movie) media).getYear();
            if (media instanceof Tvshow)
                return ((Tvshow) media).getYear();
            try {
                return Integer.parseInt(releaseDate.substring(0, 4));
            } catch (Exception unavailable) {
                return 0;
            }
        }
    }

    public static final class Snapshot implements Serializable {
        public final List<Entry> featured = new ArrayList<>();
        public final List<Entry> technical = new ArrayList<>();
        public final List<Entry> episodes = new ArrayList<>();
        public final List<Entry> unmatched = new ArrayList<>();
        public final List<Entry> watched = new ArrayList<>();
        public final List<Entry> movies = new ArrayList<>(), shows = new ArrayList<>(), recent = new ArrayList<>(),
                                 played = new ArrayList<>(), continuingMovies = new ArrayList<>(),
                                 continuingShows = new ArrayList<>();
        /** Users and tags: a user's view knows the whole library it is a view of, and the titles it leaves out. */
        public transient Snapshot whole;
        public transient List<Entry> hidden = new ArrayList<>();
        /** Whose progress it was read with; 0 when it wasn't read from a library (tests, the first moment). */
        public long viewer;
        /** #333: all it was read from, as one number ({@link LibraryBasis}); 0 when that isn't known. */
        volatile long basis;
        /** When the reading began, in time since the TV started; 0 for the copy kept from the last run. */
        public transient volatile long readAt;
        /** What it said when it was read ({@link LibraryMark}); 0 when it wasn't read from a library. */
        long mark;
        private transient volatile Map<Long, Long> showOfFile;

        /** The catalogue's number for the show this file is an episode of; 0 if unknown. */
        long showOf(long file) {
            Map<Long, Long> known = showOfFile;
            if (known == null) {
                known = new HashMap<>();
                for (Entry episode : episodes)
                    if (episode.onlineId > 0 && episode.media instanceof Video)
                        known.putIfAbsent(((Video)episode.media).getId(), episode.onlineId);
                showOfFile = known;
            }
            Long show = known.get(file);
            return show == null ? 0 : show;
        }
    }

    public static boolean watched(Video v) {
        return PreviewSeriesJourney.completed(v);
    }

    /** Watched titles too: Home and the library pages decide themselves what a watched title does. */
    static String visible() {
        return PersonalVideoActions.VISIBLE + (LoaderUtils.mustHideUserHiddenObjects()
            ? " AND " + LoaderUtils.HIDE_USER_HIDDEN_FILTER
            : "");
    }

    public static Entry next(List<Entry> episodes) {
        List<Entry> choices = PreviewVariants.logicalChoices(episodes);
        Comparator<Entry> order =
            Comparator.comparingInt((Entry e) -> ((Episode) e.media).getSeasonNumber())
                .thenComparingInt(e -> ((Episode) e.media).getEpisodeNumber())
                .thenComparing((a, b) -> PreviewVariants.BEST_FIRST.compare((Video) a.media, (Video) b.media));
        // Resume an unfinished episode before starting another. Completed entries never win.
        return choices.stream()
            .filter(e -> !watched((Video) e.media) && ((Video) e.media).getResumeMs() > 0)
            .min(order)
            .orElseGet(
                ()
                    -> choices.stream()
                        .filter(e -> !watched((Video) e.media) && ((Episode) e.media).getSeasonNumber() > 0)
                        .min(order)
                        .orElseGet(
                            () -> choices.stream().filter(e -> !watched((Video) e.media)).min(order).orElse(null)));
    }

    public static Snapshot build(List<Entry> videos, List<Entry> shows) {
        Snapshot s = new Snapshot();
        s.technical.addAll(videos);
        s.shows.addAll(shows);
        Map<Long, List<Entry>> groups = new LinkedHashMap<>();
        for (Entry e : videos) {
            Video v = (Video) e.media;
            if (!(v instanceof Movie) && !(v instanceof Episode))
                s.unmatched.add(e);
            if (v instanceof Episode && e.show > 0) {
                groups.computeIfAbsent(e.show, k -> new ArrayList<>()).add(e);
                s.episodes.add(e);
            } else {
                e.started = v.getResumeMs() > 0 || v.getLastPlayed() > 0 || watched(v);
                // P40 (owner, 30 Nov): a title appears on no page until it is matched; unmatched ones live only in
                // Library Care (Not matched, or "Matching N new titles" while their look-up runs).
                if (v instanceof Movie)
                    s.recent.add(e);
                if (v instanceof Movie) {
                    s.movies.add(e);
                    if (!watched(v) && v.getResumeMs() > 0)
                        s.continuingMovies.add(e);
                }
            }
            if (v.getLastPlayed() > 0) {
                s.played.add(e);
                if (watched(v))
                    s.watched.add(e);
            }
        }
        for (List<Entry> group : groups.values()) {
            Entry n = next(group);
            long newest = group.stream().mapToLong(e -> e.added).max().orElse(0);
            Entry recent = n != null ? n : group.get(0);
            Entry grouped = new Entry(recent.media, newest, recent.show, recent.genres);
            grouped.onlineId = recent.onlineId;
            grouped.releaseDate = recent.releaseDate;
            for (Entry episode : group) {
                Video played = (Video) episode.media;
                if (played.getResumeMs() > 0 || played.getLastPlayed() > 0 || watched(played))
                    grouped.started = true;
            }
            s.recent.add(grouped);
            if (n != null) {
                if (PreviewSeriesJourney.resumable((Video) n.media)) {
                    n.playedAt = group.stream().mapToLong(e -> e.playedAt).max().orElse(0);
                    s.continuingShows.add(n);
                }
            }
        }
        for (Entry show : s.shows) {
            show.files = 0;
            show.bytes = 0;
            show.runtime = 0;
            show.knownSizes = 0;
            show.modified = 0;
            List<Entry> group = groups.get(show.show);
            if (group == null)
                continue;
            Set<String> episodeKeys = new HashSet<>();
            Set<String> watchedKeys = new HashSet<>();
            Set<Integer> seasonKeys = new HashSet<>();
            Set<String> resolutions = new TreeSet<>(), audios = new TreeSet<>(), codecs = new TreeSet<>();
            for (Entry e : group) {
                Episode ep = (Episode) e.media;
                episodeKeys.add(ep.getSeasonNumber() + ":" + ep.getEpisodeNumber());
                seasonKeys.add(ep.getSeasonNumber());
                // R95: a show with any episode played is In progress; with every episode watched, Watched.
                if (watched(ep))
                    watchedKeys.add(ep.getSeasonNumber() + ":" + ep.getEpisodeNumber());
                if (ep.getResumeMs() > 0 || ep.getLastPlayed() > 0 || watched(ep))
                    show.started = true;
                show.files++;
                show.bytes += e.bytes;
                show.knownSizes += e.knownSizes;
                show.runtime += e.runtime;
                show.modified = Math.max(show.modified, e.modified);
                if (!e.resolution.isEmpty())
                    resolutions.add(e.resolution);
                if (!e.audio.isEmpty())
                    audios.add(e.audio);
                if (!e.codec.isEmpty())
                    codecs.add(e.codec);
            }
            show.episodes = episodeKeys.size();
            show.watchedEpisodes = watchedKeys.size();
            show.seasons = seasonKeys.size();
            show.resolution = resolutions.size() == 1 ? resolutions.iterator().next()
                : resolutions.isEmpty() ? ""
                                                      : "Mixed";
            show.audio = audios.size() == 1 ? audios.iterator().next() : audios.isEmpty() ? "" : "Mixed";
            show.codec = codecs.size() == 1 ? codecs.iterator().next() : codecs.isEmpty() ? "" : "Mixed";
        }
        List<Entry> uniqueMovies = PreviewVariants.logicalChoices(s.movies);
        s.movies.clear();
        s.movies.addAll(uniqueMovies);
        s.continuingMovies.clear();
        for (Entry e : s.movies)
            if (!watched((Video) e.media) && ((Video) e.media).getResumeMs() > 0)
                s.continuingMovies.add(e);
        // Search still queries physical files; the ordinary library presents logical titles.
        Set<String> recentSeen = new HashSet<>();
        s.recent.removeIf(e -> e.media instanceof Movie && !recentSeen.add(PreviewVariants.logicalKey(e)));
        s.recent.sort(Comparator.comparingLong((Entry e) -> e.added).reversed());
        s.movies.sort(Comparator.comparingLong((Entry e) -> e.added).reversed());
        s.shows.sort(Comparator.comparingLong((Entry e) -> e.added).reversed());
        s.played.sort(Comparator.comparingLong((Entry e) -> ((Video) e.media).getLastPlayed()).reversed());
        s.watched.sort(Comparator.comparingLong((Entry e) -> ((Video) e.media).getLastPlayed()).reversed());
        Set<String> watchedSeen = new HashSet<>();
        s.watched.removeIf(e -> !watchedSeen.add(e.key()));
        Set<String> seen = new HashSet<>();
        s.played.removeIf(e -> !seen.add(e.key()));
        s.continuingMovies.sort(Comparator.comparingLong((Entry e) -> ((Video) e.media).getLastPlayed()).reversed());
        s.shows.removeIf(e -> !groups.containsKey(e.show));
        s.continuingShows.sort(Comparator
                .comparingLong((Entry e)
                                   -> groups.get(e.show)
                                       .stream()
                                       .mapToLong(x -> ((Video) x.media).getLastPlayed())
                                       .max()
                                       .orElse(0))
                .reversed());
        return s;
    }

    /** Recalculate display-only series metadata after persisted legacy-file enrichment. */
    public static void refreshTechnicalSummaries(Snapshot snapshot) {
        Map<Long, List<Entry>> episodes = new HashMap<>();
        for (Entry entry : snapshot.episodes)
            episodes.computeIfAbsent(entry.show, k -> new ArrayList<>()).add(entry);
        for (Entry show : snapshot.shows) {
            Set<String> resolutions = new TreeSet<>(), audios = new TreeSet<>(), codecs = new TreeSet<>(),
                        hdr = new TreeSet<>();
            for (Entry entry : episodes.getOrDefault(show.show, Collections.emptyList())) {
                if (!entry.resolution.isEmpty())
                    resolutions.add(entry.resolution);
                if (!entry.audio.isEmpty())
                    audios.add(entry.audio);
                if (!entry.codec.isEmpty())
                    codecs.add(entry.codec);
                if (!entry.hdr.isEmpty())
                    hdr.add(entry.hdr);
            }
            show.resolution = summaryValue(resolutions);
            show.audio = summaryValue(audios);
            show.codec = summaryValue(codecs);
            show.hdr = summaryValue(hdr);
        }
    }

    private static String summaryValue(Set<String> values) {
        return values.isEmpty() ? "" : values.size() == 1 ? values.iterator().next() : "Mixed";
    }

    private static final Object CACHE_LOCK = new Object();
    /** How often a read is begun again when what it reads changes under it. */
    private static final int READ_AGAIN = 10;
    private static final AtomicLong CACHE_GENERATION =
        new AtomicLong();
    /** Held while the copy on the disk is read, so that whoever asks meanwhile gets the same one. */
    private static final Object COPY = new Object();

    public static void warmCache(Context context) {
        LibraryCopy.WORK.execute(() -> readCache(context));
    }

    public static volatile Snapshot cached;
    private static boolean cachePrivate;

    /** R18: one library read at a time, app-wide (six to eight ran at once on 6 Dec, 4.8–8.5 s each). */
    /** R46: requests that waited are served by the read that started after they arrived. */
    static final LibraryReadQueue LIBRARY_READ = new LibraryReadQueue();
    /** R18: how many full library reads were made (diagnostics and the R18 test). */
    static final java.util.concurrent.atomic.AtomicInteger READS = new java.util.concurrent.atomic.AtomicInteger();
    /**
     * R18: a kept snapshot is reused for at most this long, even when no change was heard. Three minutes meant a whole
     * read each time Supernova was left for a film and come back to (#286); every change is heard.
     */
    static final long FRESH_MS = 30 * 60_000;
    /** R269: a read waits for the change notices to go quiet, but never longer than the second figure. */
    private static final long SETTLE_MS = 400;
    private static final long SETTLE_MOST_MS = 3000;
    private static int freshVersion = -1;
    private static long freshGeneration = -1;
    private static long freshAt;

    /**
     * R18: the snapshot of the last full read while the library is unchanged since (no change heard, nothing
     * invalidated, same private mode, under {@link #FRESH_MS} old); otherwise null and the caller reads afresh.
     */
    static Snapshot freshSnapshot(long now) {
        synchronized (CACHE_LOCK) {
            Snapshot value = memoryCache();
            if (value == null || freshVersion < 0)
                return null;
            if (!LibraryChanges.unchangedSince(freshVersion) || freshGeneration != CACHE_GENERATION.get())
                return null;
            if (now < freshAt || now - freshAt > FRESH_MS)
                return null;
            return value;
        }
    }

    /** The files of the library in memory by their number, while nothing has changed since it was read; else none. */
    public static Map<Long, Video> currentVideos() {
        Snapshot library;
        synchronized (CACHE_LOCK) {
            library = memoryCache();
            if (library == null || !LibraryChanges.unchangedSince(freshVersion))
                return Collections.emptyMap();
        }
        Map<Long, Video> videos = new HashMap<>();
        for (Entry file : library.technical)
            if (file.media instanceof Video)
                videos.put(((Video)file.media).getId(), (Video)file.media);
        return videos;
    }

    public static Snapshot memoryCache() {
        return cachePrivate == PrivateMode.isActive() ? cached : null;
    }

    /** The library in memory, else the copy on the disk, which is then the one in memory. Never on the main thread. */
    public static Snapshot readCache(Context c) {
        Snapshot now = memoryCache();
        if (now != null || PrivateMode.isActive())
            return now;
        synchronized (COPY) {
            now = memoryCache();
            if (now != null || PrivateMode.isActive())
                return now;
            long generation = CACHE_GENERATION.get();
            Snapshot s = LibraryCopy.read(c);
            if (s == null || !UserViews.current(c, s))
                return null;
            s.hidden = new ArrayList<>();
            synchronized (CACHE_LOCK) {
                // Something was watched, or somebody else is watching, since the copy was made.
                if (generation != CACHE_GENERATION.get())
                    return memoryCache();
                if (memoryCache() == null && !PrivateMode.isActive()) {
                    cachePrivate = false;
                    cached = s;
                }
                return memoryCache();
            }
        }
    }

    /** What is worth keeping for the next start: the library in memory, unless it was read in private mode. */
    static Snapshot toKeep() {
        return PrivateMode.isActive() ? null : memoryCache();
    }

    /** The copy is written: it counts only if this is still the library. Returns whether it does. */
    static boolean finish(AtomicFile file, FileOutputStream stream, Snapshot written) {
        synchronized (CACHE_LOCK) {
            boolean counts = written != null && written == toKeep();
            if (counts)
                file.finishWrite(stream);
            else
                file.failWrite(stream);
            return counts;
        }
    }

    public static void invalidateHistoryCache(Context context) {
        synchronized (CACHE_LOCK) {
            CACHE_GENERATION.incrementAndGet();
            cached = null;
            freshVersion = -1;
            LibraryCopy.delete(context);
        }
        LibraryCount.raise(context);
    }

    void applyJourneys(Snapshot s, List<Entry> videos) {
        Map<Long, List<Entry>> groups = new LinkedHashMap<>();
        for (Entry e : videos)
            if (e.media instanceof Episode && e.show > 0)
                groups.computeIfAbsent(e.show, k -> new ArrayList<>()).add(e);
        s.continuingShows.clear();
        for (Map.Entry<Long, List<Entry>> group : groups.entrySet()) {
            PreviewSeriesJourney.Selection journey = PreviewSeriesJourney.select(getContext(), group.getValue());
            Entry candidate = journey.episode;
            if (candidate != null && !journey.started) {
                Entry resume =
                    PreviewVariants.logicalChoices(group.getValue())
                        .stream()
                        .filter(e -> PreviewSeriesJourney.resumable((Video) e.media) && !watched((Video) e.media))
                        .max(Comparator.comparingLong(e -> e.playedAt))
                        .orElse(null);
                if (resume != null) {
                    candidate = resume;
                    journey = new PreviewSeriesJourney.Selection(resume, true, resume.playedAt);
                }
            }
            if (candidate != null && journey.started) {
                Episode ep = (Episode) candidate.media;
                candidate.playedAt = journey.activity;
                candidate.active = true;
                candidate.secondary = (PreviewSeriesJourney.resumable(ep) ? "Resume · " : "Up Next · ") + "S"
                    + ep.getSeasonNumber() + " E" + ep.getEpisodeNumber();
                s.continuingShows.add(candidate);
                for (Entry show : s.shows)
                    if (show.show == group.getKey()) {
                        show.secondary = candidate.secondary;
                        show.active = true;
                        break;
                    }
            }
        }
        s.continuingShows.sort(Comparator.comparingLong((Entry e) -> e.playedAt).reversed());
    }

    /**
     * R98 (0.158.26): the featured step took 2.9 s of a 5.4 s read when a library page opened. History and episodes
     * are now indexed once (it scanned every episode and history record for every show), and only the first heroes
     * get their Home metadata ahead; the hero card reads the rest when it shows them. No taglines (RULES §14).
     */
    static final int HOME_METADATA_AHEAD = 8;

    private void buildFeatured(Snapshot s, Map<String, ViewingHistory.Record> history) {
        boolean tracking = ViewingHistory.tracking(getContext());
        Set<Long> startedShows = new HashSet<>();
        Map<Long, Set<String>> completed = new HashMap<>();
        Map<Long, Long> times = new HashMap<>();
        if (tracking) {
            Map<Long, List<Long>> byOnline = new HashMap<>();
            for (Entry show : s.shows)
                if (show.onlineId > 0)
                    byOnline.computeIfAbsent(show.onlineId, k -> new ArrayList<>()).add(show.show);
            for (Map.Entry<String, ViewingHistory.Record> record : history.entrySet())
                indexHistory(record.getKey(), record.getValue(), byOnline, startedShows, completed, times);
        }
        Set<Long> resumedShows = new HashSet<>();
        for (Entry episode : s.episodes)
            if (((Video) episode.media).getResumeMs() > 0)
                resumedShows.add(episode.show);
        for (Entry movie : s.movies) {
            Video video = (Video) movie.media;
            ViewingHistory.Record record = history.get(ViewingHistory.identity(movie));
            movie.heroEligible = HeroEligibility.unstarted(
                record != null && record.completed, record != null && record.started, video.getResumeMs());
            if (movie.heroEligible)
                s.featured.add(movie);
        }
        for (Entry show : s.shows) {
            show.heroEligible = !resumedShows.contains(show.show) && !(tracking && startedShows.contains(show.show));
            if (show.heroEligible)
                s.featured.add(show);
        }
        if (tracking)
            for (Entry entry : PreviewVariants.logicalChoices(s.episodes)) {
                Episode episode = (Episode) entry.media;
                ViewingHistory.Record record = history.get(ViewingHistory.identity(entry));
                if (!HeroEligibility.unstarted(
                        record != null && record.completed, record != null && record.started, episode.getResumeMs()))
                    continue;
                if (HeroEligibility.sequential(episode.getSeasonNumber(), episode.getEpisodeNumber(),
                        completed.getOrDefault(entry.show, Collections.emptySet()), entry.added,
                        times.getOrDefault(entry.show, 0L))) {
                    entry.heroEligible = true;
                    entry.heroSequential = true;
                    entry.secondary =
                        "Next Episode · S" + episode.getSeasonNumber() + " E" + episode.getEpisodeNumber();
                    s.featured.add(entry);
                }
            }
        s.featured.sort(Comparator.comparing((Entry e) -> !e.heroSequential)
                .thenComparing(Comparator.comparingLong((Entry e) -> e.added).reversed()));
        int ahead = Math.min(HOME_METADATA_AHEAD, s.featured.size());
        for (int i = 0; i < ahead; i++)
            s.featured.get(i).homeMetadata = SharedMetadata.entry(getContext(), s.featured.get(i), true);
    }

    /** One pass over history: "tmdb:tv:<id>:<episode>" records mark their show started or completed. */
    static void indexHistory(String key, ViewingHistory.Record value, Map<Long, List<Long>> byOnline,
                             Set<Long> startedShows, Map<Long, Set<String>> completed, Map<Long, Long> times) {
        if (!key.startsWith("tmdb:tv:"))
            return;
        int colon = key.indexOf(':', 8);
        if (colon < 0)
            return;
        List<Long> shows;
        try {
            shows = byOnline.get(Long.parseLong(key.substring(8, colon)));
        } catch (NumberFormatException unreadable) {
            return;
        }
        if (shows == null)
            return;
        String episode = key.substring(colon + 1);
        for (Long show : shows) {
            if (value.started || value.completed || value.position > 0)
                startedShows.add(show);
            if (!value.completed)
                continue;
            completed.computeIfAbsent(show, k -> new HashSet<>()).add(episode);
            times.put(show, Math.max(times.getOrDefault(show, 0L), value.completedAt));
        }
    }

    private static String cell(Cursor cursor, int index) {
        return index < 0 || cursor.isNull(index) ? "" : cursor.getString(index);
    }

    /**
     * The library's files, one a row, each as the pages know it. R46: the columns are looked up once, not on every row
     * (the "build" step took about 5 s).
     */
    private static final class FileRows {
        private final Cursor cursor;
        private final VideoCursorMapper mapper = new VideoCursorMapper();
        private final SupernovaLibraryPolicy.Folders folders;
        private final int added, show, movieGenres, showGenres, backdropFile, backdropUrl, sortName, modified, bitrate,
            showPremiered, movieReleased, showOnline, language, studios, collection;

        FileRows(Context context, Cursor cursor) {
            this.cursor = cursor;
            folders = new SupernovaLibraryPolicy.Folders(context);
            mapper.bindColumns(cursor);
            added = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.DATE_ADDED);
            show = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID);
            movieGenres = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_M_GENRES);
            showGenres = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_S_GENRES);
            backdropFile = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_LARGE_FILE);
            backdropUrl = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_LARGE_URL);
            sortName = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_SORT_NAME);
            modified = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.DATE_MODIFIED);
            bitrate = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.ARCHOS_VIDEO_BITRATE);
            showPremiered = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_S_PREMIERED);
            movieReleased = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_M_RELEASE_DATE);
            showOnline = cursor.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_S_ONLINE_ID);
            language = cursor.getColumnIndex(VideoStore.Video.VideoColumns.SCRAPER_ORIGINAL_LANGUAGE);
            studios = cursor.getColumnIndex(VideoStore.Video.VideoColumns.SCRAPER_STUDIOS);
            collection = cursor.getColumnIndex("m_coll_name");
        }

        /** Null for a file the library leaves out: an excluded folder, or a connection that is turned off. */
        Entry entry() {
            Video video = (Video) mapper.bind(cursor);
            if (folders.excluded(video.getFileUri()))
                return null;
            String backdrop = cursor.getString(backdropFile);
            if (backdrop != null && !backdrop.isEmpty())
                video.setPreviewBackdrop(mapper.shared(Uri.fromFile(new File(backdrop)).toString()));
            else {
                String remote = cursor.getString(backdropUrl);
                if (remote != null && (remote.startsWith("https://") || remote.startsWith("http://")))
                    video.setPreviewBackdrop(mapper.shared(remote));
            }
            boolean episode = video instanceof Episode;
            Entry entry = new Entry(video, cursor.getLong(added), cursor.getLong(show),
                mapper.shared(cursor.getString(episode ? showGenres : movieGenres)));
            entry.container = mapper.shared(entry.container);
            entry.language = mapper.shared(cell(cursor, language));
            entry.studio = mapper.shared(LibraryLists.studioNames(cell(cursor, studios)));
            entry.collection = mapper.shared(cell(cursor, collection));
            entry.sortTitle = mapper.shared(cursor.getString(sortName));
            entry.modified = cursor.getLong(modified);
            entry.bitrate = 1000L * Math.max(0, cursor.getLong(bitrate));
            entry.releaseDate = mapper.shared(cursor.getString(episode ? showPremiered : movieReleased));
            if (episode)
                entry.onlineId = cursor.getLong(showOnline);
            return entry;
        }
    }

    /**
     * The whole library for a page that stands on top of the library's own: the one in memory while nothing has
     * changed, else read again. Asked for and answered on the screen's thread, read on {@code worker}; no answer when
     * it can't be read.
     */
    public static void whole(Context context, Executor worker, Consumer<Snapshot> answer) {
        PreviewLibraryLoader source = new PreviewLibraryLoader(context.getApplicationContext());
        Handler screen = new Handler(Looper.getMainLooper());
        worker.execute(() -> {
            try (Cursor rows = source.loadInBackground()) {
                Snapshot library = source.snapshot;
                if (rows != null)
                    screen.post(() -> answer.accept(library));
            } catch (RuntimeException unavailable) {
                Diagnostics.error("whole_library_unavailable", unavailable);
            } finally {
                screen.post(source::reset);
            }
        });
    }

    /**
     * One show's files as the library has them now, every season's or (from 0 up) one's: a page about one show need not
     * wait for the whole library. Empty when nothing of it is left, null when the library can't be read just now.
     * Worker only.
     */
    public static List<Entry> showFiles(Context context, long show, int season) {
        List<Entry> files = files(context, LibraryRows.episodes(show, season, MORE_COLUMNS));
        if (files != null)
            files.removeIf(file -> !(file.media instanceof Episode));
        return files;
    }

    /** A film's or a video's file with the title's other copies, as {@link #showFiles} finds a show's. */
    static List<Entry> copies(Context context, long file) {
        return files(context, LibraryRows.copies(file, MORE_COLUMNS));
    }

    private static List<Entry> files(Context context, LibraryRead read) {
        PreviewVariants.initialize(context);
        UserSwitch.settle(context);
        List<Entry> files = new ArrayList<>();
        try (Cursor cursor = read.read(context)) {
            if (cursor == null)
                return null;
            FileRows rows = new FileRows(context, cursor);
            while (cursor.moveToNext()) {
                Entry file = rows.entry();
                if (file != null)
                    files.add(file);
            }
            ViewingHistory.apply(context, files);
        } catch (RuntimeException failed) {
            Diagnostics.error("title_files_read", failed);
            return null;
        }
        MeasuredFiles.onto(context, files);
        return files;
    }

    @Override
    public Cursor loadInBackground() {
        Cursor rows = readUndisturbed();
        PreviewPages.madeReady(getContext(), snapshot);
        return rows;
    }

    /**
     * Another person watching, or history cleared, in the middle of a read spoils it: it is begun again (R494). Android
     * knows a read given up only by androidx's own word for it, and only for a page that has gone; the other word,
     * or this one for a page still there, closed the app.
     */
    private Cursor readUndisturbed() {
        for (int times = 1; times <= READ_AGAIN; times++)
            try {
                return read();
            } catch (android.os.OperationCanceledException changed) {
                if (isLoadInBackgroundCanceled())
                    throw new androidx.core.os.OperationCanceledException();
                Diagnostics.event("library_read_again", "times", times);
            }
        return unread();
    }

    /** No new reading: the page keeps the library as it last was, and says so. */
    private Cursor unread() {
        loadWarning =
            "The library could not be read. Library data was not changed. Please export diagnostics and retry.";
        Snapshot previous = memoryCache();
        snapshot = previous != null ? previous : new Snapshot();
        return null;
    }

    private Cursor read() {
        try {
            PersonalVideoActions.reconcilePending(getContext());
        } catch (Exception unavailable) {
            throw new IllegalStateException("Personal-file policy could not be loaded", unavailable);
        }
        String operation = Diagnostics.operation("indexed_library_load");
        long started = SystemClock.elapsedRealtime();
        Cursor c = null;
        com.archos.mediacenter.video.diagnostics.DiagnosticJobs.Job job = null;
        loadWarning = null;
        // R18: one library read at a time, app-wide; a page that waited reuses the read it waited for.
        LibraryChanges.watch(getContext());
        long ticket = LIBRARY_READ.arrive();
        long place = LIBRARY_READ.join();
        long waitStarted = SystemClock.elapsedRealtime();
        LIBRARY_READ.lock();
        try {
            // R111/R165: a newer waiting request takes this one's place; its read then serves this one.
            boolean steppedAside = false;
            while (!LIBRARY_READ.servedSince(ticket) && LIBRARY_READ.newerWaiting(place)) {
                steppedAside = true;
                LIBRARY_READ.stepAside();
            }
            LIBRARY_READ.leave(place);
            if (steppedAside)
                Diagnostics.event("library_read_replaced", "operation_id", operation);
            if (isLoadInBackgroundCanceled()) {
                Diagnostics.event("library_read_skipped", "operation_id", operation, "reason", "page_left");
                throw new androidx.core.os.OperationCanceledException();
            }
            try {
                new PreferenceRestoreTransaction(getContext())
                    .reconcilePlaylists();
            } catch (IOException pending) {
                loadWarning = "Some restored saved playlists are still pending. Refresh after source setup to retry.";
                Diagnostics.error("playlist_restore_pending", pending);
            }
            try {
                new PreferenceRestoreTransaction(getContext())
                    .reconcileSources();
            } catch (IOException pending) {
                loadWarning = "Some restored sources are still pending. Refresh after source setup to retry.";
                Diagnostics.error("source_restore_pending", pending);
            }
            try {
                new PreferenceRestoreTransaction(getContext())
                    .reconcileTitlePlayback();
            } catch (IOException pending) {
                loadWarning = "Some restored title choices are still pending. Refresh after source setup to retry.";
                Diagnostics.error("title_restore_pending", pending);
            }
            try {
                com.archos.mediacenter.video.utils.backup.RestoredChoices.apply(getContext());
            } catch (IOException pending) {
                loadWarning = "Some restored title choices are still pending. Refresh after source setup to retry.";
                Diagnostics.error("restored_choices_pending", pending);
            }
            long waited = SystemClock.elapsedRealtime() - waitStarted;
            // R46: a read that started after this request arrived has finished: its answer is this one's.
            if (LIBRARY_READ.servedSince(ticket) && memoryCache() != null) {
                snapshot = memoryCache();
                Diagnostics.event("indexed_library_reused", "operation_id", operation, "reason", "waited",
                                  "waited_ms", waited);
                return watchOnly();
            }
            Snapshot fresh = freshSnapshot(SystemClock.elapsedRealtime());
            if (fresh != null) {
                snapshot = fresh;
                Diagnostics.event("indexed_library_reused", "operation_id", operation);
                return watchOnly();
            }
            // R269: with rows already on screen, a burst of change notices is gathered into this one read.
            if (memoryCache() != null && android.os.Looper.myLooper() != android.os.Looper.getMainLooper())
                LibraryChanges.settle(SETTLE_MS, SETTLE_MOST_MS);
            long generation = CACHE_GENERATION.get();
            int libraryAt = LibraryChanges.version();
            long read = LIBRARY_READ.begin();
            long readAt = SystemClock.elapsedRealtime();
            long viewer = UserSwitch.settle(getContext());
            long basis = LibraryBasis.of(getContext(), getSortOrder(), getSelection());
            Snapshot same = stillHolds(basis, generation, libraryAt, readAt);
            if (same != null) {
                snapshot = same;
                LIBRARY_READ.succeeded(read);
                Diagnostics.event("indexed_library_reused", "operation_id", operation, "reason", "unchanged");
                return watchOnly();
            }
            READS.incrementAndGet();
            // Step 4 items 4 and 5: the read's steps timed; a second read while one runs is flagged (R18).
            job = com.archos.mediacenter.video.diagnostics.DiagnosticJobs.begin("Library read");
            Cursor loaded = super.loadInBackground();
            job.step("query");
            if (loaded == null)
                throw new IllegalStateException("Library query unavailable");
            c = new PreviewMappingCursor(loaded);
            List<Entry> videos = new ArrayList<>(), shows = new ArrayList<>();
            FileRows rows = new FileRows(getContext(), c);
            int visited = 0, rejected = 0, expected = c.getCount();
            while (c.moveToNext()) {
                visited++;
                try {
                    Entry entry = rows.entry();
                    if (entry != null)
                        videos.add(entry);
                } catch (SQLiteException databaseFailure) {
                    throw databaseFailure;
                } catch (IllegalStateException | IllegalArgumentException badRecord) {
                    ((PreviewMappingCursor) c).report("video", badRecord);
                    if (++rejected >= 32)
                        throw new IllegalStateException("Library record failure limit", badRecord);
                }
            }
            if (visited != expected)
                throw new IllegalStateException("Library cursor ended before its reported count");
            job.step("rows");
            try (Cursor sc = LibraryRows.shows(getContext()).read(getContext())) {
                if (sc != null) {
                    TvshowCursorMapper sm = new TvshowCursorMapper();
                    sm.bindColumns(sc);
                    Map<Long, Entry> byShow = new HashMap<>();
                    for (Entry e : videos)
                        if (e.show > 0) {
                            Entry old = byShow.get(e.show);
                            if (old == null || old.added < e.added)
                                byShow.put(e.show, e);
                        }
                    while (sc.moveToNext()) {
                        Tvshow tv = (Tvshow) sm.bind(sc);
                        Entry e = byShow.get(tv.getTvshowId());
                        if (e == null
                            && PreferenceManager.getDefaultSharedPreferences(getContext())
                                .getBoolean("supernova_library_policy_initialized", false))
                            continue;
                        Entry se = new Entry(tv, e == null ? 0 : e.added, tv.getTvshowId(), e == null ? "" : e.genres);
                        if (e != null) {
                            se.backdrop = e.backdrop;
                            se.onlineId = e.onlineId;
                            se.releaseDate = e.releaseDate;
                            se.language = e.language;
                            se.studio = e.studio;
                        }
                        se.sortTitle =
                            sc.getString(sc.getColumnIndexOrThrow(VideoStore.Video.VideoColumns.SCRAPER_S_SORT_NAME));
                        shows.add(se);
                    }
                }
            }
            job.step("shows");
            Map<String, ViewingHistory.Record> history = ViewingHistory.reconcile(getContext(), videos);
            job.step("history");
            MeasuredFiles.onto(getContext(), videos);
            job.step("metadata");
            Snapshot result = build(videos, shows);
            result.viewer = viewer;
            result.readAt = readAt;
            refreshTechnicalSummaries(result);
            job.step("build");
            if (rejected == 0) {
                applyJourneys(result, videos);
                buildFeatured(result, history);
                job.step("featured");
            } else
                loadWarning =
                    "Some library records could not be read. Library data was not changed. Please export diagnostics and retry.";
            result.mark = LibraryMark.of(result);
            boolean different;
            synchronized (CACHE_LOCK) {
                if (generation != CACHE_GENERATION.get())
                    throw new android.os.OperationCanceledException("Library changed during loading");
                // Nothing in it has changed: the one in memory stays, and no page holds an older copy of the same (#284)
                Snapshot before = memoryCache();
                different = rejected > 0 || before == null || before.mark != result.mark || before.viewer != viewer;
                if (!different) {
                    result = before;
                    result.readAt = readAt;
                }
                boolean keep = different || result.basis != basis;
                result.basis = rejected == 0 ? basis : LibraryBasis.UNKNOWN;
                if (rejected == 0) {
                    cachePrivate = PrivateMode.isActive();
                    cached = result;
                    freshVersion = libraryAt;
                    freshGeneration = generation;
                    freshAt = SystemClock.elapsedRealtime();
                    LIBRARY_READ.succeeded(read);
                    if (!cachePrivate && keep)
                        LibraryCopy.keep(getContext());
                    // R207: Search's genres and people, with their pictures, made ready as Home's rows are.
                    if (!cachePrivate)
                        SearchLandingCache.prepare(getContext());
                    com.archos.mediacenter.video.leanback.search.SearchIndex.forgetOld();
                }
                snapshot = result;
            }
            MediaMatchReconciler.request(getContext());
            Diagnostics.event("indexed_library_counts", "operation_id",
                operation, "visited", visited, "rejected", rejected, "movies", result.movies.size(), "shows",
                result.shows.size(), "episodes", result.episodes.size(), "different", different,
                "trigger", LibraryBasis.trigger());
            UserViews.afterRead(getContext(), result);
            BetterCopies.arrived(getContext(), result);
            if (different)
                HomeScreen.libraryRead(getContext());
            job.step("finish");
            // R269: the page has gone, but its read is kept above: the next page shows it instead of reading again.
            if (isLoadInBackgroundCanceled())
                throw new androidx.core.os.OperationCanceledException();
            c.moveToPosition(-1);
            return c;
        } catch (android.os.OperationCanceledException | androidx.core.os.OperationCanceledException cancelled) {
            if (c != null)
                c.close();
            throw cancelled;
        } catch (RuntimeException e) {
            Diagnostics.error("indexed_library_load_failed", e);
            if (c != null)
                try {
                    c.close();
                } catch (RuntimeException closeFailure) {
                    Diagnostics.error(
                        "indexed_library_close_failed", closeFailure);
                }
            return unread();
        } finally {
            LIBRARY_READ.leave(place);
            // R269: a read that failed or was given up also ends its job; left open, it was counted as still running.
            if (job != null)
                job.end();
            LIBRARY_READ.unlock();
            Diagnostics.finishOperation(
                operation, "indexed_library_load", started);
        }
    }

    /**
     * #333: a notice was heard, or Supernova has just started, but nothing the library is read from has changed: the
     * one in memory, else the copy on the disk, is what reading it again would give. Null when it has to be read.
     */
    private Snapshot stillHolds(long basis, long generation, int libraryAt, long now) {
        if (basis == LibraryBasis.UNKNOWN || PrivateMode.isActive())
            return null;
        Snapshot known = readCache(getContext());
        if (known == null || known.basis != basis)
            return null;
        if (known.readAt == 0) {
            // What was found out about its files after the copy was made.
            MeasuredFiles.onto(getContext(), known.technical);
            refreshTechnicalSummaries(known);
            SearchLandingCache.prepare(getContext());
            UserViews.afterRead(getContext(), known);
        }
        synchronized (CACHE_LOCK) {
            if (generation != CACHE_GENERATION.get() || memoryCache() != known)
                return null;
            known.readAt = now;
            freshVersion = libraryAt;
            freshGeneration = generation;
            freshAt = now;
        }
        MediaMatchReconciler.request(getContext());
        return known;
    }

    /**
     * R18: an empty answer that still hears library changes, so the page reloads when the library changes; the rows
     * come from the kept snapshot.
     */
    private Cursor watchOnly() {
        String real = getSelection();
        setSelection("0 AND (" + real + ")");
        try {
            return super.loadInBackground();
        } finally {
            setSelection(real);
        }
    }
}
