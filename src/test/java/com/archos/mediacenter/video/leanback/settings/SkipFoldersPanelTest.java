package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.files.ConnectionFormPage;
import com.archos.mediaprovider.video.ScanRules;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Skip folders named (owner, approved 4 Dec; `scanning-rules/tv/02` v2): Add a name, Common Names all unticked to
 * start, Your Names, a tick on each skipped name; capital letters don't matter; the row shows the ticked names.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class SkipFoldersPanelTest
{
    @Test
    public void commonNamesStartUntickedAndYourNamesArriveTicked()
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication());
        prefs.edit().clear().commit();
        List<String> labels = SkipFoldersPanel.labels(prefs);
        assertEquals("Add a name", labels.get(0));
        assertEquals("— Common Names", labels.get(1));
        assertEquals("Sample", labels.get(2));
        assertEquals("Extras", labels.get(9));
        assertFalse("no Your Names heading yet", labels.contains("— Your Names"));
        assertEquals("None", SkipFoldersPanel.summary(prefs));
        SkipFoldersPanel.add(prefs, "Making of");
        SkipFoldersPanel.add(prefs, "sample");
        labels = SkipFoldersPanel.labels(prefs);
        assertTrue(labels.contains("— Your Names"));
        assertEquals("a Common Name is ticked, not added twice", 1, labels.stream()
            .filter(label -> label.equalsIgnoreCase("sample")).count());
        assertEquals("Sample, Making of", SkipFoldersPanel.summary(prefs));
        SkipFoldersPanel.toggle(prefs, "SAMPLE");
        assertEquals("Making of", SkipFoldersPanel.summary(prefs));
        assertTrue(ScanRules.skippedNames(prefs).contains("making of"));
    }

    @Test
    public void connectionLookForVideosNamesWhatSettingsSays()
    {
        assertEquals("As in Settings · every 6 hours", ConnectionFormPage.lookForLabel(0, "6"));
        assertEquals("As in Settings · daily", ConnectionFormPage.lookForLabel(0, "24"));
        assertEquals("As in Settings · only when you ask", ConnectionFormPage.lookForLabel(0, "0"));
        assertEquals("Every 12 hours", ConnectionFormPage.lookForLabel(2, "6"));
        assertEquals(4, ConnectionFormPage.lookForIndex("0"));
        assertEquals(0, ConnectionFormPage.lookForIndex("anything else"));
    }
}
