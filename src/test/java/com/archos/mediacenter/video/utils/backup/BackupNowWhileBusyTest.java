package com.archos.mediacenter.video.utils.backup;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * P62/R3 (owner, 4 Dec 2026): Back up now said "Configuration changed during backup" every time, because the
 * streaming sweep wrote its answers into settings while the backup ran. These start from that state: the sweep, a
 * scan and diagnostics write all through the backup, and the backup still finishes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class BackupNowWhileBusyTest
{
    private Context app;
    private SharedPreferences prefs;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().putBoolean("sort_ignore_articles", true).commit();
    }

    @Test
    public void aBackupWithTheStreamingSweepWritingAlongsideItFinishes() throws Exception
    {
        AtomicInteger writes = new AtomicInteger();
        File archive = LogicalBackupExporter.preparePrivate(app, LogicalBackupArchive.registered(), () -> {
            int n = writes.incrementAndGet();
            prefs.edit()
                .putString("streaming_known:tmdb:tv:" + n, "netflix")
                .putLong("streaming_known_at:tmdb:tv:" + n, n)
                .putString("streaming_snapshot:tmdb:tv:" + n, "{}")
                .putLong("preview_last_scan_finished", n)
                .apply();
            return false;
        });
        assertTrue(writes.get() > 3);
        assertTrue(archive.isFile());
        String names = LogicalBackupArchive.readCategories(archive, () -> false).toString();
        assertFalse("Caches never go in a backup", names.contains("streaming_known"));
    }

    @Test
    public void aRealSettingChangedOnceIsCaughtAndTheBackupTriesAgainByItself() throws Exception
    {
        AtomicInteger calls = new AtomicInteger();
        File archive = LogicalBackupExporter.preparePrivate(app, LogicalBackupArchive.registered(), () -> {
            if (calls.incrementAndGet() == 2)
                prefs.edit().putBoolean("sort_ignore_articles", false).commit();
            return false;
        });
        assertTrue(archive.isFile());
    }

    @Test
    public void aSettingThatKeepsChangingFailsAfterThreeTries()
    {
        AtomicInteger calls = new AtomicInteger();
        try
        {
            LogicalBackupExporter.preparePrivate(app, LogicalBackupArchive.registered(), () -> {
                prefs.edit().putString("supernova_fixture_setting", "value-" + calls.incrementAndGet()).commit();
                return false;
            });
            fail("A setting changing all the time can't be backed up consistently");
        }
        catch (IOException changed)
        {
            assertTrue(changed.getMessage(), LogicalBackupExporter.retryable(changed));
        }
    }

    @Test
    public void cachesAndStatusValuesAreNotSettingsButRealSettingsAre()
    {
        assertTrue(LogicalBackupExporter.volatileKey("streaming_known:tmdb:tv:1"));
        assertTrue(LogicalBackupExporter.volatileKey("streaming_snapshot:x"));
        assertTrue(LogicalBackupExporter.volatileKey("preview_local_scan_result"));
        assertFalse(LogicalBackupExporter.volatileKey("sort_ignore_articles"));
        assertFalse("A streaming setting the owner chose stays", LogicalBackupExporter.volatileKey(
            "streaming_providers_GB"));
        assertEquals(3, LogicalBackupExporter.TRIES);
    }
}
