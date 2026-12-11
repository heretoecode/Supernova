package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;
import com.squareup.picasso.Picasso;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * R34 (owner, 10 Dec 2026): the clock on Files looked grey beside Settings' white one. P111 made one clock, the top
 * bar's, for every page; this checks it is the same white clock, at full strength, with Files and with Settings open.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R34FilesClockTest
{
    private static final int FILES = 3;
    private static final int SETTINGS = 4;

    @Before
    public void picasso()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void filesClockIsAsWhiteAsSettings() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewPages pages = new PreviewPages(host.get(), (holder, item) -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(Review0158Fixture.snapshot());
            Review0158Fixture.settle(nav);
            int settings = brightest(nav, SETTINGS);
            int files = brightest(nav, FILES);
            assertEquals("Files' clock as bright as Settings'", settings, files);
            assertTrue("The clock is white, not grey: " + Integer.toHexString(files), files >= 0xF0);
            Review0158Fixture.save(nav, "r34-files-clock");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** Opens the page and returns the clock's brightest grey level as drawn, after checking its colour and alpha. */
    private static int brightest(TopNavigation nav, int page) throws Exception
    {
        nav.selectTab(page);
        Review0158Fixture.settle(nav);
        TextView clock = nav.findViewWithTag("preview-default-clock");
        assertNotNull(clock);
        assertTrue(clock.isShown());
        assertEquals(Color.WHITE, clock.getCurrentTextColor());
        float alpha = 1f;
        for (View v = clock; v != null && v != nav; v = (View)v.getParent())
            alpha *= v.getAlpha();
        assertEquals("No dimming on the clock or its parents", 1f, alpha, 0.001f);
        clock.setText("00:00");
        Review0158Fixture.settle(nav);
        Bitmap bitmap = Bitmap.createBitmap(Review0158Fixture.WIDTH, Review0158Fixture.HEIGHT,
                                            Bitmap.Config.ARGB_8888);
        nav.draw(new Canvas(bitmap));
        int[] at = new int[2];
        int[] base = new int[2];
        clock.getLocationInWindow(at);
        nav.getLocationInWindow(base);
        int left = Math.max(0, at[0] - base[0]);
        int top = Math.max(0, at[1] - base[1]);
        int max = 0;
        for (int y = top; y < Math.min(bitmap.getHeight(), top + clock.getHeight()); y++)
            for (int x = left; x < Math.min(bitmap.getWidth(), left + clock.getWidth()); x++)
            {
                int p = bitmap.getPixel(x, y);
                max = Math.max(max, Math.min(Color.red(p), Math.min(Color.green(p), Color.blue(p))));
            }
        return max;
    }
}
