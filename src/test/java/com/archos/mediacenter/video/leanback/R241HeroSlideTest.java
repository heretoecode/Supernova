package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * R241 (owner, 18 Dec): the slide asked for 600 ms easing out, but moved in about 170 ms and stopped dead, because
 * the hero bound again mid-slide (its logo arriving) ended it. The rebind now waits for the slide's end.
 */
public class R241HeroSlideTest
{
    private static final int STEP = 1840;

    @Test
    public void theSlideIsStillMovingAt400MsAndSettledAtItsEnd()
    {
        float at400 = 400f / HeroSlide.DURATION_MS;
        int offset = HeroSlide.incoming(at400, STEP, 1);
        assertTrue("still moving at 400 ms (" + offset + " px to go)", offset > 0);
        assertTrue("slowing down: less than a sixth left", offset < STEP / 6);
        assertEquals("settled at its end", 0, HeroSlide.incoming(1f, STEP, 1));
        int last = HeroSlide.incoming(590f / HeroSlide.DURATION_MS, STEP, 1);
        assertTrue("a gentle stop: the last 10 ms move only a few pixels", last <= 3);
    }

    @Test
    public void theSameHeroBoundAgainMidSlideWaitsForItsEnd()
    {
        HeroRebind rebind = new HeroRebind();
        assertTrue("a rebind while sliding waits", rebind.hold(true, false));
        assertTrue("and happens at the slide's end", rebind.release());
        assertFalse("once", rebind.release());
    }

    @Test
    public void aRealChangeOrAStillHeroGoesAheadAtOnce()
    {
        HeroRebind rebind = new HeroRebind();
        assertFalse("a new hero goes ahead", rebind.hold(true, true));
        assertFalse("nothing sliding: bound at once", rebind.hold(false, false));
        assertFalse("nothing waiting", rebind.release());
    }
}
