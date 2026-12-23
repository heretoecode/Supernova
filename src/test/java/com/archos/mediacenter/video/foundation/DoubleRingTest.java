package com.archos.mediacenter.video.foundation;

import android.app.Application;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks the double-ring animation's rotation timing and cancellation of scheduling. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class DoubleRingTest {
    @Test
    public void constantOppositeVelocityAndSeamlessLoop() {
        assertEquals(90f, DoubleRingMotion.outer(800) - DoubleRingMotion.outer(0), .001f);
        assertEquals(-90f, DoubleRingMotion.inner(800) - DoubleRingMotion.inner(0), .001f);
        assertEquals(DoubleRingMotion.outer(0), DoubleRingMotion.outer(3200), .001f);
        assertEquals(DoubleRingMotion.inner(0), DoubleRingMotion.inner(3200), .001f);
        assertEquals(DoubleRingMotion.outer(800) - DoubleRingMotion.outer(400),
            DoubleRingMotion.outer(1200) - DoubleRingMotion.outer(800), .001f);
    }
    @Test
    public void hidingAndRemovingCallbackStopsScheduling() {
        DoubleRingDrawable ring = new DoubleRingDrawable();
        final int[] scheduled = {0}, cancelled = {0};
        ring.setCallback(new Drawable.Callback() {
            @Override
            public void invalidateDrawable(Drawable d) {
            }
            @Override
            public void scheduleDrawable(Drawable d, Runnable r, long when) {
                scheduled[0]++;
            }
            @Override
            public void unscheduleDrawable(Drawable d, Runnable r) {
                cancelled[0]++;
            }
        });
        ring.start();
        assertTrue(ring.isRunning());
        assertEquals(1, scheduled[0]);
        ring.setVisible(false, false);
        assertFalse(ring.isRunning());
        assertTrue(cancelled[0] > 0);
        ring.run();
        assertEquals(1, scheduled[0]);
        ring.start();
        assertFalse(ring.isRunning());
        ring.setVisible(true, false);
        assertTrue(ring.isRunning());
        ring.setCallback(null);
        ring.run();
        assertFalse(ring.isRunning());
        ring.stop();
        ring.setVisible(false, false);
        ring.setVisible(true, false);
        assertFalse("Stopped stays stopped", ring.isRunning());
    }

    /** R325: "Finding your videos" and Trakt's code had a ring that never turned. */
    @Test
    public void aRingStartedBeforeItsPageIsOnTheScreenTurnsOnceItIs() {
        DoubleRingDrawable ring = new DoubleRingDrawable();
        ImageView picture = new ImageView(RuntimeEnvironment.getApplication());
        picture.setImageDrawable(ring);
        ring.start();
        assertFalse("Not on the screen yet", ring.isRunning());
        // What Android tells a view as its page comes on the screen, goes behind another app and comes back.
        picture.onVisibilityAggregated(true);
        assertTrue("Turning", ring.isRunning());
        picture.onVisibilityAggregated(false);
        assertFalse("Behind another app", ring.isRunning());
        picture.onVisibilityAggregated(true);
        assertTrue("And back", ring.isRunning());
    }
    @Test
    public void smallRingsGetThickerStrokesSoBothStayClear() {
        assertEquals(6f, DoubleRingDrawable.stroke(6f, 100f), .001f);
        assertEquals(6f * .28f * DoubleRingDrawable.SMALL_STROKE_FACTOR, DoubleRingDrawable.stroke(6f, 28f), .001f);
        assertTrue(DoubleRingDrawable.stroke(5f, 28f) > 5f * .28f);
    }
    @Test
    public void bothRingsAreOpenArcsOfTheApprovedLength() {
        assertEquals(280f, DoubleRingDrawable.ARC_DEGREES, .001f);
        assertEquals(180f, DoubleRingDrawable.INNER_HEAD - DoubleRingDrawable.OUTER_HEAD, .001f);
    }
}
