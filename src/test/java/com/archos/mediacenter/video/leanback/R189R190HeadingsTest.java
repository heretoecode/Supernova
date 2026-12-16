package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R189 (owner, 14 Dec; RULES §5): panel and menu headings are in sentence case, white, on the left, with an icon and
 * no lines. R190: in the year list icons go only where they tell items apart.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R189R190HeadingsTest
{
    @Test
    public void panelHeadingsAreSentenceCaseWhiteLeftWithAnIconAndNoLines()
    {
        Context c = RuntimeEnvironment.getApplication();
        String[] titles = {"What To Show", "How To Show It", "Quick Choices", "Your Own Range"};
        String[] expected = {"What to show", "How to show it", "Quick choices", "Your own range"};
        for (int i = 0; i < titles.length; i++) {
            View view = SupernovaStyle.groupHeading(c, titles[i], 12f);
            LinearLayout heading = (LinearLayout) view;
            assertEquals("only the words, no lines", 1, heading.getChildCount());
            TextView label = (TextView) heading.getChildAt(0);
            assertEquals(expected[i], label.getText().toString());
            assertEquals(Color.WHITE, label.getCurrentTextColor());
            assertEquals(Gravity.START, heading.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
            assertNotNull(titles[i] + " has an icon", label.getCompoundDrawablesRelative()[0] != null
                          ? label.getCompoundDrawablesRelative()[0] : label.getCompoundDrawables()[0]);
            assertTrue(titles[i] + " has its own icon", SupernovaStyle.headingIcon(titles[i]) != null);
        }
        assertEquals("Shown on TV", SupernovaStyle.sentence("Shown On TV"));
    }

    @Test
    public void theYearListHasIconsOnlyWhereTheyTellItemsApart()
    {
        assertEquals("infinity", LibraryFilters.yearIcon("Any year"));
        assertEquals("time", LibraryFilters.yearIcon("Last 5 years · 2022–2026"));
        assertEquals(LibraryFilters.NO_ICON, LibraryFilters.yearIcon("This year · 2026"));
        assertEquals(LibraryFilters.NO_ICON, LibraryFilters.yearIcon("1990s"));
        assertEquals(LibraryFilters.NO_ICON, LibraryFilters.yearIcon("From"));
    }
}
