package com.archos.mediacenter.video.leanback;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * P28 (owner, 27 Nov): the hero change is a 600 ms ease-in-out cross-fade; the old words are gone before the new
 * ones start, so words never overlap; the dot moves at the midpoint; the old picture is fully gone only at the end.
 */
public class P28HeroFadeTest {
    @Test
    public void lastsSixHundredMilliseconds() {
        assertEquals(600, HeroFade.DURATION_MS);
    }

    @Test
    public void wordsNeverOverlap() {
        for (int step = 0; step <= 100; step++) {
            float t = step / 100f;
            boolean oldShowing = HeroFade.oldWords(t) > 0;
            boolean newShowing = HeroFade.newWords(t) > 0f;
            assertFalse("both sets of words at t=" + t, oldShowing && newShowing);
        }
        assertEquals(255, HeroFade.oldWords(0f));
        assertEquals(1f, HeroFade.newWords(1f), 0.001f);
    }

    @Test
    public void oldPictureStaysUntilTheEndOnAnEaseInOutCurve() {
        assertEquals(255, HeroFade.oldPicture(0f));
        assertEquals(0, HeroFade.oldPicture(1f));
        assertTrue("still mostly there early (ease in)", HeroFade.oldPicture(.1f) > 240);
        assertEquals("half way at the midpoint", 128, HeroFade.oldPicture(.5f), 1);
        assertTrue("nearly gone late (ease out)", HeroFade.oldPicture(.9f) < 15);
        assertTrue("still there just before the end", HeroFade.oldPicture(.95f) > 0);
        int previous = 256;
        for (int step = 0; step <= 100; step++) {
            int alpha = HeroFade.oldPicture(step / 100f);
            assertTrue("fades one way", alpha <= previous);
            previous = alpha;
        }
    }

    @Test
    public void dotMovesAtTheMidpoint() {
        assertFalse(HeroFade.dotMoved(.49f));
        assertTrue(HeroFade.dotMoved(.5f));
    }
}
