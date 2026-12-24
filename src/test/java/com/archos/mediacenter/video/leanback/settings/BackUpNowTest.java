package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Environment;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;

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

    private void holds(String root) throws Exception
    {
        RealLibrary.film(root + "/The Amber Orchard (2006).mkv", "The Amber Orchard", 41);
        RealLibrary.film(root + "/The Amber Orchard (2006) 4K.mkv", "The Amber Orchard", 41);
        RealLibrary.stopped(root + "/The Amber Orchard (2006).mkv", 120_000, 45_000);
        RealLibrary.episode(root + "/Lantern Bay/Lantern Bay S01E01.mkv", "Lantern Bay", 52, 1, 1);
        RealLibrary.episode(root + "/Lantern Bay/Lantern Bay S01E02.mkv", "Lantern Bay", 52, 1, 2);
        File archive = LogicalBackupExporter.preparePrivate(app, BackupFolder.selected(prefs), () -> false);
        VerifiedBackupPublication.prepare(archive, () -> false);
        assertTrue(archive.length() > 0);
    }
}
