package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.ViewRules;
import com.archos.mediacenter.video.people.Viewer;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediacenter.video.utils.BackupPrivacy;
import com.archos.mediacenter.video.utils.backup.PortablePhysicalReferences;
import com.archos.mediaprovider.video.VideoStore;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;

/** Durable identity history, independent of file rows, cache eviction and source availability. */
public final class ViewingHistory
{
    public static final String DATABASE = "supernova-viewing-history.db", TRACK = "supernova_track_viewing_history",
                               RESUME = "supernova_save_resume";
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread worker = new Thread(r, "SupernovaViewingHistory");
        worker.setDaemon(true);
        return worker;
    });
    public static final Object LOCK = new Object();

    /** Called by backup/restore workers, never the main thread. */
    public static void awaitWrites() throws IOException
    {
        try
        {
            WRITER.submit(() -> {}).get(15, TimeUnit.SECONDS);
        }
        catch (Exception failure)
        {
            if (failure instanceof InterruptedException)
                Thread.currentThread().interrupt();
            throw new IOException("Viewing history is busy; retry the operation", failure);
        }
    }

    public static boolean tracking(Context c)
    {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean(TRACK, true);
    }

    public static boolean resumeEnabled(Context c)
    {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean(RESUME, true);
    }

    /** Users and tags: each user's history is a store of its own; the first user's keeps the name it always had. */
    public static String database(long viewer)
    {
        return viewer == Person.FIRST ? DATABASE : DATABASE.replace(".db", "-u" + viewer + ".db");
    }

    private static final class Store extends SQLiteOpenHelper
    {
        Store(Context c, long viewer)
        {
            super(c, database(viewer), null, 1);
        }

        @Override public void onCreate(SQLiteDatabase db)
        {
            db.execSQL("CREATE TABLE history(identity TEXT PRIMARY KEY, completed INTEGER NOT NULL, started INTEGER "
                       + "NOT NULL, position INTEGER NOT NULL, duration INTEGER NOT NULL, played INTEGER NOT NULL, "
                       + "completed_at INTEGER NOT NULL)");
        }

        @Override public void onUpgrade(SQLiteDatabase db, int old, int next)
        {
            throw new IllegalStateException("Unsupported history schema");
        }
    }

    private static final Pattern NUMBER = Pattern.compile("[1-9][0-9]*");

    public static String identity(boolean episode, String provider, int season, int number, String path)
    {
        if (provider != null && NUMBER.matcher(provider).matches())
            return episode && season >= 0 && number > 0 ? "tmdb:tv:" + provider + ":" + season + ":" + number
            : episode                                   ? null
                                                        : "tmdb:movie:" + provider;
        // No weak title/year guesses. Unmatched files retain a private exact-location fingerprint.
        if (path == null || path.isEmpty())
            return null;
        try
        {
            Uri uri = Uri.parse(path);
            if (uri.getScheme() == null)
            {
                if (!path.startsWith("/"))
                    return null;
                uri = Uri.fromFile(new File(path));
            }
            String query = uri.getEncodedQuery();
            if ("file".equalsIgnoreCase(uri.getScheme()) && (uri.getHost() == null || uri.getHost().isEmpty()))
                uri = Uri.fromFile(new File(uri.getPath()));
            Uri.Builder safe = uri.buildUpon().clearQuery().fragment(null);
            if (uri.getHost() != null)
                safe.encodedAuthority(uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : ""));
            // Preserve media-selecting query pairs; stripping every query would merge different items.
            if (query != null)
            {
                java.util.List<String> pairs = new ArrayList<>();
                for (String pair : query.split("&", -1))
                {
                    String name = Uri.decode(pair.split("=", 2)[0]);
                    if (!BackupPrivacy.secretKey(name) && !name.matches("(?i)(auth|sig|signature|.*signature.*)"))
                        pairs.add(pair);
                }
                if (!pairs.isEmpty())
                    safe.encodedQuery(TextUtils.join("&", pairs));
            }
            byte[] digest =
                MessageDigest.getInstance("SHA-256").digest(safe.build().toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder key = new StringBuilder("file:");
            for (byte b : digest)
                key.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
            return key.toString();
        }
        catch (Exception unavailable)
        {
            return null;
        }
    }

    public static String identity(PreviewLibraryLoader.Entry e)
    {
        if (!(e.media instanceof Video))
            return null;
        Video v = (Video)e.media;
        Episode ep = v instanceof Episode ? (Episode)v : null;
        return identity(ep != null, e.onlineId > 0 ? String.valueOf(e.onlineId) : null,
                        ep == null ? -1 : ep.getSeasonNumber(), ep == null ? -1 : ep.getEpisodeNumber(),
                        v.getFilePath());
    }

    private static String identity(VideoDbInfo info)
    {
        return identity(info.isShow, info.isShow ? info.scraperShowId : info.scraperMovieId, info.scraperSeasonNr,
                        info.scraperEpisodeNr, info.uri == null ? null : info.uri.toString());
    }

    public static final class Record implements Serializable
    {
        public final boolean completed, started;
        public final int position, duration;
        public final long played, completedAt;

        Record(boolean c, boolean s, int p, int d, long t, long completion)
        {
            completed = c;
            started = s;
            position = p;
            duration = d;
            played = t;
            completedAt = completion;
        }
    }

    public static Map<String, Record> read(Context c)
    {
        return read(c, Viewer.id(c));
    }

    /** What this user has watched, whoever is watching now ("Watch without Alex?"). */
    public static Map<String, Record> read(Context c, long viewer)
    {
        synchronized (LOCK)
        {
            Map<String, Record> records = new HashMap<>();
            if (viewer != Viewer.id(c) && !c.getDatabasePath(database(viewer)).exists())
                return records;
            try (Store helper = new Store(c, viewer);
                 Cursor rows = helper.getReadableDatabase().query("history", null, null, null, null, null, null))
            {
                while (rows.moveToNext())
                    records.put(rows.getString(0), new Record(rows.getInt(1) != 0, rows.getInt(2) != 0, rows.getInt(3),
                                                              rows.getInt(4), rows.getLong(5), rows.getLong(6)));
            }
            return records;
        }
    }

    /** Explicit restored positions bypass the native played-time gate without fabricating a timestamp. */
    public static boolean applyRestoredPosition(Context context, VideoDbInfo info) throws IOException
    {
        if (info == null || !PreferenceManager.getDefaultSharedPreferences(context).getBoolean(
                                "supernova_positions_replaced_v2", false))
            return false;
        info.resume = 0;
        if (!resumeEnabled(context))
            return true;
        String key = identity(info.isShow, info.isShow ? info.scraperShowId : info.scraperMovieId, info.scraperSeasonNr,
                              info.scraperEpisodeNr, info.uri == null ? null : info.uri.toString());
        if (key == null || key.startsWith("file:") && PortablePhysicalReferences.fingerprint(
                                                          info.uri == null ? null : info.uri.toString()) == null)
            return true;
        File file = context.getDatabasePath(database(Viewer.id(context)));
        if (!file.exists())
            return true;
        try (SQLiteDatabase database = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor rows = database.query("history", new String[] {"position"}, "identity=?", new String[] {key}, null,
                                          null, null))
        {
            if (database.getVersion() != 1)
                throw new IOException("Restored position store is incompatible");
            if (rows.moveToFirst())
            {
                if (rows.getType(0) != Cursor.FIELD_TYPE_INTEGER || rows.getLong(0) < -2 ||
                    rows.getLong(0) > Integer.MAX_VALUE)
                    throw new IOException("Restored position is invalid");
                info.resume = Math.max(0, rows.getInt(0));
            }
            return true;
        }
        catch (RuntimeException invalid)
        {
            throw new IOException("Restored position could not be read safely", invalid);
        }
    }

    private static void restoreCancelled(BooleanSupplier cancel) throws InterruptedIOException
    {
        if (cancel.getAsBoolean() || Thread.currentThread().isInterrupted())
            throw new InterruptedIOException("Viewing-state restore cancelled");
    }

    /** Staged database primitive only: no legacy media flags, preference journal or external sync changes. */
    static void replacePortable(Context context, JSONObject history, JSONObject positions, BooleanSupplier cancel)
        throws IOException, JSONException
    {
        replacePortable(context, Viewer.id(context), history, positions, cancel);
    }

    /** The same for any user, whoever is watching: a backup brings back what each of them had seen. */
    public static void replacePortable(Context context, long viewer, JSONObject history, JSONObject positions,
                                       BooleanSupplier cancel) throws IOException, JSONException
    {
        if (history == null && positions == null)
            throw new JSONException("No viewing category selected");
        if (history != null)
            PortableViewingState.validate(history, PortableViewingState.Kind.HISTORY);
        if (positions != null)
            PortableViewingState.validate(positions, PortableViewingState.Kind.POSITIONS);
        restoreCancelled(cancel);
        if (!Thread.holdsLock(LOCK))
            awaitWrites();
        restoreCancelled(cancel);
        synchronized (LOCK)
        {
            try (Store helper = new Store(context, viewer))
            {
                SQLiteDatabase database = helper.getWritableDatabase();
                Map<String, Record> existing = new LinkedHashMap<>();
                try (Cursor rows = database.query("history", null, null, null, null, null, null))
                {
                    while (rows.moveToNext())
                        existing.put(rows.getString(0),
                                     new Record(rows.getInt(1) != 0, rows.getInt(2) != 0, rows.getInt(3),
                                                rows.getInt(4), rows.getLong(5), rows.getLong(6)));
                }
                Map<String, Record> prepared = PortableViewingState.prepare(existing, history, positions);
                restoreCancelled(cancel);
                database.beginTransaction();
                try (SQLiteStatement insert = database.compileStatement(
                         "INSERT INTO history(identity,completed,started,position,duration,played,completed_at) "
                         + "VALUES(?,?,?,?,?,?,?)"))
                {
                    database.delete("history", null, null);
                    for (Map.Entry<String, Record> entry : prepared.entrySet())
                    {
                        restoreCancelled(cancel);
                        Record value = entry.getValue();
                        insert.clearBindings();
                        insert.bindString(1, entry.getKey());
                        insert.bindLong(2, value.completed ? 1 : 0);
                        insert.bindLong(3, value.started ? 1 : 0);
                        insert.bindLong(4, value.position);
                        insert.bindLong(5, value.duration);
                        insert.bindLong(6, value.played);
                        insert.bindLong(7, value.completedAt);
                        insert.executeInsert();
                    }
                    restoreCancelled(cancel);
                    database.setTransactionSuccessful();
                }
                finally
                {
                    database.endTransaction();
                }
            }
            catch (SQLiteException failure)
            {
                throw new IOException("Viewing-state transaction failed; restoration must not be reported as complete",
                                      failure);
            }
        }
    }

    /** Strict app-private image capture. Absent stores are read as empty without creating a database. */
    public static JSONObject captureRecovery(Context context) throws IOException, JSONException
    {
        return captureRecovery(context, Viewer.id(context));
    }

    private static JSONObject captureRecovery(Context context, long viewer) throws IOException, JSONException
    {
        synchronized (LOCK)
        {
            Map<String, Record> records = new LinkedHashMap<>();
            if (context.getDatabasePath(database(viewer)).exists())
            {
                validate(context.getDatabasePath(database(viewer)));
                try (Store helper = new Store(context, viewer);
                     Cursor rows = helper.getReadableDatabase().query("history",
                                                                      new String[] {"identity", "completed", "started",
                                                                                    "position", "duration", "played",
                                                                                    "completed_at"},
                                                                      null, null, null, null, "identity ASC"))
                {
                    while (rows.moveToNext())
                    {
                        if (rows.getType(0) != Cursor.FIELD_TYPE_STRING)
                            throw new IOException("Invalid viewing recovery identity");
                        for (int column = 1; column < 7; column++)
                            if (rows.getType(column) != Cursor.FIELD_TYPE_INTEGER)
                                throw new IOException("Invalid viewing recovery integer");
                        if (rows.getLong(1) < 0 || rows.getLong(1) > 1 || rows.getLong(2) < 0 || rows.getLong(2) > 1 ||
                            rows.getLong(3) < -2 || rows.getLong(3) > Integer.MAX_VALUE || rows.getLong(4) < 0 ||
                            rows.getLong(4) > Integer.MAX_VALUE)
                            throw new IOException("Invalid viewing recovery range");
                        if (records.size() >= 100000)
                            throw new IOException("Viewing recovery exceeds supported limits");
                        records.put(rows.getString(0),
                                    new Record(rows.getInt(1) == 1, rows.getInt(2) == 1, rows.getInt(3), rows.getInt(4),
                                               rows.getLong(5), rows.getLong(6)));
                    }
                }
                catch (RuntimeException failure)
                {
                    throw new IOException("Viewing recovery inventory unavailable", failure);
                }
            }
            return PortableViewingState.recoverySnapshot(records);
        }
    }

    /** Combined restore callers hold LOCK and coordinate a durable journal before invoking this primitive. */
    public static void replaceRecovery(Context context, JSONObject snapshot, BooleanSupplier cancel)
        throws IOException, JSONException
    {
        replaceRecovery(context, Viewer.id(context), snapshot, cancel);
    }

    /** What one user has watched becomes another's (a backup made while somebody else was watching). */
    public static void handOver(Context context, long from, long to) throws IOException, JSONException
    {
        if (from != to)
        {
            replaceRecovery(context, to, captureRecovery(context, from), () -> false);
            context.deleteDatabase(database(from));
        }
    }

    private static void replaceRecovery(Context context, long viewer, JSONObject snapshot, BooleanSupplier cancel)
        throws IOException, JSONException
    {
        Map<String, Record> prepared = PortableViewingState.validateRecoverySnapshot(snapshot);
        restoreCancelled(cancel);
        if (!Thread.holdsLock(LOCK))
            awaitWrites();
        restoreCancelled(cancel);
        synchronized (LOCK)
        {
            try (Store helper = new Store(context, viewer))
            {
                if (context.getDatabasePath(database(viewer)).exists())
                    validate(context.getDatabasePath(database(viewer)));
                SQLiteDatabase database = helper.getWritableDatabase();
                database.beginTransaction();
                try (SQLiteStatement insert = database.compileStatement(
                         "INSERT INTO history(identity,completed,started,position,duration,played,completed_at) "
                         + "VALUES(?,?,?,?,?,?,?)"))
                {
                    database.delete("history", null, null);
                    for (var entry : prepared.entrySet())
                    {
                        restoreCancelled(cancel);
                        Record value = entry.getValue();
                        insert.clearBindings();
                        insert.bindString(1, entry.getKey());
                        insert.bindLong(2, value.completed ? 1 : 0);
                        insert.bindLong(3, value.started ? 1 : 0);
                        insert.bindLong(4, value.position);
                        insert.bindLong(5, value.duration);
                        insert.bindLong(6, value.played);
                        insert.bindLong(7, value.completedAt);
                        insert.executeInsert();
                    }
                    restoreCancelled(cancel);
                    database.setTransactionSuccessful();
                }
                finally
                {
                    database.endTransaction();
                }
            }
            catch (SQLiteException failure)
            {
                throw new IOException("Viewing recovery replacement failed", failure);
            }
        }
    }

    private static void write(Context c, long viewer, String key, boolean complete, boolean started, int position,
                              int duration, long played, boolean track, boolean resume)
    {
        if (key == null || (!track && !resume))
            return;
        synchronized (LOCK)
        {
            try (Store helper = new Store(c, viewer))
            {
                SQLiteDatabase db = helper.getWritableDatabase();
                ContentValues values = new ContentValues();
                values.put("identity", key);
                Record previous = null;
                try (Cursor row = db.query("history", null, "identity=?", new String[] {key}, null, null, null))
                {
                    if (row.moveToFirst())
                        previous = new Record(row.getInt(1) != 0, row.getInt(2) != 0, row.getInt(3), row.getInt(4),
                                              row.getLong(5), row.getLong(6));
                }
                values.put("completed_at", previous != null && previous.completedAt > 0 ? previous.completedAt
                                           : track && complete                          ? played
                                                                                        : 0);
                values.put("completed", track ? (complete || previous != null && previous.completed)
                                              : previous != null && previous.completed);
                values.put("started", track ? started : previous != null && previous.started);
                values.put("position", resume ? position : previous == null ? 0 : previous.position);
                values.put("duration", Math.max(0, duration));
                values.put("played", played);
                db.insertWithOnConflict("history", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
        }
    }

    public static void record(Context c, VideoDbInfo info, boolean complete)
    {
        if (PrivateMode.isActive())
            return;
        Context app = c.getApplicationContext();
        String key = identity(info);
        int position = !tracking(c) && complete ? 0 : info.resume, duration = info.duration;
        long played = Math.max(0, info.lastTimePlayed);
        boolean track = tracking(c), resume = resumeEnabled(c);
        long revision = info.watchRevision;
        long id = info.id;
        Person viewer = Viewer.now(app);
        String title = Titles.of(info);
        WRITER.execute(() -> {
            try
            {
                if (superseded(app, id, revision))
                {
                    Diagnostics.event("viewing_superseded", "video_id", id);
                    return;
                }
                write(app, viewer.id, key, complete, true, position, duration, played, track, resume);
                if (complete && track)
                    countForMembers(app, viewer, key, duration, played, Set.of(id));
                if (track)
                    People.of(app).played(viewer.id, title, played, complete);
                notifyChanged(app);
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("history_write_failed", failure);
            }
        });
    }

    /**
     * Step 5 (NOVA 43e3d29): an older viewing never overwrites a newer watched state. A manual watched or unwatched
     * change raises the file's watch revision; a viewing that started before it is not written.
     */
    static boolean superseded(Context app, long id, long revision)
    {
        if (id < 0)
            return false;
        try (Cursor row = app.getContentResolver().query(VideoDbInfo.URI,
                                                          new String[] {VideoStore.Video.VideoColumns.WATCH_REVISION},
                                                          "_id=?", new String[] {Long.toString(id)}, null))
        {
            return row != null && row.moveToFirst() && row.getLong(0) > revision;
        }
        catch (RuntimeException unreadable)
        {
            return false;
        }
    }

    /** Users and tags: what a group finishes counts for every one of its members; where they stopped stays theirs. */
    private static void countForMembers(Context app, Person viewer, String key, int duration, long played,
                                        Set<Long> files)
    {
        for (Long member : ViewRules.countsFor(viewer))
            write(app, member, key, true, true, -2, duration, played, true, true);
        if (viewer.group())
            UserSwitch.watchedBy(app, viewer.members, files);
    }

    /** A deleted user's history, or Guest's when cleared. */
    public static void forget(Context app, long viewer)
    {
        synchronized (LOCK)
        {
            app.deleteDatabase(database(viewer));
        }
    }

    /** Publish only after the durable writer commits, closing the player-return race. */
    private static void notifyChanged(Context app)
    {
        PreviewLibraryLoader.invalidateHistoryCache(app);
        app.sendBroadcast(new Intent(app.getPackageName() + ".VIEWING_STATE_CHANGED").setPackage(app.getPackageName()));
    }

    /**
     * Marked as watched, or reset, by hand: the library's own rows first, then the history of their titles. It is all
     * written in the background, one after the other, so a page never waits for a scan that is writing; whose it is
     * and whether it counts is settled now.
     *
     * @param rows what the library's rows get
     * @param written runs in the background once they have it
     * @return whether it could be written; waiting for the answer is for workers only
     */
    public static Future<Boolean> manualChange(Context c, ContentValues rows, String where, String[] arguments,
                                               boolean complete, Runnable written)
    {
        boolean privateMode = PrivateMode.isActive();
        Context app = c.getApplicationContext();
        Person viewer = Viewer.now(app);
        return WRITER.submit(() -> {
            try
            {
                app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, rows, where, arguments);
                if (complete || !privateMode)
                {
                    markTitles(app, viewer, privateMode, where, arguments, complete);
                }
                written.run();
                return true;
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("manual_history_write_failed", failure);
                return false;
            }
        });
    }

    private static void markTitles(Context app, Person viewer, boolean privateMode, String where, String[] arguments,
                                   boolean complete)
    {
        Set<Uri> watchedUris = new HashSet<>();
        Set<Long> files = new HashSet<>();
        try (Cursor rows =
                 app.getContentResolver().query(VideoDbInfo.URI, VideoDbInfo.COLUMNS, where, arguments, null))
        {
            if (rows == null)
                return;
            while (rows.moveToNext())
            {
                VideoDbInfo info = VideoDbInfo.fromCursor(rows, false);
                if (!privateMode && info.id >= 0)
                {
                    // Step 5: this manual change is newer than any viewing still playing; theirs won't overwrite it.
                    ContentValues newer = new ContentValues();
                    newer.put(VideoStore.Video.VideoColumns.WATCH_REVISION, System.currentTimeMillis());
                    app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, newer, "_id=?",
                                                    new String[] {Long.toString(info.id)});
                }
                if (!complete)
                    PreviewSeriesJourney.reset(app, info, rows.getCount() == 1);
                if (complete && info.uri != null)
                    watchedUris.add(info.uri);
                if (privateMode)
                    continue;
                String key = identity(info);
                if (key == null)
                    continue;
                mark(app, viewer.id, key, complete, info.duration);
                if (complete)
                {
                    files.add(info.id);
                    for (Long member : ViewRules.countsFor(viewer))
                        write(app, member, key, true, true, -2, Math.max(0, info.duration),
                              System.currentTimeMillis() / 1000L, true, true);
                }
            }
            if (viewer.group() && !files.isEmpty())
                UserSwitch.watchedBy(app, viewer.members, files);
            if (!privateMode)
                notifyChanged(app);
        }
        finally
        {
            com.archos.mediacenter.video.player.SeekThumbnails.markWatched(app, watchedUris);
        }
    }

    /** Watched just now, or never: whatever was known of it before. */
    private static void mark(Context app, long viewer, String key, boolean watched, int duration)
    {
        long now = watched ? System.currentTimeMillis() / 1000L : 0;
        ContentValues record = new ContentValues();
        record.put("identity", key);
        record.put("completed", watched);
        record.put("started", watched);
        record.put("position", watched ? -2 : 0);
        record.put("duration", Math.max(0, duration));
        record.put("played", now);
        record.put("completed_at", now);
        synchronized (LOCK)
        {
            try (Store helper = new Store(app, viewer))
            {
                helper.getWritableDatabase().insertWithOnConflict("history", null, record,
                                                                  SQLiteDatabase.CONFLICT_REPLACE);
            }
        }
    }

    /** Legacy inventory cannot overwrite a write committed after its initial history snapshot. */
    private static void migrateIfAbsent(Context context, String key, boolean complete, int position, int duration,
                                        long played)
    {
        if (key == null)
            return;
        synchronized (LOCK)
        {
            try (Store helper = new Store(context, Viewer.id(context));
                 Cursor row = helper.getReadableDatabase().query("history", new String[] {"identity"}, "identity=?",
                                                                 new String[] {key}, null, null, null))
            {
                if (row.moveToFirst())
                    return;
            }
            write(context, Viewer.id(context), key, complete, true, position, duration, played, true, true);
        }
    }

    /** What is kept of a title, for the files of it that a page shows. */
    private static final class Kept
    {
        private final Map<String, Record> records;
        private final boolean resume;
        private final boolean cleared;
        private final boolean positionsReplaced;

        Kept(Context c, Map<String, Record> records)
        {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
            this.records = records;
            resume = resumeEnabled(c);
            cleared = prefs.getBoolean("supernova_history_cleared", false);
            positionsReplaced = prefs.getBoolean("supernova_positions_replaced_v2", false);
        }

        /** Watched, where you stopped and when it was last played: the title's, whichever of its files this is. */
        void on(PreviewLibraryLoader.Entry e)
        {
            Video v = (Video)e.media;
            Record previous = records.get(identity(e));
            if (previous != null)
            {
                v.applyIdentityHistory(previous.completed, previous.played, resume ? previous.position : 0);
                e.playedAt = previous.played;
            }
            else if (cleared)
            {
                // Clear also applies to legacy/offline identities not yet migrated. A restored backup's history
                // sets the same mark and leaves the positions to their own.
                int position = positionsReplaced ? 0 : Math.max(0, v.getResumeMs());
                v.applyIdentityHistory(false, 0, resume ? position : 0);
                e.playedAt = 0;
            }
            else if (positionsReplaced)
            {
                v.applyIdentityHistory(v.isWatched(), v.getLastPlayed(), 0);
            }
        }
    }

    /** Puts what is kept of these titles on them, and changes nothing that is kept. Worker only. */
    static void apply(Context c, List<PreviewLibraryLoader.Entry> entries)
    {
        if (!PrivateMode.isActive())
        {
            entries.forEach(new Kept(c, read(c))::on);
        }
    }

    /** Existing history migrates once per identity; turning tracking off never erases it. Worker only. */
    public static Map<String, Record> reconcile(Context c, List<PreviewLibraryLoader.Entry> entries)
    {
        Map<String, Record> records = read(c);
        if (PrivateMode.isActive())
            return records;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        if (prefs.getBoolean("supernova_history_migrated", false))
        {
            entries.forEach(new Kept(c, records)::on);
            return records;
        }
        boolean migrate = tracking(c);
        Kept kept = new Kept(c, records);
        for (PreviewLibraryLoader.Entry e : entries)
        {
            Video v = (Video)e.media;
            boolean seen = v.getLastPlayed() > 0 || PreviewSeriesJourney.completed(v);
            if (migrate && seen && records.get(identity(e)) == null)
                migrateIfAbsent(c, identity(e), PreviewSeriesJourney.completed(v),
                                kept.positionsReplaced ? 0 : v.getResumeMs(),
                                kept.positionsReplaced ? 0 : v.getDurationMs(), v.getLastPlayed());
            else
                kept.on(e);
        }
        prefs.edit().putBoolean("supernova_history_migrated", true).commit();
        return read(c);
    }

    private static final String FILM = "_id IN (SELECT video_id FROM movie WHERE m_online_id=?)";
    private static final String EPISODE = "_id IN (SELECT video_id FROM episode WHERE season_episode=? AND"
        + " number_episode=? AND show_episode IN (SELECT _id FROM show WHERE s_online_id=?))";

    /** The library's own rows: the files that {@code where} finds, or all of them. */
    private static void forgetIn(Context app, String where, String... which)
    {
        ContentValues never = new ContentValues();
        never.put(VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN, 0);
        never.put(VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED, 0);
        never.put(VideoStore.Video.VideoColumns.BOOKMARK, 0);
        never.put(VideoStore.Video.VideoColumns.ARCHOS_TRAKT_RESUME, 0);
        app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, never, where,
                                        where == null ? null : which);
    }

    /**
     * These titles alone, here only: Clean Up as their files are deleted (LIBRARY.md). A copy that stays counts as
     * not watched either.
     *
     * @param titles as the library knew them while their files were still in it
     * @param whole nothing is left of the show they were episodes of, so there is nowhere to go on from
     */
    public static void clear(Context c, List<VideoDbInfo> titles, boolean whole)
    {
        Context app = c.getApplicationContext();
        long viewer = Viewer.id(app);
        WRITER.execute(() -> {
            try
            {
                for (VideoDbInfo title : titles)
                {
                    String key = identity(title);
                    if (key != null)
                        mark(app, viewer, key, false, title.duration);
                    if (key != null && key.startsWith("tmdb:movie:"))
                        forgetIn(app, FILM, title.scraperMovieId);
                    else if (key != null && key.startsWith("tmdb:tv:"))
                        forgetIn(app, EPISODE, Integer.toString(title.scraperSeasonNr),
                                 Integer.toString(title.scraperEpisodeNr), title.scraperShowId);
                    PreviewSeriesJourney.reset(app, title, !whole);
                }
                notifyChanged(app);
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("history_clear_failed", failure);
            }
        });
    }

    /** Where you stopped and what you have watched are forgotten, here only (SETTINGS.md, round 3). */
    public static void clear(Context c, Runnable done)
    {
        Context app = c.getApplicationContext();
        WRITER.execute(() -> {
            try
            {
                // Update the existing local watched view too, without syncing remote accounts.
                forgetIn(app, null);
                synchronized (LOCK)
                {
                    try (Store helper = new Store(app, Viewer.id(app)))
                    {
                        helper.getWritableDatabase().execSQL(
                            "UPDATE history SET completed=0, started=0, played=0, completed_at=0, position=0");
                        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(app);
                        SharedPreferences.Editor edit = p.edit()
                                                            .putBoolean("supernova_history_migrated", true)
                                                            .putBoolean("supernova_history_cleared", true)
                                                            .putBoolean("supernova_positions_replaced_v2", true);
                        for (String key : p.getAll().keySet())
                            if (key.startsWith("preview_journey41:"))
                                edit.remove(key);
                        if (!edit.commit())
                            throw new IllegalStateException("History preferences could not be saved");
                    }
                }
                notifyChanged(app);
                new Handler(Looper.getMainLooper()).post(done);
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("history_clear_failed", failure);
                new Handler(Looper.getMainLooper())
                    .post(()
                              -> Toast
                                     .makeText(app, "History could not be cleared. Please retry or export diagnostics.",
                                               Toast.LENGTH_LONG)
                                     .show());
            }
        });
    }

    public static void export(Context c, File destination) throws IOException
    {
        awaitWrites();
        synchronized (LOCK)
        {
            try (Store helper = new Store(c, Viewer.id(c)))
            {
                SQLiteDatabase db = helper.getWritableDatabase();
                try (Cursor checkpoint = db.rawQuery("PRAGMA wal_checkpoint(FULL)", null))
                {
                    if (!checkpoint.moveToFirst() || checkpoint.getInt(0) != 0)
                        throw new IOException("Viewing history is busy");
                }
                try (InputStream in = new FileInputStream(c.getDatabasePath(database(Viewer.id(c))));
                     OutputStream out = new FileOutputStream(destination))
                {
                    byte[] bytes = new byte[65536];
                    int n;
                    while ((n = in.read(bytes)) != -1)
                        out.write(bytes, 0, n);
                }
            }
            try (SQLiteDatabase copy =
                     SQLiteDatabase.openDatabase(destination.getPath(), null, SQLiteDatabase.OPEN_READWRITE))
            {
                SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(c);
                boolean history = p.getBoolean("supernova_backup_history", true),
                        resume = p.getBoolean("supernova_backup_resume", true);
                if (!history)
                    copy.execSQL("UPDATE history SET completed=0,started=0,played=0,completed_at=0,position=CASE "
                                 + "WHEN position<0 THEN 0 ELSE position END");
                if (!resume)
                    copy.execSQL("UPDATE history SET position=0");
                if (!history)
                    copy.execSQL("DELETE FROM history WHERE position<=0");
                copy.execSQL("VACUUM");
            }
        }
    }

    public static void validate(File file) throws IOException
    {
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
             Cursor check = db.rawQuery("PRAGMA quick_check", null))
        {
            if (db.getVersion() != 1 || !check.moveToFirst() || !"ok".equals(check.getString(0)))
                throw new IOException("Unsupported or damaged viewing history");
            try (Cursor tables =
                     db.rawQuery("SELECT name,type FROM sqlite_master WHERE name NOT LIKE 'sqlite_%'", null))
            {
                while (tables.moveToNext())
                    if (!tables.getString(1).equals("table") ||
                        !Set.of("history", "android_metadata").contains(tables.getString(0)))
                        throw new IOException("Unexpected history database objects");
            }
            try (Cursor metadata =
                     db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='android_metadata'", null))
            {
                if (metadata.moveToFirst())
                {
                    try (Cursor schema = db.rawQuery("PRAGMA table_info(android_metadata)", null))
                    {
                        if (schema.getCount() != 1 || !schema.moveToFirst() || !"locale".equals(schema.getString(1)))
                            throw new IOException("Unexpected history metadata");
                    }
                    try (Cursor locale = db.rawQuery("SELECT locale FROM android_metadata", null))
                    {
                        while (locale.moveToNext())
                            if (locale.isNull(0) || !locale.getString(0).matches("[A-Za-z0-9_-]{1,40}"))
                                throw new IOException("Invalid history locale");
                    }
                }
            }
            Set<String> columns = new HashSet<>();
            try (Cursor schema = db.rawQuery("PRAGMA table_info(history)", null))
            {
                while (schema.moveToNext())
                {
                    String column = schema.getString(1);
                    boolean identity = column.equals("identity");
                    if (!(identity ? "TEXT" : "INTEGER").equalsIgnoreCase(schema.getString(2)) ||
                        schema.getInt(5) != (identity ? 1 : 0) || !identity && schema.getInt(3) != 1 ||
                        !schema.isNull(4))
                        throw new IOException("Unexpected history column contract");
                    columns.add(column);
                }
            }
            if (!columns.equals(
                    Set.of("identity", "completed", "started", "position", "duration", "played", "completed_at")))
                throw new IOException("Unexpected history fields");
            try (Cursor rows = db.rawQuery(
                     "SELECT identity,completed,started,position,duration,played,completed_at FROM history", null))
            {
                while (rows.moveToNext())
                    if (rows.isNull(0) ||
                        !rows.getString(0).matches(
                            "tmdb:(movie:[1-9][0-9]*|tv:[1-9][0-9]*:[0-9]+:[1-9][0-9]*)|file:[0-9a-f]{64}") ||
                        rows.getInt(1) < 0 || rows.getInt(1) > 1 || rows.getInt(2) < 0 || rows.getInt(2) > 1 ||
                        rows.getLong(3) < -2 || rows.getLong(3) > Integer.MAX_VALUE || rows.getLong(4) < 0 ||
                        rows.getLong(4) > Integer.MAX_VALUE || rows.getLong(5) < 0 || rows.getLong(6) < 0)
                        throw new IOException("Invalid viewing history");
            }
        }
        catch (RuntimeException failure)
        {
            throw new IOException("Invalid viewing history database", failure);
        }
    }

    private ViewingHistory()
    {
    }
}
