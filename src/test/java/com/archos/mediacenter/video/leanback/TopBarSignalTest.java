package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class TopBarSignalTest
{
    @Test
    public void oneThingAtATimeWithTheScanFirst()
    {
        assertEquals(TopBarSignal.State.RING, TopBarSignal.decide(true, 3));
        assertEquals(TopBarSignal.State.RING, TopBarSignal.decide(true, 0));
        assertEquals(TopBarSignal.State.DOT, TopBarSignal.decide(false, 1));
        assertEquals(TopBarSignal.State.NONE, TopBarSignal.decide(false, 0));
    }

    /** R325: while a scan ran, the ring drew sixty times a second behind whatever app was on the screen. */
    @Test
    public void behindAnotherAppTheRingStandsStill()
    {
        TopBarSignal signal = new TopBarSignal(RuntimeEnvironment.getApplication());
        signal.onVisibilityAggregated(true);
        signal.show(TopBarSignal.State.RING);
        assertTrue(signal.turning());
        signal.onVisibilityAggregated(false);
        assertFalse(signal.turning());
        signal.onVisibilityAggregated(true);
        assertTrue("The scan still runs", signal.turning());
        signal.show(TopBarSignal.State.NONE);
        assertFalse(signal.turning());
    }
}
