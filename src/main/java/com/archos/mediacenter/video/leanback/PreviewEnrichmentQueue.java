package com.archos.mediacenter.video.leanback;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.os.SystemClock;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

/** Persistent priority queue. One package section per turn lets foreground work pre-empt background work. */
public final class PreviewEnrichmentQueue {
    public static final int FOREGROUND = 0, FOCUSED = 5, HOME = 10, CURRENT_PAGE = 20, NEXT = 30, BACKGROUND = 40;
    private static final ScheduledExecutorService WORK =
        Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "SupernovaEnrichment"));
    private static Store store;
    private static boolean draining;
    private static ScheduledFuture<?> retry;
    // Worker-confined baseline: each viewport offer replaces, rather than accumulates,
    // temporary visible priorities. Package progress remains in the persistent store.
    private static final Map<String, Integer> pagePriorities = new HashMap<>();
    private static final String[] SECTIONS = {
        "", "credits", "images", "videos", "recommendations", "external_ids", "providers", "seasons", "classification",
        // Last, so a title that was finished before fetches this one part and nothing else (Suggested tags).
        "keywords"
    };
    /**
     * R97 (0.158.25 report: every start re-staged ~300 titles × 9 parts, about 20 minutes of work and 60–90 garbage
     * collections a minute): a finished package is refreshed only once it is a week old (was 6 hours); a new title is
     * always fetched.
     */
    static final long STALE = 7L * 24 * 60 * 60 * 1000;
    /** R97: background work waits this long while a video plays, then looks again. */
    static final long PLAYING_WAIT_MS = 60_000;

    private static Store store(Context context) {
        if (store == null)
            store = new Store(context.getApplicationContext());
        return store;
    }

    public static void enqueue(Context c, String kind, long id, int priority) {
        if (id <= 0 || !(kind.equals("movie") || kind.equals("tv")))
            return;
        Context app = c.getApplicationContext();
        WORK.execute(() -> {
            offer(store(app).getWritableDatabase(), kind, id, priority, scope(app));
            start(app);
        });
    }

    /** One settled focus receives temporary priority; moving focus restores the page baseline.
     * Active Details (priority 0) is never demoted by a browsing focus update. */
    public static void focused(Context c, PreviewLibraryLoader.Entry entry) {
        Context app = c.getApplicationContext();
        WORK.execute(() -> {
            SQLiteDatabase db = store(app).getWritableDatabase();
            db.beginTransaction();
            try {
                restorePagePriorities(db, pagePriorities);
                if (entry != null)
                    offerEntry(db, entry, FOCUSED, scope(app));
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            if (entry != null)
                start(app);
        });
    }

    public static void library(Context c, PreviewLibraryLoader.Snapshot snapshot, int tab) {
        Context app = c.getApplicationContext();
        WORK.execute(() -> {
            Map<String, Job> wanted = new LinkedHashMap<>();
            String scope = scope(app);
            for (PreviewLibraryLoader.Entry entry : snapshot.movies)
                want(wanted, entry, tab == 1 ? CURRENT_PAGE : BACKGROUND, scope);
            for (PreviewLibraryLoader.Entry entry : snapshot.shows)
                want(wanted, entry, tab == 2 ? CURRENT_PAGE : BACKGROUND, scope);
            for (PreviewLibraryLoader.Entry entry : snapshot.continuingMovies)
                want(wanted, entry, HOME, scope);
            for (PreviewLibraryLoader.Entry entry : snapshot.continuingShows)
                want(wanted, entry, HOME, scope);
            for (int i = 0; i < Math.min(30, snapshot.recent.size()); i++)
                want(wanted, snapshot.recent.get(i), HOME, scope);
            pagePriorities.clear();
            for (Map.Entry<String, Job> job : wanted.entrySet())
                if (job.getValue().priority() < BACKGROUND)
                    pagePriorities.put(job.getKey(), job.getValue().priority());
            offerAll(store(app).getWritableDatabase(), wanted, System.currentTimeMillis());
            start(app);
        });
    }

    /** One title to look up, and how soon. */
    record Job(String kind, long id, int priority) {
    }

    private static void want(
        Map<String, Job> wanted, PreviewLibraryLoader.Entry entry, int priority, String scope) {
        if (entry.onlineId <= 0)
            return;
        String kind = entry.media instanceof Movie ? "movie" : "tv";
        wanted.merge(kind + ":" + entry.onlineId + ":" + scope, new Job(kind, entry.onlineId, priority),
            (before, now) -> before.priority() <= now.priority() ? before : now);
    }

    /**
     * The whole library offered: new titles join, those finished a week ago start again, and the priorities are this
     * page's. A previous page must not retain its priority forever, but an open Details page keeps its own until its
     * package is complete. R384: only the rows this changes are written; it ran after every reading of the library
     * and wrote each title's row twice. Returns how many it wrote.
     */
    static int offerAll(SQLiteDatabase db, Map<String, Job> wanted, long now) {
        Map<String, Job> unknown = new LinkedHashMap<>(wanted);
        Map<String, Integer> priorities = new LinkedHashMap<>();
        List<String> again = new ArrayList<>();
        try (Cursor row = db.rawQuery("SELECT identity,priority,completed_at FROM jobs", null)) {
            while (row.moveToNext()) {
                String identity = row.getString(0);
                Job job = unknown.remove(identity);
                int page = job == null ? BACKGROUND : job.priority();
                if (row.getInt(1) >= FOCUSED && row.getInt(1) != page)
                    priorities.put(identity, page);
                if (job != null && row.getLong(2) > 0 && row.getLong(2) < now - STALE)
                    again.add(identity);
            }
        }
        db.beginTransaction();
        try {
            for (Map.Entry<String, Integer> entry : priorities.entrySet())
                db.execSQL("UPDATE jobs SET priority=? WHERE identity=?",
                    new Object[] {entry.getValue(), entry.getKey()});
            for (String identity : again)
                db.execSQL("UPDATE jobs SET stage=0,season_cursor=0,next_at=0,completed_at=0 WHERE identity=?",
                    new Object[] {identity});
            for (Map.Entry<String, Job> entry : unknown.entrySet())
                db.execSQL("INSERT INTO jobs(identity,kind,media,priority,stage,next_at,completed_at) "
                    + "VALUES(?,?,?,?,0,0,0)",
                    new Object[] {entry.getKey(), entry.getValue().kind(), entry.getValue().id(),
                        entry.getValue().priority()});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return priorities.size() + again.size() + unknown.size();
    }

    private static void offerEntry(SQLiteDatabase db, PreviewLibraryLoader.Entry entry, int priority, String scope) {
        offer(db, entry.media instanceof Movie ? "movie" : "tv",
            entry.onlineId, priority, scope);
    }

    /** Indexed entry onlineId is the parent series ID for episodes, never the episode ID. */
    public static void visible(
        Context c, List<PreviewLibraryLoader.Entry> visible, List<PreviewLibraryLoader.Entry> next) {
        Context app = c.getApplicationContext();
        List<PreviewLibraryLoader.Entry> shown = new ArrayList<>(visible), following = new ArrayList<>(next);
        WORK.execute(() -> {
            SQLiteDatabase db = store(app).getWritableDatabase();
            String scope = scope(app);
            db.beginTransaction();
            try {
                restorePagePriorities(db, pagePriorities);
                for (PreviewLibraryLoader.Entry entry : following)
                    offerEntry(db, entry, NEXT, scope);
                for (PreviewLibraryLoader.Entry entry : shown)
                    offerEntry(db, entry, HOME, scope);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            start(app);
        });
    }

    /**
     * What the last resting place of the remote had brought forward goes back to its page's priority. Only a focused
     * card and the cards in view are ever brought forward, so only rows with those priorities are looked at: this runs
     * each time the remote comes to rest, and wrote every title's row (R384). Returns how many it wrote.
     */
    static int restorePagePriorities(SQLiteDatabase db, Map<String, Integer> priorities) {
        Map<String, Integer> back = new LinkedHashMap<>();
        try (Cursor row = db.rawQuery("SELECT identity,priority FROM jobs WHERE priority IN (?,?,?)",
                 new String[] {String.valueOf(FOCUSED), String.valueOf(HOME), String.valueOf(NEXT)})) {
            while (row.moveToNext()) {
                int page = priorities.getOrDefault(row.getString(0), BACKGROUND);
                if (row.getInt(1) != page)
                    back.put(row.getString(0), page);
            }
        }
        for (Map.Entry<String, Integer> entry : back.entrySet())
            db.execSQL("UPDATE jobs SET priority=? WHERE identity=?", new Object[] {entry.getValue(), entry.getKey()});
        return back.size();
    }

    private static String scope(Context app) {
        return Locale.getDefault().toLanguageTag() + ":" + StreamingRepository.country(app) + ":"
            + StreamingRepository.prefs(app).getBoolean(StreamingRepository.ENABLED, false);
    }

    private static void offer(SQLiteDatabase db, String kind, long id, int priority, String scope) {
        if (id <= 0)
            return;
        String key = kind + ":" + id + ":" + scope;
        long now = System.currentTimeMillis();
        db.execSQL(
            "INSERT OR IGNORE INTO jobs(identity,kind,media,priority,stage,next_at,completed_at) VALUES(?,?,?,?,0,0,0)",
            new Object[] {
                key, kind, id, priority
            });
        db.execSQL("UPDATE jobs SET priority=? WHERE identity=? AND priority>?", new Object[] {priority, key, priority});
        // R384: once started again it isn't "finished a week ago" any more; it was, so that a title whose fresh look
        // failed was tried again at every change in the library, never after its half hour.
        db.execSQL("UPDATE jobs SET stage=0,season_cursor=0,next_at=0,completed_at=0 WHERE identity=? "
            + "AND completed_at>0 AND completed_at<?",
            new Object[] {key, now - STALE});
    }

    /** R97: how long background work waits: while playing a minute at a time, else the remote's quiet time. */
    static long backgroundWait(long remoteWait, boolean playing) {
        return playing ? Math.max(remoteWait, PLAYING_WAIT_MS) : remoteWait;
    }

    /**
     * #334: what Home or a library page wants for its titles goes on behind Settings, where it isn't needed and made
     * the remote lag. What Details asks for its own title always goes on.
     */
    static boolean forAnotherPage(int priority, android.app.Activity front) {
        return priority > FOREGROUND && front != null && !(front instanceof MainActivityLeanback);
    }

    private static void start(Context app) {
        if (retry != null) {
            retry.cancel(false);
            retry = null;
        }
        if (!draining) {
            draining = true;
            WORK.execute(() -> drain(app));
        }
    }

    private static void waitForRetry(Context app, SQLiteDatabase db) {
        draining = false;
        String suffix = ":" + scope(app);
        try (Cursor pending = db.rawQuery(
                 "SELECT MIN(next_at) FROM jobs WHERE stage<? AND substr(identity,length(identity)-length(?)+1)=?",
                 new String[] {
                     String.valueOf(SECTIONS.length), suffix, suffix
                 })) {
            if (pending.moveToFirst() && !pending.isNull(0))
                retry = WORK.schedule(()
                                          -> start(app),
                    Math.max(250, pending.getLong(0) - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
        }
    }

    static Cursor nextJob(SQLiteDatabase db, String currentScope, long now) {
        String suffix = ":" + currentScope;
        return db.rawQuery(
            "SELECT identity,kind,media,stage,season_cursor,priority FROM jobs WHERE stage<? AND next_at<=? AND substr(identity,length(identity)-length(?)+1)=? ORDER BY priority,next_at,identity LIMIT 1",
            new String[] {
                String.valueOf(SECTIONS.length), String.valueOf(now), suffix, suffix
            });
    }

    /**
     * D16/D20: TMDB no longer has the title itself. Either its own details answered 404 directly, or any stage failed
     * while the title's own details last answered 404 behind a stale cached copy (the 0.158.12 report: "Season
     * refresh retained stale cache" 33 times for a show whose tv/id answered 404).
     */
    static boolean titleGone(String section, Exception failure, String kind, long id) {
        boolean direct = section.isEmpty()
            && failure instanceof StreamingRepository.StatusException
            && ((StreamingRepository.StatusException) failure).status == 404;
        return direct || PreviewMetadataCache.notFound(kind, id, "");
    }

    /** D22: how long a title waits while there is no network, unless the network comes back first. */
    static final long OFFLINE_BACKOFF_MS = 10 * 60 * 1000;
    private static volatile boolean waitingForNetwork;

    /** D22: the device has no route to TMDB (no network, or the name can't be looked up), not a title failure. */
    static boolean offline(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof java.net.UnknownHostException || cause instanceof java.net.NoRouteToHostException
                || cause instanceof java.net.ConnectException && "disconnected".equals(Diagnostics.connectivity()))
                return true;
            if (cause.getCause() == cause)
                break;
        }
        return false;
    }

    /** D22: one network callback restarts the queue when the network returns. */
    private static void waitForNetwork(Context app) {
        if (waitingForNetwork)
            return;
        android.net.ConnectivityManager manager =
            (android.net.ConnectivityManager)app.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null || android.os.Build.VERSION.SDK_INT < 24)
            return;
        waitingForNetwork = true;
        try {
            manager.registerDefaultNetworkCallback(new android.net.ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(android.net.Network network) {
                    waitingForNetwork = false;
                    try {
                        manager.unregisterNetworkCallback(this);
                    } catch (RuntimeException ignored) {
                    }
                    WORK.execute(() -> {
                        SQLiteDatabase db = store(app).getWritableDatabase();
                        db.execSQL("UPDATE jobs SET next_at=0 WHERE stage<? AND next_at>?",
                            new Object[] {SECTIONS.length, System.currentTimeMillis()});
                        Diagnostics.event("metadata_network_back");
                        start(app);
                    });
                }
            });
        } catch (RuntimeException unavailable) {
            waitingForNetwork = false;
        }
    }

    private static void drain(Context app) {
        SQLiteDatabase db;
        String key, kind;
        long id;
        int stage, seasonCursor;
        try {
            db = store(app).getWritableDatabase();
            try (Cursor cursor = nextJob(db, scope(app), System.currentTimeMillis())) {
                if (!cursor.moveToFirst()) {
                    waitForRetry(app, db);
                    return;
                }
                key = cursor.getString(0);
                kind = cursor.getString(1);
                id = cursor.getLong(2);
                stage = cursor.getInt(3);
                seasonCursor = cursor.getInt(4);
                boolean background = RemoteIdle.background(cursor.getInt(5))
                    || forAnotherPage(cursor.getInt(5), PageInFront.now());
                // R97: background refreshes wait while the remote is in use (scrolling) and while a video plays.
                long wait = background ? backgroundWait(RemoteIdle.waitFor(),
                                                        com.archos.mediacenter.video.utils.PlaybackWriteHold.playing())
                                       : 0;
                if (wait > 0) {
                    // R4: background work waits while the remote is in use; the page on screen never does.
                    // A request for the page on screen (start) cancels the wait and runs at once.
                    draining = false;
                    retry = WORK.schedule(() -> start(app), wait, TimeUnit.MILLISECONDS);
                    return;
                }
            }
        } catch (RuntimeException unavailable) {
            // Admission failed before the per-job finally could release this owner.
            draining = false;
            Diagnostics.error("metadata_queue_unavailable", unavailable);
            retry = WORK.schedule(() -> start(app), 30, TimeUnit.SECONDS);
            return;
        }
        if (TmdbGone.gone(app, kind, id)) {
            // D20: a title TMDB no longer has is never asked again until Fix match clears it.
            db.execSQL("UPDATE jobs SET stage=?,next_at=0,completed_at=? WHERE identity=?",
                new Object[] {SECTIONS.length, System.currentTimeMillis(), key});
            WORK.schedule(() -> drain(app), 250, TimeUnit.MILLISECONDS);
            return;
        }
        long started = SystemClock.elapsedRealtime();
        String operation = Diagnostics.operation("metadata_package");
        try (Diagnostics.OperationScope ignored = Diagnostics.operationScope(operation)) {
            if (SECTIONS[stage].equals("providers")) {
                if (StreamingRepository.prefs(app).getBoolean(StreamingRepository.ENABLED, false))
                    StreamingRepository.load(app, kind, id, StreamingRepository.country(app));
            } else if (SECTIONS[stage].equals("seasons")) {
                if (kind.equals("tv")) {
                    JSONArray seasons =
                        StreamingRepository.metadata(app, kind, id, "").optJSONArray("seasons");
                    if (seasons == null)
                        throw new IOException("Incomplete series package");
                    if (seasonCursor < seasons.length()) {
                        int number = seasons.getJSONObject(seasonCursor).getInt("season_number");
                        if (number < 0)
                            throw new IOException("Invalid season identity");
                        String section = "season/" + number;
                        StreamingRepository.metadata(app, kind, id, section);
                        if (!PreviewMetadataCache.fresh(app, kind, id, section))
                            throw new IOException("Season refresh retained stale cache");
                        if (StreamingRepository.prefs(app).getBoolean(StreamingRepository.ENABLED, false))
                            StreamingRepository.load(app, kind, id, StreamingRepository.country(app), number);
                        if (!key.endsWith(":" + scope(app)))
                            return;
                        db.execSQL(
                            "UPDATE jobs SET season_cursor=? WHERE identity=?", new Object[] {
                                seasonCursor + 1, key
                            });
                        if (seasonCursor + 1 < seasons.length())
                            return; // finally schedules the next pre-emptible turn.
                    }
                }
            } else if (SECTIONS[stage].equals("classification")) {
                String section = kind.equals("tv") ? "content_ratings" : "release_dates";
                StreamingRepository.metadata(app, kind, id, section);
                if (!PreviewMetadataCache.fresh(app, kind, id, section))
                    throw new IOException("Classification refresh retained stale cache");
            } else {
                StreamingRepository.metadata(app, kind, id, SECTIONS[stage]);
                if (!PreviewMetadataCache.fresh(app, kind, id, SECTIONS[stage]))
                    throw new IOException("Metadata refresh retained stale cache");
            }
            if (!key.endsWith(":" + scope(app)))
                return;
            db.execSQL(
                "UPDATE jobs SET stage=?,next_at=0,completed_at=?,priority=CASE WHEN ? THEN ? ELSE priority END WHERE identity=?",
                new Object[] {
                    stage + 1, stage + 1 == SECTIONS.length ? System.currentTimeMillis() : 0,
                    stage + 1 == SECTIONS.length ? 1 : 0, BACKGROUND, key
                });
            // R97: one summary line per finished title, not an event for every part.
            if (stage + 1 == SECTIONS.length)
                Diagnostics.event("metadata_package_complete", "operation_id", operation, "media_id", key,
                    "parts", SECTIONS.length);
        } catch (Exception failure) {
            // D16 (0.158.9 report): TMDB no longer knows the title itself (404 on its own details, not its extras):
            // stop asking every half hour, record it plainly and put it in Library Care › To fix.
            boolean gone = titleGone(SECTIONS[stage], failure, kind, id);
            if (gone) {
                db.execSQL("UPDATE jobs SET stage=?,next_at=0,completed_at=? WHERE identity=?",
                    new Object[] {SECTIONS.length, System.currentTimeMillis(), key});
                TmdbGone.mark(app, kind, id);
                Diagnostics.event("tmdb_title_gone", "operation_id", operation, "media_id", id, "kind", kind,
                    "reason", "TMDB no longer has this title");
                return;
            }
            if (offline(failure)) {
                // D22 (0.158.12 report: 32 UnknownHostException): no network is not a failure of this title. Wait
                // quietly and try again as soon as the network is back, without an error per title.
                db.execSQL("UPDATE jobs SET next_at=? WHERE identity=?",
                    new Object[] {System.currentTimeMillis() + OFFLINE_BACKOFF_MS, key});
                waitForNetwork(app);
                Diagnostics.event("metadata_waiting_for_network", "operation_id", operation, "media_id", id,
                    "section", SECTIONS[stage]);
                return;
            }
            db.execSQL("UPDATE jobs SET next_at=? WHERE identity=?",
                new Object[] {
                    System.currentTimeMillis() + 30 * 60 * 1000, key
                });
            Diagnostics.event("metadata_package_failed", "operation_id", operation, "media_id", id, "section",
                SECTIONS[stage], "failure_category", failure.getClass().getSimpleName(),
                "reason", failure.getClass().getSimpleName() + (failure.getMessage() == null ? ""
                                                                 : ": " + failure.getMessage()));
        } finally {
            Diagnostics.finishOperation(operation, "metadata_package", started);
            WORK.schedule(() -> drain(app), 250, TimeUnit.MILLISECONDS);
        }
    }

    private static final class Store extends SQLiteOpenHelper {
        Store(Context c) {
            super(c, "preview-enrichment.db", null, 2);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL(
                "CREATE TABLE jobs(identity TEXT PRIMARY KEY,kind TEXT NOT NULL,media INTEGER NOT NULL,priority INTEGER NOT NULL,stage INTEGER NOT NULL,next_at INTEGER NOT NULL,completed_at INTEGER NOT NULL,season_cursor INTEGER NOT NULL DEFAULT 0)");
        }

        /** The queue's own order, so that the next title is found without reading them all (R384). */
        @Override
        public void onOpen(SQLiteDatabase db) {
            db.execSQL("CREATE INDEX IF NOT EXISTS jobs_in_turn ON jobs(priority,next_at,identity)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            if (oldVersion == 1 && newVersion == 2)
                db.execSQL("ALTER TABLE jobs ADD COLUMN season_cursor INTEGER NOT NULL DEFAULT 0");
            else
                throw new IllegalStateException("Explicit enrichment migration required");
        }
    }

    private PreviewEnrichmentQueue() {
    }
}
