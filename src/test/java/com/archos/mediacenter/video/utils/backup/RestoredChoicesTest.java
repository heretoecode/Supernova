package com.archos.mediacenter.video.utils.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PortablePreferredVersions;
import com.archos.mediacenter.video.leanback.PreviewVariants;
import com.archos.mediacenter.video.leanback.RealLibrary;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.util.List;

/** A backup restored into an empty Supernova: its files are found by a later scan (found with R386's old backup). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public final class RestoredChoicesTest
{
    private static final String HIDDEN = "smb://nas/films/Paper Boats (2001).mkv";
    private static final String SMALL = "smb://nas/films/Harbour Lights (2001).mkv";
    private static final String LARGE = "smb://nas/films/Harbour Lights (2001) 2160p.mkv";
    private Application app;
    private SharedPreferences prefs;

    @Before
    public void restoredWithNothingInTheLibrary() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        RealLibrary.empty();
        JSONObject hidden = new JSONObject()
            .put("schema", 2).put("rows", new JSONArray().put(file(HIDDEN))).put("personal", new JSONArray());
        JSONObject versions = new JSONObject()
            .put("schema", 1).put("rows", new JSONArray().put(file(SMALL).put("expected", "tmdb:movie:501")));
        prefs.edit().clear().putString(PortableHiddenItems.PENDING, hidden.toString())
            .putString(PortablePreferredVersions.PENDING, versions.toString()).commit();
    }

    private static JSONObject file(String path) throws Exception
    {
        return new JSONObject().put("physical", PortablePhysicalReferences.fingerprint(path));
    }

    private static long hidden()
    {
        return RealLibrary.number(HIDDEN, "Archos_hiddenByUser");
    }

    /** One test for both: the provider's library belongs to the first test of a class. */
    @Test
    public void whatWasRestoredIsDoneAsItsFileTurnsUpAndOnce() throws Exception
    {
        aTitleHiddenBeforeIsHiddenAsItsFileTurnsUpAndCanBeBroughtBack();
        theCopyPickedByHandIsPickedAsItsFileTurnsUp();
    }

    private void aTitleHiddenBeforeIsHiddenAsItsFileTurnsUpAndCanBeBroughtBack() throws Exception
    {
        RestoredChoices.apply(app);
        RealLibrary.film(HIDDEN, "Paper Boats", 503);
        assertEquals("a scan alone doesn't hide it", 0, hidden());
        RestoredChoices.apply(app);
        assertEquals(1, hidden());

        android.content.ContentValues shown = new android.content.ContentValues();
        shown.put("Archos_hiddenByUser", 0);
        app.getContentResolver().update(com.archos.mediaprovider.video.VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                                        shown, "_data=?", new String[] {HIDDEN});
        RestoredChoices.apply(app);
        assertEquals("brought back by hand: it stays", 0, hidden());
    }

    private void theCopyPickedByHandIsPickedAsItsFileTurnsUp() throws Exception
    {
        Video large = RealLibrary.film(LARGE, "Harbour Lights", 501);
        RestoredChoices.apply(app);
        assertFalse(prefs.contains("preview_version_choice:movie:501"));
        Video small = RealLibrary.film(SMALL, "Harbour Lights", 501);
        RestoredChoices.apply(app);
        assertEquals(small.getId(), PreviewVariants.pickedByHand(app, List.of(large, small)).getId());

        PreviewVariants.remember(app, large);
        RestoredChoices.apply(app);
        assertEquals("another picked since: it stays", large.getId(),
                     PreviewVariants.pickedByHand(app, List.of(large, small)).getId());
    }
}
