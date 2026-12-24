package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.os.Environment;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.LogicalBackupCatalog;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediacenter.video.utils.backup.MediaStateRecovery;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;
import com.archos.mediaprovider.VideoDb;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.ShowTags;

import java.io.File;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.util.ReflectionHelpers;

/** Everything is backed up from a library as a scan leaves it: on the device's own storage and on a server. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class BackUpNowTest
{
    private Application app;
    private SharedPreferences prefs;

    @Before
    public void start()
    {
        app = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        // The backup reads the file on disk, so each test's library has to be a new one, in its own place
        ReflectionHelpers.setStaticField(VideoDb.class, "instance", null);
        RealLibrary.empty();
    }

    @Test
    public void filmsOnTheDevicesOwnStorage() throws Exception
    {
        String own = Environment.getExternalStorageDirectory() + "/Movies/Supernova";
        RealLibrary.folders("file://" + own);
        holds(own);
    }

    @Test
    public void filmsOnAServer() throws Exception
    {
        RealLibrary.folders("sftp://shelf:22/films");
        holds("sftp://shelf:22/films");
    }

    /** An .nfo file's episode has no number of its own, and its film may have none either. */
    @Test
    public void titlesThatCameFromNfoFiles() throws Exception
    {
        RealLibrary.folders("/films");
        ShowTags show = new ShowTags();
        show.setTitle("Lantern Bay");
        show.setOnlineId(91_000_001);
        EpisodeTags part = new EpisodeTags();
        part.setTitle("Episode the 1.1");
        part.setShowTitle("Lantern Bay");
        part.setSeason(1);
        part.setEpisode(1);
        part.setShowTags(show);
        RealLibrary.add("/films/Lantern Bay/Season 01/Lantern Bay S01E01.mkv", part);
        MovieTags film = new MovieTags();
        film.setTitle("The Amber Orchard");
        film.setYear(2006);
        RealLibrary.add("/films/The Amber Orchard (2006).mkv", film);
        assertTrue(RealLibrary.number("/films/The Amber Orchard (2006).mkv", "m_online_id") <= 0);
        assertTrue(BackupFolder.selected(prefs).contains(BackupCategory.MATCHES));
        backedUp();
    }

    /** R432: a scan marks what it couldn't find online, a home video say, and that file is backed up like any other. */
    @Test
    public void aFileThatNobodyKnowsOnline() throws Exception
    {
        RealLibrary.folders("/films");
        RealLibrary.add("/films/Birthday party.mp4", null);
        ContentValues notFound = new ContentValues();
        notFound.put(VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID, -2);
        notFound.put(VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE, -1);
        assertEquals(1, app.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, notFound,
                                                        "_data=?", new String[] {"/films/Birthday party.mp4"}));
        backedUp();
        assertFalse("hidden titles as they were before a restore",
                    MediaStateRecovery.capture(app, true, true).getJSONArray("hidden").length() == 0);
    }

    /** One odd title never stands in the way of the rest. */
    @Test
    public void whateverIsInTheLibrary() throws Exception
    {
        RealLibrary.folders("smb://shelf/films");
        for (String path : new String[] {"smb://shelf/films/Holiday.mp4", "smb://shelf/films/A\nB\tC.mkv",
                                         "smb://shelf/films/100% #1 ?.mkv", "content://cloud/document/7",
                                         "/storage/emulated/0/DCIM/clip.mp4", "https://host.example/one.m3u8"})
        {
            RealLibrary.add(path, null);
        }
        ShowTags show = new ShowTags();
        show.setTitle("Lantern Bay");
        EpisodeTags pilot = new EpisodeTags();
        pilot.setTitle("Pilot");
        pilot.setShowTitle("Lantern Bay");
        pilot.setSeason(0);
        pilot.setEpisode(0);
        pilot.setShowTags(show);
        RealLibrary.add("smb://shelf/tv/Lantern Bay/S00E00.mkv", pilot);
        backedUp();
    }

    private void holds(String root) throws Exception
    {
        RealLibrary.film(root + "/The Amber Orchard (2006).mkv", "The Amber Orchard", 41);
        RealLibrary.film(root + "/The Amber Orchard (2006) 4K.mkv", "The Amber Orchard", 41);
        RealLibrary.stopped(root + "/The Amber Orchard (2006).mkv", 120_000, 45_000);
        RealLibrary.episode(root + "/Lantern Bay/Lantern Bay S01E01.mkv", "Lantern Bay", 52, 1, 1);
        RealLibrary.episode(root + "/Lantern Bay/Lantern Bay S01E02.mkv", "Lantern Bay", 52, 1, 2);
        backedUp();
    }

    private void backedUp() throws Exception
    {
        assertFalse("the backup reads this library", LogicalBackupCatalog.capture(app, () -> false).physical.isEmpty());
        File archive = LogicalBackupExporter.preparePrivate(app, BackupFolder.selected(prefs), () -> false);
        VerifiedBackupPublication.prepare(archive, () -> false);
        assertTrue(archive.length() > 0);
    }
}
