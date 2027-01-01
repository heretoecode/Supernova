package com.archos.mediacenter.video.transfers;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.archos.mediaprovider.video.VideoStore;

/** What the library knows of a file that belongs to the title, not to the file: how far it was watched, and when. */
public final class FileProgress
{
    static final String[] COLUMNS = {
        VideoStore.Video.VideoColumns.BOOKMARK,
        VideoStore.Video.VideoColumns.ARCHOS_BOOKMARK,
        VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED,
        VideoStore.Video.VideoColumns.ARCHOS_PLAYER_PARAMS,
        VideoStore.Video.VideoColumns.ARCHOS_PLAYER_SUBTITLE_DELAY,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_LIBRARY,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_RESUME
    };

    private FileProgress()
    {
    }

    /** Null for a file the library doesn't have. */
    public static ContentValues read(Context context, String path)
    {
        try (Cursor row = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, COLUMNS,
                 VideoStore.MediaColumns.DATA + "=?", new String[] {path}, null))
        {
            return row == null || !row.moveToFirst() ? null : of(row);
        }
    }

    /** {@code row} begins with {@link #COLUMNS}. */
    static ContentValues of(Cursor row)
    {
        ContentValues values = new ContentValues();
        for (int index = 0; index < COLUMNS.length; index++)
        {
            if (!row.isNull(index))
            {
                values.put(COLUMNS[index], row.getString(index));
            }
        }
        return values;
    }

    public static void write(Context context, String path, ContentValues progress)
    {
        if (progress.size() > 0)
        {
            context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, progress,
                                                VideoStore.MediaColumns.DATA + "=?", new String[] {path});
        }
    }

    /** When it was last played, in seconds; 0 for never. */
    public static long played(ContentValues progress)
    {
        String at = progress.getAsString(VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED);
        return at == null || at.isEmpty() ? 0 : Long.parseLong(at);
    }
}
