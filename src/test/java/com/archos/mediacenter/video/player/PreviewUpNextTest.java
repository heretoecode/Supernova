package com.archos.mediacenter.video.player;
import android.app.Activity;
import android.app.Application;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** Checks Up Next protects unseen post-credit material and consumes remote releases without pausing playback. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewUpNextTest {
    @Test
    public void dismissingSkipPillRestoresOriginAndConsumesRelease() {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup();
        PreviewUpNext prompt = new PreviewUpNext(host.get());
        try {
            LinearLayout root = new LinearLayout(host.get());
            root.setOrientation(LinearLayout.VERTICAL);
            TextView origin = new TextView(host.get());
            origin.setFocusableInTouchMode(true);
            root.addView(origin);
            TextView pill = new TextView(host.get());
            pill.setFocusableInTouchMode(true);
            root.addView(pill);
            host.get().setContentView(root);
            ReflectionHelpers.setField(prompt, "skipPill", pill);
            ReflectionHelpers.setField(prompt, "skipOrigin", origin);
            assertTrue(pill.requestFocus());
            // Approved 0.156 Skip button (owner, option B): Up, Back, Left or Right dismiss it; the part plays and
            // focus returns to where it came from. Each press and its release are consumed.
            assertTrue(prompt.handleKey(
                    new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP), () -> {}));
            assertTrue(origin.hasFocus());
            assertNull(pill.getParent());
            assertTrue(prompt.handleKey(
                    new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP), () -> {}));
            assertTrue(origin.hasFocus());
        } finally {
            prompt.stop();
            host.pause().stop().destroy();
        }
    }

    /** #367, F5: at the credits when they are known, else the chosen time before the end. */
    @Test
    public void theCardComesAtTheCreditsOrThatMuchBeforeTheEnd() {
        assertEquals(1_700_000, PreviewUpNext.from(1_700_000, 1_800_000, 30_000));
        assertEquals(1_770_000, PreviewUpNext.from(-1, 1_800_000, 30_000));
        assertEquals(0, PreviewUpNext.from(-1, 20_000, 30_000));
    }

    @Test
    public void theCardSaysHowLongIsLeft() {
        assertEquals("Up Next · in 30 s", UpNextCard.heading(30_000));
        assertEquals("Up Next · in 1 s", UpNextCard.heading(0));
        assertEquals("Up Next · in 3 min", UpNextCard.heading(125_000));
        assertEquals("Up Next", UpNextCard.heading(-1));
    }
}
