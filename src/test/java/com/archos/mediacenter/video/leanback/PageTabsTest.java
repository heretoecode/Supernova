package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** #321: every tab row wears the top bar's boxes; the open tab's is the same above and below the remote. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class PageTabsTest
{
    @Test
    public void theOpenTabHasTheGreyBoxWhereverTheRemoteIs()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        Button above = new Button(activity);
        Button below = new Button(activity);
        above.setFocusableInTouchMode(true);
        below.setFocusableInTouchMode(true);
        PageTabs tabs = new PageTabs(activity, new String[] {"One", "Two"}, new String[] {"info", "tv"}, open -> { });
        page.addView(above);
        page.addView(tabs);
        page.addView(below);
        activity.setContentView(page);
        for (Button elsewhere : new Button[] {above, below})
        {
            elsewhere.requestFocus();
            tabs.refresh();
            wears(tabs.tab(0), 0x29FFFFFF, 0xB8FFFFFF);
            wears(tabs.tab(1), 0, 0xFF9AA4B6);
        }
        tabs.tab(1).requestFocus();
        wears(tabs.tab(0), 0, 0xFF9AA4B6);
        wears(tabs.tab(1), SupernovaStyle.FOCUS_FILL, SupernovaStyle.FOCUS_TEXT);
        assertEquals("nothing under the box", 1, ((ViewGroup) tabs.tab(0)).getChildCount());
    }

    private static void wears(View tab, int fill, int ink)
    {
        View box = ((ViewGroup) tab).getChildAt(0);
        assertEquals(ink, ((TextView) ((ViewGroup) box).getChildAt(0)).getCurrentTextColor());
        if (fill == 0)
        {
            assertNull(box.getBackground());
            return;
        }
        assertEquals(fill, ((GradientDrawable) box.getBackground()).getColor().getDefaultColor());
    }
}
