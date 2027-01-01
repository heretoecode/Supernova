package com.archos.mediacenter.video.diagnostics;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.archos.mediaprovider.video.VideoOpenHelper;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * The library's database as an older version laid it out, with one made-up film in it (the test expansion, check 37).
 * The app's own steps make it, stopped at the wanted version. It lies beside the real one; the check puts it in place.
 */
final class HealthOldDatabase extends VideoOpenHelper
{
    static final String NAME = "health-old.db";
    private static final long FILM = 31;
    private static final int PLACE_MS = 4444;

    private HealthOldDatabase(Context context, int version)
    {
        super(context, NAME, version);
    }

    static JSONObject made(Context context, int version, String film) throws JSONException
    {
        context.deleteDatabase(NAME);
        try (HealthOldDatabase helper = new HealthOldDatabase(context, version))
        {
            SQLiteDatabase database = helper.getWritableDatabase();
            ContentValues row = new ContentValues();
            row.put("_id", FILM);
            row.put("_data", film);
            row.put("_display_name", film.substring(film.lastIndexOf('/') + 1));
            row.put("title", "An Old Friend");
            row.put("bookmark", PLACE_MS);
            row.put("media_type", 3);
            row.put("mime_type", "video/x-matroska");
            row.put("storage_id", 1);
            long into = database.insertOrThrow("files", null, row);
            // One file, not a file and its journal: it is moved by the check
            database.disableWriteAheadLogging();
            return new JSONObject().put("version", database.getVersion()).put("row", into);
        }
    }

    /** What has become of the film: its row in the library's database as it is now. */
    static JSONObject film(Context context, String film) throws JSONException
    {
        java.io.File file = context.getDatabasePath("media-v64.db");
        try (SQLiteDatabase now = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READWRITE);
             android.database.Cursor row = now.rawQuery("SELECT bookmark, title FROM files WHERE _data = ?",
                                                        new String[] {film}))
        {
            JSONObject told = new JSONObject().put("version", now.getVersion()).put("rows", row.getCount());
            if (row.moveToFirst())
                told.put("place", row.getLong(0)).put("title", row.getString(1));
            return told;
        }
    }
}
