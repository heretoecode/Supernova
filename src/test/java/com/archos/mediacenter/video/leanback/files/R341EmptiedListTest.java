package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PageTabs;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.Arrays;
import java.util.Collections;

/** R341: when the last title of a Library Care list is done, the remote is on the open tab, not in the top bar. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
public class R341EmptiedListTest
{
    private Button topBar;
    private FilesPage page;
    private PageTabs tabs;

    @Before
    public void aPageUnderATopBar()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        LinearLayout screen = new LinearLayout(activity);
        screen.setOrientation(LinearLayout.VERTICAL);
        topBar = new Button(activity);
        topBar.setFocusableInTouchMode(true);
        page = new FilesPage(activity);
        screen.addView(topBar, new LinearLayout.LayoutParams(-1, 40));
        screen.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        activity.setContentView(screen);
        tabs = ReflectionHelpers.getField(page, "tabs");
        page.setMedia(Arrays.asList(unmatched(31, "qx7 holiday tape"), unmatched(32, "zz clip")));
        page.update(LibraryCareCounts.count(Collections.emptyList(), false, video -> false), 1808,
                    System.currentTimeMillis(), false);
        tabs.select(FilesPage.LIBRARY_CARE);
        ReflectionHelpers.callInstanceMethod(page, "openCare",
                                             ReflectionHelpers.ClassParameter.from(String.class, "unmatched"));
        settle();
    }

    @Test
    public void theLastOneDoneLeavesTheRemoteOnTheTab()
    {
        press("It's right, zz clip");
        assertTrue("still on the list", page.hasFocus() && !tabs.hasFocus());
        press("It's right, qx7 holiday tape");
        assertTrue("nothing in the top bar", !topBar.hasFocus());
        assertSame(tabs.tab(FilesPage.LIBRARY_CARE), page.findFocus());
    }

    private void press(String button)
    {
        View it = described(page, button);
        assertNotNull(button, it);
        ((View) it.getParent()).requestFocus();
        settle();
        assertTrue(it.requestFocus());
        it.performClick();
        settle();
    }

    private static void settle()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static Video unmatched(long id, String name)
    {
        return new Video(id, "/storage/Films/" + name + ".mkv", name, null, 6720000, 0, 0, 0, false, false, false,
                         false, 0, 1000);
    }

    private static View described(View view, String words)
    {
        if (words.contentEquals(String.valueOf(view.getContentDescription())))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = described(((ViewGroup) view).getChildAt(i), words);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }
}
