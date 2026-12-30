package com.archos.mediacenter.video.leanback;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;
import android.provider.BaseColumns;
import android.text.TextUtils;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * What looking into a file found and the library's own database doesn't keep: its dynamic range and its kind of Dolby
 * Vision; and of a file that couldn't be read, when to try again. One small row a file (R383): it was up to four
 * settings a file, all held in memory for good, and the whole lot written anew after every single file.
 */
final class MeasuredFiles extends SQLiteOpenHelper
{
    /** A file that couldn't be read is tried again after this long, then after ever longer, at most the second. */
    static final long AGAIN_MS = TimeUnit.MINUTES.toMillis(30);
    static final long AGAIN_MOST_MS = TimeUnit.DAYS.toMillis(7);

    private static final String DATABASE = "measured-files.db";
    /** Where it stood up to 0.161; what is there moves here once. */
    static final String SETTINGS = "preview-technical-v1";
    private static final String KEY = "135:";
    /** Up to this many files are asked for by number; for more, the table is read through. */
    private static final int FEW = 400;
    private static final String[] COLUMNS = {"id", "bytes", "modified", "again", "hdr", "profile", "compatibility",
        "tracks"};

    private static MeasuredFiles store;
    private static Context storeFor;

    private final Context context;

    private MeasuredFiles(Context context)
    {
        super(context, DATABASE, null, 2);
        this.context = context;
    }

    private static synchronized MeasuredFiles store(Context context)
    {
        Context app = context.getApplicationContext();
        if (store == null || storeFor != app)
        {
            store = new MeasuredFiles(app);
            storeFor = app;
        }
        return store;
    }

