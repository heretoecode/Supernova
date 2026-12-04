package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * P32 (owner, 27 Nov): Up through a long list jumped to the tab before the list was back at its top. Up always goes to
 * the row above; only from the first row does Up reach the tab.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w960dp-h300dp-land-mdpi")
public class P32UpThroughListTest
{
    @Test
    public void upWalksRowByRowBeforeTheTab()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        page.update(LibraryCareCounts.count(Collections.emptyList(), false, video -> false), 1808,
                    System.currentTimeMillis(), false);
        com.archos.mediacenter.video.leanback.PageTabs tabs = ReflectionHelpers.getField(page, "tabs");
        tabs.select(FilesPage.LIBRARY_CARE);
        layout(page);
        List<View> rows = new ArrayList<>();
        collect(page, rows);
        assertTrue("Library Care has several rows", rows.size() >= 3);
        View last = rows.get(rows.size() - 1);
        assertTrue(last.requestFocus());
        for (int step = rows.size() - 1; step > 0; step--)
        {
            press(page);
            View focused = page.findFocus();
            assertNotNull(focused);
            assertSame("Up goes to the row above (step " + step + ")", rows.get(step - 1), focused);
        }
        press(page);
        assertSame("from the first row, Up reaches the tab", tabs.tab(tabs.openTab()), page.findFocus());
    }

    private static void press(View page)
    {
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
        page.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP));
        layout(page);
    }

    private static void layout(View page)
    {
        page.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 960, 300);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    private static void collect(View view, List<View> rows)
    {
        Object tag = view.getTag();
        if (("files.row".equals(tag) || "files.row.first".equals(tag)) && view.isFocusable())
        {
            rows.add(view);
            return;
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                collect(((ViewGroup) view).getChildAt(i), rows);
    }
}
