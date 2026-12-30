package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.view.View;
import android.widget.FrameLayout;

import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.PreviewMenuPlacement;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R73 (owner, 11 Dec): a long-press menu sat flush against the focused card's ring, because it was placed 8 dp from
 * the card at rest while the focused artwork grows 8% with a 4 px ring outside it. Now the gap, 24 px at 1080p, is
 * measured from the ring, on both sides. R113 (owner, 12 Dec): Details' cards lost their ring while their menu was
 * open; they keep it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R73R113MenuBesideCardTest
{
    @Test
    public void theMenuSits24PxFromTheGrownCardsRingOnEitherSide() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            FrameLayout page = new FrameLayout(host.get());
            PreviewLandscapeCard card = new PreviewLandscapeCard(host.get());
            FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(400, 225);
            at.leftMargin = 760;
            at.topMargin = 400;
            page.addView(card, at);
            host.get().setContentView(page);
            layout(page);
            View grown = ((FrameLayout) card.getChildAt(0)).getChildAt(0);
            grown.setScaleX(1.1f);
            grown.setScaleY(1.1f);
            int[] seen = PreviewMenuPlacement.visibleFrame(card);
            int[] cardAt = new int[2];
            card.getLocationOnScreen(cardAt);
            assertTrue("the ring reaches past the card at rest", seen[2] > cardAt[0] + card.getWidth());
            int gap = Math.round(PreviewMenuPlacement.GAP_DP * 2);
            assertEquals("24 px at 1080p", 24, gap);
            int[] right = PreviewMenuPlacement.place(500, 300, seen[0], seen[1], seen[2], seen[3], 1920, 1080, 28,
                                                     gap);
            assertEquals("24 px to the right of the ring", seen[2] + 24, right[0]);
            // A card at the screen's right edge: the menu goes to its other side, the same 24 px from the ring.
            int shift = 1880 - seen[2];
            int[] left = PreviewMenuPlacement.place(500, 1000, seen[0] + shift, seen[1], seen[2] + shift, seen[3],
                                                    1920, 1080, 28, gap);
            assertEquals("24 px to the left of the ring", seen[0] + shift - 24, left[0] + left[2]);
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void aDetailsCardKeepsItsRingWhileItsMenuIsOpen() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            FrameLayout page = new FrameLayout(host.get());
            PreviewLandscapeCard card = new PreviewLandscapeCard(host.get());
            page.addView(card, new FrameLayout.LayoutParams(400, 225));
            host.get().setContentView(page);
            layout(page);
            card.requestFocus();
            assertTrue(card.isFocused());
            PreviewCardPresenter.Card visual = (PreviewCardPresenter.Card) card.getChildAt(0);
            // A menu opening: the page's window loses focus and every view redraws its state.
            visual.refreshDrawableState();
            View unit = visual.getChildAt(0);
            assertTrue("still the focused ring", unit.getForeground() instanceof ArtworkEdge
                && ((ArtworkEdge) unit.getForeground()).focused());
            PreviewPagesTest.capture(page, "r113-details-card-keeps-ring");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static void layout(View page)
    {
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 1080);
    }

    /** #331: under a row as wide as the screen the menu was cut and scrolled; it moves up and shows whole. */
    @Test
    public void aMenuFromAWideRowShowsWhole()
    {
        int[] at = PreviewMenuPlacement.place(500, 600, 52, 520, 1868, 616, 1920, 1080, 28, 24);
        assertEquals(500, at[2]);
        assertEquals("whole", 600, at[3]);
        assertTrue("on the screen", at[1] >= 28 && at[1] + at[3] <= 1080 - 28);
        int[] tall = PreviewMenuPlacement.place(500, 2000, 52, 520, 1868, 616, 1920, 1080, 28, 24);
        assertEquals("only one taller than the screen scrolls", 1080 - 56, tall[3]);
    }
}
