package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.app.Application;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;

import java.time.Duration;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;

/**
 * P97 (owner's video, 4 Dec 2026; BRIEF_0158_E §1.6): the hero changed by itself but the pill stayed sixth of eight
 * and solid white. With more than eight heroes the pill's place was scaled onto eight dots, so heroes in a row shared
 * a dot; and the move at the cross-fade's midpoint stopped the fill. Fails before (the pill stays on its dot; empty
 * after the move); passes after (it moves every change and fills again at once).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P97HeroPillTest
{
    @Test
    public void anAutomaticChangeMovesThePill()
    {
        PreviewFeaturedIndicators dots = new PreviewFeaturedIndicators(RuntimeEnvironment.getApplication());
        // Twenty heroes, as on the owner's Home: heroes 11 and 12 used to share the sixth dot.
        dots.setPosition(20, 11);
        int before = dots.currentDot();
        dots.setPosition(20, 12);
        assertNotEquals("the pill moves to the new hero", before, dots.currentDot());
        for (int hero = 13; hero < 40; hero++)
        {
            int was = dots.currentDot();
            dots.setPosition(20, hero);
            assertNotEquals("every change moves it", was, dots.currentDot());
        }
    }

    @Test
    public void thePillIsEmptyHalfAndFullOverTheInterval() throws Exception
    {
        PreviewFeaturedIndicators dots = new PreviewFeaturedIndicators(RuntimeEnvironment.getApplication());
        dots.setPosition(8, 5);
        dots.fillOver(8_000);
        assertEquals("empty at the start", 0f, dots.fill(), 0.02f);
        capture(dots, "p97-pill-empty");
        ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
        assertEquals("half-filled half-way", 0.5f, dots.fill(), 0.02f);
        capture(dots, "p97-pill-half");
        ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
        assertEquals("full at the change", 1f, dots.fill(), 0.001f);
        capture(dots, "p97-pill-full");
        // The automatic change, as Home makes it: the next interval starts, then the pill moves at the cross-fade's
        // midpoint, and it keeps filling from empty.
        dots.resetFill();
        dots.fillOver(8_000);
        ShadowSystemClock.advanceBy(Duration.ofMillis(300));
        dots.setPosition(8, 6);
        assertEquals(6, dots.currentDot());
        assertEquals(0f, dots.fill(), 0.02f);
        ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
        assertEquals("filling again over the same interval", 0.5f, dots.fill(), 0.02f);
    }

    @Test
    public void afterAPressThePillWaitsEmpty()
    {
        PreviewFeaturedIndicators dots = new PreviewFeaturedIndicators(RuntimeEnvironment.getApplication());
        dots.setPosition(8, 2);
        dots.fillOver(8_000);
        dots.resetFill();
        dots.setPosition(8, 3);
        ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
        assertEquals("a press empties the pill (Home then fills it over the interval, R40)", 0f, dots.fill(), 0.001f);
    }

    @Test
    public void theEmptyPillIsADimTrack()
    {
        assertEquals(0x59, Color.alpha(PreviewFeaturedIndicators.TRACK));
    }

    private static void capture(PreviewFeaturedIndicators dots, String name) throws Exception
    {
        FrameLayout stage = new FrameLayout(RuntimeEnvironment.getApplication());
        stage.setBackgroundColor(0xFF16181C);
        if (dots.getParent() != null)
            ((FrameLayout) dots.getParent()).removeView(dots);
        stage.addView(dots, new FrameLayout.LayoutParams(-1, -1));
        stage.measure(View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));
        stage.layout(0, 0, 480, 60);
        PreviewPagesTest.capture(stage, name);
        stage.removeView(dots);
    }
}
