package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.app.Application;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;

/**
 * P97 again (owner's video IMG_5848, 6 Dec): the pill stayed an empty track between changes. Home redraws the hero on
 * every change, taking the dots view out and putting it back, and taking it out stopped the fill. Fails before (the
 * re-added pill is empty and still); passes after (about half full four seconds into an eight-second interval).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P97PillSurvivesRedrawTest
{
    @Test
    public void afterTwoAutomaticChangesThePillIsHalfFullFourSecondsIn() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout page = new FrameLayout(host);
        host.setContentView(page);
        PreviewFeaturedIndicators dots = new PreviewFeaturedIndicators(host);
        LinearLayout hero = new LinearLayout(host);
        page.addView(hero);
        hero.addView(dots);
        dots.setPosition(8, 0);
        for (int change = 1; change <= 2; change++)
        {
            // The Home clock: an automatic change starts the new pill empty and filling over the interval.
            dots.resetFill();
            dots.fillOver(8_000);
            // Home then redraws the hero: the dots view is taken out and put back, and the pill moves.
            hero.removeAllViews();
            LinearLayout redrawn = new LinearLayout(host);
            page.removeAllViews();
            page.addView(redrawn);
            redrawn.addView(dots);
            hero = redrawn;
            dots.setPosition(8, change);
            ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
            assertEquals("change " + change + ": half full four seconds in", 0.5f, dots.fill(), 0.05f);
            if (change == 2)
            {
                page.measure(View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                             View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));
                page.layout(0, 0, 480, 60);
                PreviewPagesTest.capture(page, "p97-pill-half-after-redraw");
            }
            ShadowSystemClock.advanceBy(Duration.ofMillis(4_000));
        }
        host.finish();
    }
}
