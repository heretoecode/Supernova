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
 * R189's heading look was replaced by R204 (owner, 17 Dec). R190: in the year list icons go only where they tell
 * items apart.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R189R190HeadingsTest
{
    /** R204 (owner, 17 Dec) replaces R189's look: see R204HeadingLinesTest. The sentence-case helper stays. */
    @Test
    public void theSentenceCaseHelperKeepsCapitals()
    {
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
