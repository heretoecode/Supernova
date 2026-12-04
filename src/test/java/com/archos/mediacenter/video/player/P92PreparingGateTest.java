package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P92 (REVIEW_0158_18; BRIEF_0158_E §3). A key pressed while Preparing playback showed brought up the controls over
 * it (00:00:00, a second title block). While it shows, the controls never appear and only Back and volume act.
 * Fails before (no gate: every key reached the controls); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class P92PreparingGateTest
{
    @After
    public void tearDown()
    {
        PreparingGate.watch(null);
    }

    @Test
    public void whilePreparingOnlyBackAndVolumeAct()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FrameLayout root = new FrameLayout(activity);
        View preparing = new View(activity);
        root.addView(preparing);
        activity.setContentView(root);
        PreparingGate.watch(preparing);
        assertTrue("Preparing playback is showing", PreparingGate.holds());
        assertTrue(PreparingGate.holdsKey(KeyEvent.KEYCODE_DPAD_CENTER));
        assertTrue(PreparingGate.holdsKey(KeyEvent.KEYCODE_DPAD_DOWN));
        assertTrue(PreparingGate.holdsKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        assertFalse("Back cancels", PreparingGate.holdsKey(KeyEvent.KEYCODE_BACK));
        assertFalse(PreparingGate.holdsKey(KeyEvent.KEYCODE_VOLUME_UP));
        // The first picture: Preparing playback goes, the controls may show again.
        preparing.setVisibility(View.GONE);
        assertFalse(PreparingGate.holds());
    }
}
