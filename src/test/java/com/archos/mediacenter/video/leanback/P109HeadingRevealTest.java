package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.graphics.Color;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * P109 (RULES §16): focusing a section's first row shows its heading; the page's first section scrolls right back to
 * the top. Two pages shaped like Files › Connections and Library Care (a heading, rows, a second heading, rows).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P109HeadingRevealTest
{
    private TextView firstHeading;
    private TextView secondHeading;
    private View firstRow;
    private View secondSectionFirstRow;
    private View lastRow;
    private View root;

    private ScrollView page(Activity activity, String first, String second)
    {
        ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(Color.parseColor("#16181C"));
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(48, 24, 48, 27);
        firstHeading = heading(activity, first);
        column.addView(firstHeading, new LinearLayout.LayoutParams(-1, 30));
        for (int i = 0; i < 6; i++)
        {
            View row = row(activity, first + " row " + (i + 1));
            if (i == 0)
                firstRow = row;
            column.addView(row, new LinearLayout.LayoutParams(-1, 60));
        }
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-1, 30);
        gap.topMargin = 64;
        secondHeading = heading(activity, second);
        column.addView(secondHeading, gap);
        for (int i = 0; i < 8; i++)
        {
            View row = row(activity, second + " row " + (i + 1));
            if (i == 0)
                secondSectionFirstRow = row;
            lastRow = row;
            column.addView(row, new LinearLayout.LayoutParams(-1, 60));
        }
        scroll.addView(column);
        HeadingReveal.watch(scroll);
        FrameLayout root = new FrameLayout(activity);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        activity.setContentView(root);
        this.root = root;
        settle();
        return scroll;
    }

    private static TextView heading(Activity activity, String words)
    {
        TextView heading = new TextView(activity);
        heading.setText(words);
        heading.setTextColor(Color.WHITE);
        heading.setFocusable(false);
        return heading;
    }

    private static View row(Activity activity, String words)
    {
        TextView row = new TextView(activity);
        row.setText(words);
        row.setTextColor(Color.WHITE);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setOnFocusChangeListener((v, focused) -> v.setBackgroundColor(focused ? Color.WHITE : 0));
        return row;
    }

    /** Lays the page out at the screen's size (no layout pass is left pending), then lets posted work run. */
    private void settle()
    {
        for (int i = 0; i < 4; i++)
        {
            root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 960, 540);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));
        }
    }

    private static boolean shows(ScrollView scroll, View view)
    {
        int top = view.getTop();
        return top >= scroll.getScrollY() && view.getBottom() <= scroll.getScrollY() + scroll.getHeight();
    }

    private ScrollView backToTheFirstRow(String first, String second)
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ScrollView scroll = page(activity, first, second);
        lastRow.requestFocus();
        settle();
        assertTrue("Down to the bottom scrolls the page", scroll.getScrollY() > 0);
        assertTrue(!shows(scroll, firstHeading));
        firstRow.requestFocus();
        settle();
        assertEquals("Back to the first row, the page is at its top", 0, scroll.getScrollY());
        assertTrue(first + " shows again", shows(scroll, firstHeading));
        return scroll;
    }

    @Test
    public void connectionsShowsYourConnectionsAgain() throws Exception
    {
        ScrollView scroll = backToTheFirstRow("Your Connections", "Found on your network");
        PreviewPagesTest.capture(scroll, "p109-connections-heading-back");
    }

    @Test
    public void libraryCareShowsLibraryHealthAgain() throws Exception
    {
        ScrollView scroll = backToTheFirstRow("Library Health", "Matching");
        PreviewPagesTest.capture(scroll, "p109-library-care-heading-back");
    }

    @Test
    public void aSectionHalfWayDownShowsItsHeading() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ScrollView scroll = page(activity, "Library Health", "Matching");
        lastRow.requestFocus();
        settle();
        View rowAfter = ((LinearLayout) scroll.getChildAt(0)).getChildAt(9);
        rowAfter.requestFocus();
        settle();
        secondSectionFirstRow.requestFocus();
        settle();
        assertTrue("Matching shows with its first row", shows(scroll, secondHeading));
        assertTrue(shows(scroll, secondSectionFirstRow));
        PreviewPagesTest.capture(scroll, "p109-section-half-way-heading-back");
    }
}
