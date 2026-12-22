package com.archos.mediacenter.video.leanback.scrapping;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.os.Looper;
import com.archos.mediascraper.ShowTags;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * 0.160.1 audit, area 5: Home, or the screen going to sleep, while a whole show's match is saving. The save used to be
 * dropped, and coming back showed a progress panel that never closed and could not be cancelled.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 34, qualifiers = "w960dp-h540dp-xhdpi")
public class A5FixMatchShowTest
{
    @Test(timeout = 60000)
    public void leavingWhileAShowSavesDoesNotTrapThePage() throws Exception
    {
        Intent intent = new Intent().putExtra(FixMatchActivity.EXTRA_TVSHOW_ID, 7L)
                            .putExtra(FixMatchActivity.EXTRA_TVSHOW_NAME, "Harbour Wives");
        ActivityController<FixMatchActivity> page = Robolectric.buildActivity(FixMatchActivity.class, intent).setup();
        FixMatchShowFragment fragment =
            (FixMatchShowFragment)page.get().getSupportFragmentManager().findFragmentById(android.R.id.content);
        ShowTags chosen = new ShowTags();
        chosen.setTitle("Harbour Lights");
        fragment.saveTagsAndFinish(chosen);
        Dialog panel = ShadowDialog.getLatestDialog();
        assertTrue(panel.isShowing());
        page.pause().stop();
        settle(3000);
        assertFalse("nothing opens over another app", page.get().isFinishing());
        page.start().resume();
        settle(500);
        assertFalse("the panel has closed", panel.isShowing());
        assertTrue("the page is done", page.get().isFinishing());
    }

    private static void settle(long forMs) throws InterruptedException
    {
        long end = System.currentTimeMillis() + forMs;
        while (System.currentTimeMillis() < end)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(20);
        }
    }
}
