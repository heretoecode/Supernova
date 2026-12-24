package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Environment;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;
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
        File archive = LogicalBackupExporter.preparePrivate(app, BackupFolder.selected(prefs), () -> false);
        VerifiedBackupPublication.prepare(archive, () -> false);
        assertTrue(archive.length() > 0);
    }
}
