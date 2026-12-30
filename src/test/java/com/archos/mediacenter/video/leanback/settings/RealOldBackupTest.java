package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediaprovider.video.VideoOpenHelper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.io.InputStream;
import java.util.Set;

/**
 * The audit's loose end (R386): a backup that 0.159.3 itself wrote, restored by today's code. The backup in
 * {@code src/test/resources/backup-0.159.3} is of a made-up library; its README says how it was made.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class RealOldBackupTest
{
    private static final String[] FILMS = {"Harbour Lights", "The Salt Road", "Paper Boats"};
    private Application app;
    private SharedPreferences settings;
    private BackupOperationModel model;

    /** The same films, scanned and matched afresh by the version of today. */
    @Before
    public void anEmptySupernovaWithTheSameFiles()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        settings = PreferenceManager.getDefaultSharedPreferences(app);
        settings.edit().clear().commit();
        app.deleteDatabase("media.db");
        try (VideoOpenHelper helper = new VideoOpenHelper(app))
        {
            SQLiteDatabase library = helper.getWritableDatabase();
            for (int i = 0; i < FILMS.length; i++)
            {
                String file = FILMS[i] + " (2001).mkv";
                library.execSQL("INSERT INTO files(_id,remote_id,media_type,_data,_display_name,title,_size,duration)"
                    + " VALUES(?,?,3,?,?,?,2100000000,5400000)",
                    new Object[] {20 + i, 20 + i, "smb://nas/films/" + file, file, FILMS[i]});
                library.execSQL("INSERT INTO MOVIE(_id,video_id,m_online_id,name_movie,year_movie)"
                    + " VALUES(?,?,?,?,2001)", new Object[] {200 + i, 20 + i, 501 + i, FILMS[i]});
                library.execSQL("UPDATE files SET ArchosMediaScraper_type=11,ArchosMediaScraper_id=? WHERE _id=?",
                                new Object[] {200 + i, 20 + i});
            }
        }
        model = new BackupOperationModel(app, Runnable::run);
    }

    private long number(int film, String column)
    {
        try (VideoOpenHelper helper = new VideoOpenHelper(app);
             Cursor row = helper.getReadableDatabase().rawQuery("SELECT " + column + " FROM video WHERE _id=?",
                                                                new String[] {Integer.toString(20 + film)}))
        {
            assertTrue(row.moveToFirst());
            return row.getLong(0);
        }
    }

    @Test
    public void everythingInItComesBackButTheSettingsThatHaveGone() throws Exception
    {
        try (InputStream backup = getClass().getResourceAsStream("/backup-0.159.3/backup.zip"))
        {
            model.open(backup);
        }
        assertEquals(model.current().message, BackupOperationModel.Phase.REVIEW, model.current().phase);
        Set<BackupCategory> all = model.current().categories;
        assertTrue(all.toString(), all.containsAll(Set.of(BackupCategory.LIBRARY, BackupCategory.HOME,
            BackupCategory.HIDDEN, BackupCategory.PINNED, BackupCategory.HISTORY, BackupCategory.POSITIONS)));
        model.preview(all);
        assertEquals(model.current().message, BackupOperationModel.Phase.RESTORE_PREVIEW, model.current().phase);
        model.preview(all);
        // The two films with their own choices for playing get them as they are next played.
        assertEquals("every title is found again", 2, model.current().unresolved);
        model.confirm();
        assertEquals(model.current().message, BackupOperationModel.Phase.RESTORED, model.current().phase);

        assertEquals(7, settings.getInt("preview_accent41", 0));
        assertEquals("1252", settings.getString("codepage", null));
        assertTrue(settings.getBoolean("subtitles_hide_default", false));
        assertFalse(settings.getBoolean("supernova_keep_search_history", true));
        for (String gone : new String[] {"app_theme", "hide_watched", "smart_recently_rows",
                                         "enable_tv_refreshrate_switch_mode"})
        {
            assertFalse(gone, settings.contains(gone));
        }
        assertEquals(1, number(2, "Archos_hiddenByUser"));
        assertEquals(0, number(0, "Archos_hiddenByUser"));
        assertEquals(1, number(1, "Nova_pinned > 0"));
        String history = ViewingHistory.captureRecovery(app).toString();
        assertTrue(history, history.contains("\"tmdb:movie:501\",\"completed\":false,\"started\":true,"
            + "\"position\":1800000,\"duration\":5400000"));
        assertTrue(history, history.contains("\"tmdb:movie:502\",\"completed\":true"));
    }
}
