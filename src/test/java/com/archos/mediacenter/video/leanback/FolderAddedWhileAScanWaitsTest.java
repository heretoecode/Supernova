package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.ScanRest;
import java.io.File;
import java.time.Duration;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** R412: a folder added while a scan was asked for but had not begun was not looked in until the next scan. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class FolderAddedWhileAScanWaitsTest
{
    private final Application app = RuntimeEnvironment.getApplication();

    @Before
    public void aLibraryOnAServer()
    {
        ArchosUtils.setGlobalContext(app);
        ReflectionHelpers.setStaticField(PreviewLibraryScan.class, "installed", false);
        PreferenceManager.getDefaultSharedPreferences(app)
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .putStringSet("supernova_library_roots", Set.of("smb://lantern/films/"))
            .commit();
        pass(20);
    }

    @After
    public void nothingWaits()
    {
        PreviewLibraryScan.cancelPendingSelectionScan();
        pass(20);
    }

    /** Two folders added one after the other: the second is looked in as well. */
    @Test
    public void theSecondFolderIsLookedInToo()
    {
        PreviewLibraryScan.requestAfterChanges(app);
        assertEquals(1, asked());
        PreviewLibraryScan.requestAfterChanges(app);
        pass(20);
        assertEquals(2, asked());
    }

    /** The scan the app asks for as it opens rests after a recent one, and is then in nobody's way. */
    @Test
    public void aRestingScanKeepsNobodyWaiting()
    {
        ScanRest.started(app);
        PreviewLibraryScan.requestNetwork(app, "startup");
        assertFalse(PreviewLibraryScan.active());
        assertEquals(0, asked());
        PreviewLibraryScan.requestNetwork(app);
        assertTrue(PreviewLibraryScan.active());
        assertEquals(1, asked());
    }

    /** With nothing scanned for a while the app's own scan is asked for as before. */
    @Test
    public void aRestedScanIsAskedFor()
    {
        new File(app.getFilesDir(), "supernova-scan-started").delete();
        PreviewLibraryScan.requestNetwork(app, "startup");
        assertEquals(1, asked());
    }

    private int asked()
    {
        int times = 0;
        for (Intent sent : Shadows.shadowOf(app).getBroadcastIntents())
        {
            if (NetworkAutoRefresh.ACTION_FORCE_RESCAN_INDEXED_FOLDERS.equals(sent.getAction()))
            {
                times++;
            }
        }
        return times;
    }

    private static void pass(int seconds)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds));
    }
}
