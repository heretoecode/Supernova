package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** #320: the Details tabs scroll by whole rows; no heading or row is cut at either edge of the page. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
public class WholeRowsTest
{
    private static final int HEADING = 19;
    private static final int CARDS = 132;
    private static final int GAP = 32;

    private final List<Button> cards = new ArrayList<>();
    private LinearLayout column;
    private WholeRows page;

    private void rows(int count)
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        page = new WholeRows(activity, view -> "heading".equals(view.getTag()));
        FrameLayout holder = new FrameLayout(activity);
        column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(0, 22, 0, 0);
        for (int i = 0; i < count; i++)
        {
            TextView heading = new TextView(activity);
            heading.setTag("heading");
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, HEADING);
            size.topMargin = i == 0 ? 0 : GAP;
            size.bottomMargin = 13;
            column.addView(heading, size);
            Button card = new Button(activity);
            card.setFocusableInTouchMode(true);
            cards.add(card);
            column.addView(card, new LinearLayout.LayoutParams(200, CARDS));
        }
        holder.addView(column, new FrameLayout.LayoutParams(-1, -2));
        page.addView(holder, new FrameLayout.LayoutParams(-1, -2));
        page.rows(column);
        activity.setContentView(page, new FrameLayout.LayoutParams(960, 440));
        settle();
    }

    private static void settle()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private void whole(int row)
    {
        cards.get(row).requestFocus();
        settle();
        int top = page.getScrollY();
        int foot = top + page.getHeight();
        assertEquals("a row starts at the top, on row " + row, 0, top % (HEADING + 13 + CARDS + GAP));
        for (int i = 0; i < column.getChildCount(); i += 2)
        {
            View heading = column.getChildAt(i);
            assertFalse("a heading cut at the foot, on row " + row,
                        heading.getTop() < foot && heading.getBottom() > foot);
        }
        View card = cards.get(row);
        assertTrue("the remote's row is whole", card.getTop() >= top && card.getBottom() <= foot);
    }

    @Test
    public void downAndUpEveryRowIsWhole()
    {
        rows(5);
        assertTrue(page.moreBelow());
        for (int row = 0; row < 5; row++)
        {
            whole(row);
        }
        assertFalse("the last row has nothing below it", page.moreBelow());
        assertEquals("two rows show at the end", 3 * (HEADING + 13 + CARDS + GAP), page.getScrollY());
        for (int row = 4; row >= 0; row--)
        {
            whole(row);
        }
        assertEquals(0, page.getScrollY());
    }

    @Test
    public void whatFitsNeitherScrollsNorFades()
    {
        rows(2);
        whole(1);
        assertEquals(0, page.getScrollY());
        assertFalse(page.moreBelow());
    }
}
