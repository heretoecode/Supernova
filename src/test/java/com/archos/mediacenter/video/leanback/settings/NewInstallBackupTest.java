package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.ComponentName;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowPackageManager;

/** #425 (R496): a new install's own empty backup, and a restart that was offered again after it was taken. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class NewInstallBackupTest
{
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long NOW = 100 * DAY;
    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setup()
    {
        context = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().clear().commit();
    }

    @After
    public void close()
    {
        BackupRows.endForTest(() -> Runtime.getRuntime().exit(0));
    }

    @Test
    public void aNewInstallWaitsADayBeforeItBacksItselfUp()
    {
        assertTrue("there is nothing of anyone's in it yet", AutoBackup.tooNew(prefs, NOW));
        assertTrue("nor an hour later", AutoBackup.tooNew(prefs, NOW + DAY / 24));
        assertTrue(AutoBackup.tooNew(prefs, NOW + DAY - 1));
        assertFalse("a day later it has", AutoBackup.tooNew(prefs, NOW + DAY));
    }

    @Test
    public void oneThatHasMadeOrTriedOneGoesByItsOwnTimes()
    {
        prefs.edit().putLong(AutoBackup.LAST, NOW - 8 * DAY).commit();
        assertFalse(AutoBackup.tooNew(prefs, NOW));
        prefs.edit().clear().putLong(AutoBackup.TRIED, NOW - DAY / 2).commit();
        assertFalse(AutoBackup.tooNew(prefs, NOW));
        assertEquals("no day is counted for it", 0, prefs.getLong(AutoBackup.SINCE, 0));
    }

    @Test
    public void aClockPutRightStartsTheDayAgain()
    {
        assertTrue(AutoBackup.tooNew(prefs, NOW + 400 * DAY));
        assertTrue(AutoBackup.tooNew(prefs, NOW));
        assertFalse(AutoBackup.tooNew(prefs, NOW + DAY));
    }

    @Test
    public void theRestartThatWasTakenIsWrittenDownBeforeTheAppEnds() throws Exception
    {
        ComponentName start = new ComponentName(context, Activity.class);
        ShadowPackageManager packages = Shadows.shadowOf(context.getPackageManager());
        ActivityInfo screen = new ActivityInfo();
        screen.packageName = start.getPackageName();
        screen.name = start.getClassName();
        packages.addOrUpdateActivity(screen);
        IntentFilter launcher = new IntentFilter(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LAUNCHER);
        packages.addIntentFilterForActivity(start, launcher);
        Activity page = Robolectric.buildActivity(Activity.class).setup().get();
        prefs.edit().putLong(BackupFolder.RESTORED_AT, NOW).commit();
        String[] kept = new String[1];
        BackupRows.endForTest(() -> kept[0] = onTheDisk());
        assertTrue("the offer is on the disk", onTheDisk().contains(BackupFolder.RESTORED_AT));

        prefs.edit().remove(BackupFolder.RESTORED_AT).apply();
        BackupRows.restart(page);

        assertFalse("what the next start reads", kept[0].contains(BackupFolder.RESTORED_AT));
    }

    private String onTheDisk()
    {
        File file = new File(context.getDataDir(), "shared_prefs/" + context.getPackageName() + "_preferences.xml");
        try
        {
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        }
        catch (java.io.IOException unreadable)
        {
            throw new AssertionError(unreadable);
        }
    }
}
