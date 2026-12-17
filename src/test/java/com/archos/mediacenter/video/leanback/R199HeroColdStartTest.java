package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * R199 (owner, 17 Dec; Hold-Home screenshot of a cold start): Home's hero sat at 8 px, not 112, until it was rebuilt.
 * The old lift was added to the last one, so a measurement taken while the window settled stuck. The place is now
 * worked out afresh from where the card would sit with no padding and no margin, and comes back down.
 */
public class R199HeroColdStartTest
{
    private static final int HERO_TOP = 112;
    /** Where the list starts on the screen once the window has settled (below the top bar). */
    private static final int LIST_TOP = 124;

    /** Lays the card out with the given padding and margin, the window shifted by {@code shift}; returns its top. */
    private static int cardTop(int shift, int padding, int margin)
    {
        return shift + LIST_TOP + padding + margin;
    }

    @Test
    public void aWrongFirstMeasurementIsUndoneOnceTheWindowSettles()
    {
        int padding = 0;
        int margin = 0;
        // First layouts of a cold start: the window still 104 px lower than it will be.
        for (int i = 0; i < 3; i++)
        {
            int[] place = PreviewPages.heroPlace(cardTop(104, padding, margin), padding, margin, HERO_TOP);
            padding = place[0];
            margin = place[1];
        }
        // Settled: the same card measured again.
        int[] place = PreviewPages.heroPlace(cardTop(0, padding, margin), padding, margin, HERO_TOP);
        padding = place[0];
        margin = place[1];
        assertEquals("the hero's top at 112 px once settled", HERO_TOP, cardTop(0, padding, margin));
        place = PreviewPages.heroPlace(cardTop(0, padding, margin), padding, margin, HERO_TOP);
        assertEquals("a further measurement changes nothing", padding, place[0]);
        assertEquals("a further measurement changes nothing", margin, place[1]);
    }

    @Test
    public void theHeroComesBackDownAfterBeingLiftedTooFar()
    {
        // The state the Shield showed: lifted to 8 px (margin 116 too far up).
        int padding = 0;
        int margin = 8 - LIST_TOP;
        int[] place = PreviewPages.heroPlace(cardTop(0, padding, margin), padding, margin, HERO_TOP);
        assertEquals(HERO_TOP, cardTop(0, place[0], place[1]));
        assertEquals("lifted only by the 12 px the list starts too low", -12, place[1]);
    }

    @Test
    public void aListStartingAboveTheHeroGetsPaddingNotAMargin()
    {
        int[] place = PreviewPages.heroPlace(40, 0, 0, HERO_TOP);
        assertEquals(72, place[0]);
        assertEquals(0, place[1]);
    }
}
