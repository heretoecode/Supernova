package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** #321: with the remote elsewhere, the open tab of Files and Settings wears the grey box, clear of the line. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TabGreyBoxTest extends SettingsOnScreen
{
    @Test
    public void filesOpenTabWearsTheGreyBox() throws Exception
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
            nav.selectTab(3);
            pages.setTab(3);
            Review0158Fixture.settle(nav);
            ViewGroup tab = (ViewGroup) nav.findViewWithTag("semantic:tabs.0");
            assertNotNull("Files' tabs", tab);
            ViewGroup box = (ViewGroup) tab.getChildAt(0);
            assertEquals(PageTabs.OPEN_BOX, fill(box));
            assertEquals("no line of its own", 1, tab.getChildCount());
            int rowLine = top(nav, nav.findViewWithTag("tabs.row-line"));
            assertEquals("the row's line stays 12 px under the boxes", 12,
                         rowLine - (top(nav, box) + box.getHeight()), 1);
            PreviewPagesTest.capture(nav, "tab-grey-box-files");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void settingsOpenTabWearsTheGreyBox() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            TopNavigation nav = open(host);
            TextView tab = nav.findViewWithTag("settings.tab.0");
            assertNotNull("Settings' tabs", tab);
            tab.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,
                                                           android.view.KeyEvent.KEYCODE_DPAD_DOWN));
            Review0158Fixture.settle(nav);
            assertEquals(PageTabs.OPEN_BOX, fill(tab));
            PreviewPagesTest.capture(nav, "tab-grey-box-settings");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static int fill(View box)
    {
        return ((android.graphics.drawable.GradientDrawable) box.getBackground()).getColor().getDefaultColor();
    }

    private static int top(View root, View view)
    {
        assertNotNull(view);
        int[] at = new int[2];
        int[] base = new int[2];
        view.getLocationInWindow(at);
        root.getLocationInWindow(base);
        return at[1] - base[1];
    }
}
