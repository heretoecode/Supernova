package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * R293: on a fresh install nothing is looked in until the library is set up. Only the old browser's Save & Finish said
 * it was, so a folder added in Files, or put back by a restore, was kept but never scanned. Made-up server.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R293FreshInstallTest
{
    private static final String FOLDER = "smb://home-server/films";
    private Context context;
    private SharedPreferences preferences;

    @Before
    public void aFreshInstall()
    {
        ShortcutDbAdapter.VIDEO.close();
        ReflectionHelpers.setField(ShortcutDbAdapter.VIDEO, "mDbHelper", null);
        context = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(context); // as the app does when it starts
        context.deleteDatabase("shortcuts_db");
        preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preferences.edit()
            .clear()
            .putBoolean("supernova_library_policy_initialized", true)
            .putBoolean("supernova_onboarding_complete", false)
            .commit();
        assertFalse(SupernovaLibraryPolicy.configured(context));
    }

    @Test
    public void theFirstFolderAddedInFilesStartsTheScanning()
    {
        assertTrue(LibraryChanges.apply(context, selection -> selection.include(Uri.parse(FOLDER))));
        assertEquals(Set.of(FOLDER), preferences.getStringSet(BrowserSelection.ROOTS, null));
        assertTrue("scanning may start", SupernovaLibraryPolicy.configured(context));
        assertTrue("and goes on by itself", preferences.getInt(NetworkAutoRefresh.AUTO_RESCAN_PERIOD, 0) > 0);
    }

    @Test
    public void foldersPutBackByARestoreAreScannedFromTheNextStart()
    {
        preferences.edit().putStringSet(BrowserSelection.ROOTS, Set.of(FOLDER)).commit();
        assertTrue(LibraryChanges.finishSetUp(context));
        assertTrue(SupernovaLibraryPolicy.configured(context));
        assertFalse("once", LibraryChanges.finishSetUp(context));
    }

    @Test
    public void aRestoredConnectionSignedInAgainIsScannedStraightAway()
    {
        preferences.edit().putStringSet(BrowserSelection.ROOTS, Set.of(FOLDER)).commit();
        assertTrue(LibraryChanges.apply(context, selection -> selection.include(Uri.parse(FOLDER))));
        assertTrue(SupernovaLibraryPolicy.configured(context));
    }

    @Test
    public void nothingAddedMeansNothingIsScanned()
    {
        assertFalse(LibraryChanges.finishSetUp(context));
        assertTrue(LibraryChanges.apply(context, selection -> selection.exclude(Uri.parse(FOLDER))));
        assertFalse(SupernovaLibraryPolicy.configured(context));
    }
}
