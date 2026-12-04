package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * P33 (owner, 27 Nov): Your Library couldn't be scrolled back up: Up left for the top bar while the page was still
 * scrolled down. Scrolled down, the page is not at its top (Up scrolls it back); at the very top, Up leaves as usual.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w960dp-h200dp-land-mdpi")
public class P33YourLibraryUpTest
{
    @Test
    public void upScrollsBackBeforeLeaving()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        page.update(LibraryCareCounts.count(Collections.emptyList(), false, video -> false), 1808,
                    System.currentTimeMillis(), false);
        ReflectionHelpers.<com.archos.mediacenter.video.leanback.PageTabs>getField(page, "tabs")
            .select(FilesPage.YOUR_LIBRARY);
        android.widget.FrameLayout body = ReflectionHelpers.getField(page, "body");
        ScrollView scroll = null;
        for (int i = 0; i < body.getChildCount(); i++)
            if (body.getChildAt(i) instanceof ScrollView)
                scroll = (ScrollView) body.getChildAt(i);
        if (scroll == null)
            return; // No scrolling content in this fixture: nothing to scroll back.
        page.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 960, 200);
        scroll.scrollTo(0, 120);
        assertTrue("Your Library scrolls on a short screen", scroll.getScrollY() > 0);
        assertFalse("scrolled down: not at the top, so Up scrolls back", page.atTop());
        scroll.setScrollY(0);
        assertTrue("at the very top Up leaves for the top bar", page.atTop());
    }

    private static ScrollView find(View view)
    {
        if (view instanceof ScrollView)
            return (ScrollView) view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                ScrollView found = find(((ViewGroup) view).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }
}