    @Override
    public void onCreate(SQLiteDatabase db)
    {
        db.execSQL("CREATE TABLE file(id INTEGER PRIMARY KEY, bytes INTEGER NOT NULL, modified INTEGER NOT NULL, "
                   + "again INTEGER NOT NULL, tries INTEGER NOT NULL, hdr TEXT NOT NULL, profile INTEGER NOT NULL, "
                   + "compatibility INTEGER NOT NULL, tracks TEXT)");
        SharedPreferences old = context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE);
        for (String name : old.getAll().keySet())
        {
            if (name.startsWith("complete:" + KEY))
            {
                moveHere(db, old, name.substring("complete:".length()));
            }
        }
    }

    private static void moveHere(SQLiteDatabase db, SharedPreferences old, String key)
    {
        String[] file = key.substring(KEY.length()).split(":");
        try
        {
            db.insertWithOnConflict("file", null,
                                    row(Long.parseLong(file[0]), Long.parseLong(file[1]), Long.parseLong(file[2]), 0, 0,
                                        old.getString("hdr:" + key, ""), old.getInt("dv-profile:" + key, 0),
                                        old.getInt("dv-compat:" + key, 0)),
                                    SQLiteDatabase.CONFLICT_REPLACE);
        }
        catch (IndexOutOfBoundsException | NumberFormatException | ClassCastException unreadable)
        {
            // This one file is simply looked into again.
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to)
    {
        db.execSQL("ALTER TABLE file ADD COLUMN tracks TEXT");
    }

    @Override
    public void onOpen(SQLiteDatabase db)
    {
        if (Build.VERSION.SDK_INT >= 24)
        {
            context.deleteSharedPreferences(SETTINGS);
        }
    }

    private static ContentValues row(long id, long bytes, long modified, long again, int tries, String hdr, int profile,
                                     int compatibility)
    {
        ContentValues row = new ContentValues(8);
        row.put("id", id);
        row.put("bytes", bytes);
        row.put("modified", modified);
        row.put("again", again);
        row.put("tries", tries);
        row.put("hdr", hdr == null ? "" : hdr);
        row.put("profile", profile);
        row.put("compatibility", compatibility);
        return row;
    }

    private static long number(Entry file)
    {
        return ((Video) file.media).getId();
    }

    /** Puts on these files what is known of them; one that has changed since is a new file. Worker only. */
    static void onto(Context context, List<Entry> files)
    {
        Map<Long, Entry> byNumber = new HashMap<>();
        for (Entry file : files)
        {
            if (file.media instanceof Video)
            {
                byNumber.put(number(file), file);
            }
        }
        if (byNumber.isEmpty())
        {
            return;
        }
        String which = byNumber.size() > FEW ? null : "id IN (" + TextUtils.join(",", byNumber.keySet()) + ")";
        try (Cursor row = store(context).getReadableDatabase().query("file", COLUMNS, which, null, null, null, null))
        {
            while (row.moveToNext())
            {
                Entry file = byNumber.get(row.getLong(0));
                if (file != null && file.bytes == row.getLong(1) && file.modified == row.getLong(2))
                {
                    file.measureAgainAt = row.getLong(3);
                    file.measured = file.measureAgainAt == 0;
                    onto(file, row.getString(4), row.getInt(5), row.getInt(6));
                    String tracks = row.getString(7);
                    file.tracks = tracks == null ? null : tracks.intern();
                }
            }
        }
        catch (SQLiteException unavailable)
        {
            Diagnostics.error("measured_files_unavailable", unavailable);
        }
    }

    static void onto(Entry file, String hdr, int profile, int compatibility)
    {
        file.hdr = hdr.intern();
        Video video = (Video) file.media;
        video.setPreviewDynamicRange(file.hdr);
        video.setPreviewDolbyVision(profile, compatibility);
    }

    /** These files have been looked into, and carry what was found. Worker only. */
    static void found(Context context, List<Entry> files)
    {
        SQLiteDatabase db = store(context).getWritableDatabase();
        db.beginTransaction();
        try
        {
            for (Entry file : files)
            {
                Video video = (Video) file.media;
                ContentValues row = row(number(file), file.bytes, file.modified, 0, 0, file.hdr,
                                        video.getPreviewDolbyVisionProfile(),
                                        video.getPreviewDolbyVisionCompatibility());
                row.put("tracks", file.tracks);
                db.insertWithOnConflict("file", null, row, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
        for (Entry file : files)
        {
            file.measureAgainAt = 0;
            file.measured = true;
        }
    }

    /** A file couldn't be read: later, and each time it fails again later still. Worker only. */
    static void failed(Context context, Entry file, long now)
    {
        int tries = 0;
        try (Cursor row = store(context).getReadableDatabase().rawQuery(
                 "SELECT tries FROM file WHERE id=? AND bytes=? AND modified=?",
                 new String[] {String.valueOf(number(file)), String.valueOf(file.bytes), String.valueOf(file.modified)}))
        {
            tries = row.moveToFirst() ? row.getInt(0) : 0;
        }
        catch (SQLiteException unavailable)
        {
            Diagnostics.error("measured_files_unavailable", unavailable);
        }
        file.measureAgainAt = now + pause(tries);
        try
        {
            store(context).getWritableDatabase().insertWithOnConflict(
                "file", null, row(number(file), file.bytes, file.modified, file.measureAgainAt, tries + 1, "", 0, 0),
                SQLiteDatabase.CONFLICT_REPLACE);
        }
        catch (SQLiteException full)
        {
            Diagnostics.error("measured_files_unavailable", full);
        }
    }

    /** Half an hour, two hours, eight, a day and a half, five days, then a week each time. Pure. */
    static long pause(int triesBefore)
    {
        return Math.min(AGAIN_MOST_MS, AGAIN_MS << Math.min(2 * triesBefore, 10));
    }

    /** Files that are no longer in the library are forgotten. Worker only. */
    static void tidy(Context context)
    {
        try
        {
            Set<Long> library = numbers(context.getContentResolver().query(
                VideoStore.Video.Media.EXTERNAL_CONTENT_URI, new String[] {BaseColumns._ID}, null, null, null));
            if (library.isEmpty())
            {
                // No answer, or a library being set up again: no reason to forget everything.
                return;
            }
            SQLiteDatabase db = store(context).getWritableDatabase();
            List<Long> gone = new ArrayList<>(numbers(db.rawQuery("SELECT id FROM file", null)));
            gone.removeAll(library);
            db.beginTransaction();
            try
            {
                for (long file : gone)
                {
                    db.delete("file", "id=" + file, null);
                }
                db.setTransactionSuccessful();
            }
            finally
            {
                db.endTransaction();
            }
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("measured_files_unavailable", unavailable);
        }
    }

    private static Set<Long> numbers(Cursor rows)
    {
        Set<Long> numbers = new HashSet<>();
        if (rows == null)
        {
            return numbers;
        }
        try (rows)
        {
            while (rows.moveToNext())
            {
                numbers.add(rows.getLong(0));
            }
        }
        return numbers;
    }
}
