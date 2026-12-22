package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.app.Activity;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.NetworkOptionsPanel;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowDialog;

/** R294: a connection made with the newer SMB or SFTP method is still SMB or SFTP wherever it is named. */
@RunWith(RobolectricTestRunner.class)
public class R294NewerMethodsTest
{
    @Test
    public void theNewerMethodsKeepTheirPlainNames()
    {
        assertEquals("SMB", ConnectionLine.kind("smbj"));
        assertEquals("SFTP", ConnectionLine.kind("sshj"));
    }

    @Test
    public void theirVideosAreNotCountedAsOnThisDevice()
    {
        assertEquals("SMB", FilesPage.sourceKind(Uri.parse("smbj://nas/films/one.mkv")));
        assertEquals("SFTP", FilesPage.sourceKind(Uri.parse("sshj://seedbox:22/films/one.mkv")));
        assertEquals("This device", FilesPage.sourceKind(Uri.parse("file:///storage/emulated/0/Movies/one.mkv")));
    }

    /** The form uses both methods until they are switched off, so the first press on either switch turns it off. */
    @Test
    public void networkOptionsShowsTheMethodsInUse()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
        preferences.edit().remove("pref_smbj").remove("pref_sshj").commit();
        NetworkOptionsPanel.show(activity, () -> {
        });
        for (String[] method : new String[][] {{"network.smbj", "pref_smbj"}, {"network.sshj", "pref_sshj"}})
        {
            ShadowDialog.getLatestDialog().getWindow().getDecorView().findViewWithTag(method[0]).performClick();
            assertFalse(method[1], preferences.getBoolean(method[1], true));
        }
    }
}
