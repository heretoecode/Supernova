package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import org.robolectric.Shadows;
import java.time.Duration;
import android.os.Looper;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.ScrollView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * P113 (owner, 6 Dec 21:24): on Movies, posters under the top bar stayed sharp and bright; the words sat straight on
 * them. Live blur needs Android 12, which the Shield doesn't have, so on Android 11 the fade is deeper.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P113TopBarFadeTest
{
    @Test
    public void onAndroidElevenABrightPosterBehindTheTabsIsDimmedToAFifth() throws Exception
    {
        assertFalse(TopNavigation.liveBlur(30));
        assertTrue(TopNavigation.liveBlur(31));
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        ScrollView scroll = new ScrollView(host);
        View white = new View(host);
        white.setBackgroundColor(Color.WHITE);
        // A ScrollView measures its child unbounded, so the height comes from the minimum, not the layout params.
        white.setMinimumHeight(1200);
        scroll.addView(white, new ScrollView.LayoutParams(-1, 1200));
        TopNavigation nav = new TopNavigation(host, scroll, index -> {
        }, () -> false);
        host.setContentView(nav);
        nav.selectTab(1);
        nav.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        nav.layout(0, 0, 960, 540);
        // Finish the Activity's posted first layout before scrolling the fixture (as PreviewNavigationShadeTest).
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(220));
        nav.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        nav.layout(0, 0, 960, 540);
        scroll.scrollTo(0, 400);
        nav.setScrollOffset(10_000);
        Bitmap image = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
        nav.draw(new Canvas(image));
        int tabsLine = Math.round(TopNavigation.FADE_HEIGHT_DP * .49f);
        int behindTabs = image.getPixel(4, tabsLine);
        assertTrue("behind the tabs a white poster is at most a fifth as bright: "
                   + Integer.toHexString(behindTabs), Color.red(behindTabs) <= 255 / 5 + 0x11);
        int below = image.getPixel(4, TopNavigation.FADE_HEIGHT_DP + 20);
        assertTrue("below the fade it is untouched: " + Integer.toHexString(below), Color.red(below) > 240);
        PreviewPagesTest.capture(nav, "p113-top-bar-fade-android-11");
        host.finish();
    }
}
