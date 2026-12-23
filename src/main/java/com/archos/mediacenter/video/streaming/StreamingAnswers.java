package com.archos.mediacenter.video.streaming;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * R4 (owner, 4 Dec 2026; BRIEF_0158_D §3): the streaming check wrote every answer into settings, three values a title,
 * hundreds at a time, so settings changed all through a backup and the sweep competed with the remote. Answers now
 * live in their own small database: kept for three days, written in batches (one transaction a second, never one per
 * title), and never in settings. Older answers held in settings are moved here once and taken out of settings.
 */
public final class StreamingAnswers
{
    /** How long an answer is trusted: days, not hours (was 6 h). */
    public static final long KEEP_MS = TimeUnit.DAYS.toMillis(3);
    /** How long "TMDB doesn't have this" is trusted. */
    public static final long MISSING_MS = TimeUnit.DAYS.toMillis(3);
    static final long BATCH_MS = 1000;
    private static final String DATABASE = "streaming_answers.db";

    /** One stored answer: the providers it lists, the country's raw answer, and when it was asked. */
    public record Answer(Set<String> providers, String snapshot, long at)
    {
    }

    private static final Object LOCK = new Object();
    private static final Map<String, Answer> PENDING = new HashMap<>();
    /** Every answer, in memory: reads (the page filters ask on the main thread) never touch the disk. */
    private static final Map<String, Answer> MEMORY = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile boolean loaded;
    private static final Map<String, Long> PENDING_MISSING = new HashMap<>();
    private static final Map<Long, Long> PENDING_CORRECTED = new HashMap<>();
    private static final List<Consumer<List<String>>> LISTENERS = new CopyOnWriteArrayList<>();
    private static final ScheduledExecutorService WRITER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaStreamingAnswers");
        thread.setDaemon(true);
        return thread;
    });
    private static Helper helper;
    private static Context helperFor;
    /** The write that is booked; null when there is none. */
    private static ScheduledFuture<?> booked;
    private static boolean migrated;

    private StreamingAnswers()
    {
    }

    private static final class Helper extends SQLiteOpenHelper
    {
        Helper(Context context)
        {
            super(context, DATABASE, null, 1);
        }

        @Override
        public void onCreate(SQLiteDatabase db)
        {
            db.execSQL("CREATE TABLE answers(key TEXT PRIMARY KEY, providers TEXT NOT NULL, snapshot TEXT NOT NULL,"
                       + " at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE missing(key TEXT PRIMARY KEY, at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE corrected(tvdb INTEGER PRIMARY KEY, tmdb INTEGER NOT NULL)");
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int from, int to)
        {
        }
    }

    private static SQLiteDatabase db(Context context)
    {
        synchronized (LOCK)
        {
            Context app = context.getApplicationContext();
            if (helper == null || helperFor != app)
            {
                // One app on the Shield; a new one only in tests, each with its own data folder.
                helper = new Helper(app);
                helperFor = app;
                migrated = false;
                loaded = false;
            }
            SQLiteDatabase database = helper.getWritableDatabase();
            if (!migrated)
            {
                migrated = true;
                moveOutOfSettings(context, database);
            }
            if (!loaded)
            {
                loaded = true;
                load(database);
            }
            return database;
        }
    }

    private static void load(SQLiteDatabase database)
    {
        long oldest = System.currentTimeMillis() - KEEP_MS;
        try (Cursor row = database.rawQuery("SELECT key,providers,snapshot,at FROM answers WHERE at>=?",
                                            new String[] {String.valueOf(oldest)}))
        {
            while (row.moveToNext())
                MEMORY.putIfAbsent(row.getString(0), new Answer(split(row.getString(1)), row.getString(2),
                                                                row.getLong(3)));
        }
    }

    /** Loads the answers into memory; call from a worker at start so the first page filter doesn't. */
    public static void warm(Context context)
    {
        try
        {
            db(context);
        }
        catch (RuntimeException unavailable)
        {
            // Answers are a cache: none loaded just means they are asked for again.
        }
    }

    /** Told after each batch is written, with the keys written ("movie:42:GB:-1"). */
    public static void listen(Consumer<List<String>> listener)
    {
        LISTENERS.add(listener);
    }

    public static void unlisten(Consumer<List<String>> listener)
    {
        LISTENERS.remove(listener);
    }

    // ---- Reads -----------------------------------------------------------------------------------------------------

    /** The stored answer for a key, or null when none or older than three days. */
    public static Answer answer(Context context, String key)
    {
        if (!loaded)
            warm(context);
        Answer answer = MEMORY.get(key);
        if (answer == null)
            return null;
        long age = System.currentTimeMillis() - answer.at();
        return age < 0 || age >= KEEP_MS ? null : answer;
    }

    /** True when TMDB said in the last three days that it doesn't have this. */
    public static boolean missing(Context context, String key)
    {
        Long at;
        synchronized (LOCK)
        {
            at = PENDING_MISSING.get(key);
        }
        if (at == null)
        {
            try (Cursor row = db(context).rawQuery("SELECT at FROM missing WHERE key=?", new String[] {key}))
            {
                at = row.moveToFirst() ? row.getLong(0) : 0L;
            }
            catch (RuntimeException unavailable)
            {
                return false;
            }
        }
        return at > 0 && System.currentTimeMillis() - at < MISSING_MS;
    }

    /** The TMDB id found for a TVDB id: -1 not yet asked, 0 asked and none found, else the id. */
    public static long corrected(Context context, long tvdb)
    {
        synchronized (LOCK)
        {
            Long pending = PENDING_CORRECTED.get(tvdb);
            if (pending != null)
                return pending;
        }
        try (Cursor row = db(context).rawQuery("SELECT tmdb FROM corrected WHERE tvdb=?",
                                               new String[] {String.valueOf(tvdb)}))
        {
            return row.moveToFirst() ? row.getLong(0) : -1;
        }
        catch (RuntimeException unavailable)
        {
            return -1;
        }
    }

    // ---- Writes (batched) ------------------------------------------------------------------------------------------

    public static void putAnswer(Context context, String key, Set<String> providers, String snapshot, long at)
    {
        synchronized (LOCK)
        {
            Answer answer = new Answer(new HashSet<>(providers), snapshot, at);
            MEMORY.put(key, answer);
            PENDING.put(key, answer);
            book(context);
        }
    }

    public static void putMissing(Context context, String key, long at)
    {
        synchronized (LOCK)
        {
            PENDING_MISSING.put(key, at);
            book(context);
        }
    }

    public static void putCorrected(Context context, long tvdb, long tmdb)
    {
        synchronized (LOCK)
        {
            PENDING_CORRECTED.put(tvdb, tmdb);
            book(context);
        }
    }

    private static void book(Context context)
    {
        if (booked != null)
            return;
        Context app = context.getApplicationContext();
        booked = WRITER.schedule(() -> flush(app), BATCH_MS, TimeUnit.MILLISECONDS);
    }

    /** The booked write is taken back: its answers are written now, or forgotten. */
    private static void unbook()
    {
        if (booked != null)
            booked.cancel(false);
        booked = null;
    }

    /** Writes everything waiting in one transaction; returns how many answers it wrote. */
    public static int flush(Context context)
    {
        Map<String, Answer> answers;
        Map<String, Long> missing;
        Map<Long, Long> corrected;
        synchronized (LOCK)
        {
            unbook();
            answers = new HashMap<>(PENDING);
            missing = new HashMap<>(PENDING_MISSING);
            corrected = new HashMap<>(PENDING_CORRECTED);
        }
        if (answers.isEmpty() && missing.isEmpty() && corrected.isEmpty())
            return 0;
        SQLiteDatabase database = db(context);
        database.beginTransaction();
        try
        {
            for (Map.Entry<String, Answer> entry : answers.entrySet())
            {
                ContentValues values = new ContentValues(4);
                values.put("key", entry.getKey());
                values.put("providers", String.join(",", entry.getValue().providers()));
                values.put("snapshot", entry.getValue().snapshot());
                values.put("at", entry.getValue().at());
                database.insertWithOnConflict("answers", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            for (Map.Entry<String, Long> entry : missing.entrySet())
            {
                ContentValues values = new ContentValues(2);
                values.put("key", entry.getKey());
                values.put("at", entry.getValue());
                database.insertWithOnConflict("missing", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            for (Map.Entry<Long, Long> entry : corrected.entrySet())
            {
                ContentValues values = new ContentValues(2);
                values.put("tvdb", entry.getKey());
                values.put("tmdb", entry.getValue());
                database.insertWithOnConflict("corrected", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            database.delete("answers", "at<?", new String[] {String.valueOf(System.currentTimeMillis() - KEEP_MS)});
            database.setTransactionSuccessful();
        }
        finally
        {
            database.endTransaction();
        }
        synchronized (LOCK)
        {
            answers.forEach((key, value) -> PENDING.remove(key, value));
            missing.forEach((key, value) -> PENDING_MISSING.remove(key, value));
            corrected.forEach((key, value) -> PENDING_CORRECTED.remove(key, value));
        }
        List<String> keys = new ArrayList<>(answers.keySet());
        for (Consumer<List<String>> listener : LISTENERS)
            listener.accept(Collections.unmodifiableList(keys));
        return answers.size();
    }

    /** Tests: forget everything. */
    public static void clear(Context context)
    {
        synchronized (LOCK)
        {
            unbook();
            PENDING.clear();
            MEMORY.clear();
            PENDING_MISSING.clear();
            PENDING_CORRECTED.clear();
        }
        SQLiteDatabase database = db(context);
        database.delete("answers", null, null);
        database.delete("missing", null, null);
        database.delete("corrected", null, null);
    }

    private static Set<String> split(String providers)
    {
        Set<String> set = new HashSet<>();
        for (String provider : providers.split(","))
            if (!provider.isEmpty())
                set.add(provider);
        return set;
    }

    /** Answers kept in settings by 0.158.18 and before: moved here once, then taken out of settings in one write. */
    private static void moveOutOfSettings(Context context, SharedPreferences prefs, SQLiteDatabase database)
    {
        Map<String, ?> all = prefs.getAll();
        List<String> old = new ArrayList<>();
        database.beginTransaction();
        try
        {
            for (Map.Entry<String, ?> entry : all.entrySet())
            {
                String name = entry.getKey();
                if (name.startsWith("streaming_known_at:"))
                {
                    String key = name.substring("streaming_known_at:".length());
                    Object providers = all.get("streaming_known:" + key);
                    Object snapshot = all.get("streaming_snapshot:" + key);
                    if (providers instanceof Set && snapshot instanceof String && entry.getValue() instanceof Long)
                    {
                        ContentValues values = new ContentValues(4);
                        values.put("key", key);
                        @SuppressWarnings("unchecked") Set<String> set = (Set<String>) providers;
                        values.put("providers", String.join(",", set));
                        values.put("snapshot", (String) snapshot);
                        values.put("at", (Long) entry.getValue());
                        database.insertWithOnConflict("answers", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                    }
                }
                if (oldKey(name))
                    old.add(name);
            }
            database.setTransactionSuccessful();
        }
        finally
        {
            database.endTransaction();
        }
        if (old.isEmpty())
            return;
        SharedPreferences.Editor editor = prefs.edit();
        for (String name : old)
            editor.remove(name);
        editor.apply();
    }

    private static void moveOutOfSettings(Context context, SQLiteDatabase database)
    {
        try
        {
            moveOutOfSettings(context, StreamingRepository.prefs(context), database);
        }
        catch (RuntimeException kept)
        {
            // The old answers just stay where they were; they are only a cache.
        }
    }

    /** The settings names 0.158.18 and before used for answers. Pure. */
    static boolean oldKey(String name)
    {
        return name.startsWith("streaming_known:") || name.startsWith("streaming_known_at:")
            || name.startsWith("streaming_snapshot:") || name.startsWith("streaming_missing:")
            || name.startsWith("streaming_tvdb_checked:") || name.startsWith("streaming_tmdb_for:");
    }
}
