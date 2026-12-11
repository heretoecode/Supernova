package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.view.Gravity;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.files.FilesPage;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R33 (owner, 10 Dec 2026; FILES.md): the scan button's ⟳ sits at the right margin with the words growing leftwards,
 * and each step names the source, then the folder, with a percentage ("Looking in Seedbox › TV · 42%"), never the
 * folder alone ("Looking in media").
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R33ScanButtonTest
{
    @Test
    public void stepsNameTheSourceThenTheFolder()
    {
        Uri tv = Uri.parse("sftp://seedbox.example.net:22/home/user/TV/");
        assertEquals("Seedbox › TV", ScanSourceLabels.networkLabel("Seedbox", tv, "TV"));
        Uri media = Uri.parse("smb://192.168.1.20/media");
        assertEquals("Not the folder alone", "192.168.1.20 › media",
                     ScanSourceLabels.networkLabel(null, media, "media"));
        assertEquals("Put.io › Films",
                     ScanSourceLabels.networkLabel(null, Uri.parse("webdavs://webdav.put.io/Films"), "Films"));
        assertEquals("A whole server is just its name", "Living-room NAS",
                     ScanSourceLabels.networkLabel("Living-room NAS", Uri.parse("smb://nas/"), ""));
        ScanProgress looking = new ScanProgress("b", "s", "Seedbox › TV", 42, 100, 0, 0, 0, 1L, 0L, true, false,
                                                ScanProgress.Failure.NONE);
        assertEquals("Looking in Seedbox › TV · 42%", FilesPage.narrate(looking));
    }

    @Test
    public void theIconIsPinnedAtTheRightAndTheWordsGrowLeftwards()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        TextView control = page.findViewWithTag("files.scan.control");
        assertNotNull(control);
        assertNull("No icon left of the words", control.getCompoundDrawables()[0]);
        assertNotNull("The ⟳ right of the words", control.getCompoundDrawables()[2]);
        assertTrue("Words end at the icon", (control.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.END
                                            || (control.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK)
                                                   == Gravity.RIGHT);
    }
}
