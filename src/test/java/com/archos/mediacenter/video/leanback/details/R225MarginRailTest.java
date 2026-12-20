package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Rect;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R225 (owner, 18 Dec): More Like This' last card ran off the right edge when focused. The row now scrolls a card to
 * inside its padding (the 52 px margin and room for the grown card's ring) and stops with the last card inside it.
 * Numbers at 1080p: a 1920 px row, 72 px padding a side (52 + 20), cards 400 px wide and 40 px apart.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class R225MarginRailTest
{
    private static final int WIDTH = 1920;
    private static final int PAD = 72;

    @Test
    public void theLastCardStopsInsideTheRightMargin()
    {
        int cards = 8;
        int content = cards * 440;
        Rect last = new Rect(PAD + 7 * 440, 0, PAD + 7 * 440 + 400, 225);
        int delta = PreviewMoviePage.MarginRail.delta(last, 0, WIDTH, PAD, PAD, content);
        int right = last.right - delta;
        assertTrue("the last card's right edge " + right + " is inside the margin", right <= WIDTH - PAD);
        int grown = right + 20 + 4;
        assertEquals("the same room on the right as the first card has on the left", PAD - 24, WIDTH - grown);
    }

    @Test
    public void aCardAlreadyInsideDoesNotMoveTheRow()
    {
        Rect first = new Rect(PAD, 0, PAD + 400, 225);
        assertEquals(0, PreviewMoviePage.MarginRail.delta(first, 0, WIDTH, PAD, PAD, 8 * 440));
    }

    @Test
    public void goingBackLeftBringsACardInsideTheLeftMargin()
    {
        Rect second = new Rect(PAD + 440, 0, PAD + 840, 225);
        int delta = PreviewMoviePage.MarginRail.delta(second, 1000, WIDTH, PAD, PAD, 8 * 440);
        assertEquals("the card's left edge on the padding", PAD, second.left - (1000 + delta));
    }
}
