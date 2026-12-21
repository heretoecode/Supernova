package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Watched counts take two copies of an episode as one, and keep seasons and episodes apart. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class SeasonsWatchedCountTest
{
    private static final int END = PlayerActivity.LAST_POSITION_END;

    private static int count(boolean wholeShow, int[][] rows)
    {
        try (SQLiteDatabase db = SQLiteDatabase.create(null))
        {
            db.execSQL("CREATE TABLE media (" + VideoColumns.SCRAPER_E_SEASON + " INTEGER,"
                       + VideoColumns.SCRAPER_E_EPISODE + " INTEGER," + VideoColumns.BOOKMARK + " INTEGER)");
            for (int[] row : rows)
            {
                db.execSQL("INSERT INTO media VALUES (?,?,?)", new Object[] {row[0], row[1], row[2]});
            }
            try (Cursor cursor = db.rawQuery("SELECT " + LibraryRows.watchedCount(wholeShow) + " FROM media", null))
            {
                assertTrue(cursor.moveToFirst());
                return cursor.getInt(0);
            }
        }
    }

    @Test
    public void wholeShowCountDistinguishesSeasonAndEpisodeWhileDeduplicatingVersions()
    {
        assertEquals(2, count(true, new int[][] {{1, 1, END}, {1, 1, END}, {2, 1, END}, {1, 2, 0}}));
    }

    @Test
    public void twoWatchedEncodesDoNotMarkAnotherEpisodeWatched()
    {
        assertEquals(1, count(false, new int[][] {{1, 1, END}, {1, 1, END}, {1, 2, 0}}));
    }
}
