package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertTrue;

import android.widget.Button;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R70 (owner, 11 Dec): the hero's white edge and inner shade came only when the hero took focus. Before the fix a new
 * card had no foreground until a button inside it was focused; now it has the edge at rest, focused and after focus
 * leaves, and never the focused ring.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R70HeroEdgeAlwaysTest
{
    @Test
    public void theHeroHasItsEdgeAtRestFocusedAndAfter() throws Exception
    {
        CinematicCard card = new CinematicCard(RuntimeEnvironment.getApplication());
        assertTrue("at rest, straight after a change", card.getForeground() instanceof ArtworkEdge);
        Button more = new Button(RuntimeEnvironment.getApplication());
        more.setFocusable(true);
        card.addView(more);
        card.requestChildFocus(more, more);
        assertTrue("More focused", card.getForeground() instanceof ArtworkEdge);
        card.clearChildFocus(more);
        assertTrue("focus gone to the top bar", card.getForeground() instanceof ArtworkEdge);
        card.setBackgroundColor(0xFF2A3A55);
        card.measure(android.view.View.MeasureSpec.makeMeasureSpec(908, android.view.View.MeasureSpec.EXACTLY),
                     android.view.View.MeasureSpec.makeMeasureSpec(410, android.view.View.MeasureSpec.EXACTLY));
        card.layout(0, 0, 908, 410);
        PreviewPagesTest.capture(card, "r70-hero-edge-after-focus");
    }
}
