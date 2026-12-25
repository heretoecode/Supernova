package com.archos.mediacenter.video.leanback;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/** R249: From / To step with Left / Right through the years that hold titles, never past each other. */
public class LibraryFiltersTest
{
    private static final List<Integer> PRESENT = Arrays.asList(1994, 2019, 2021, 2024);

    /** #282: a web address where a network's name should be is no network. */
    @Test
    public void anAddressIsNoStudio()
    {
        assertEquals("Cobalt Television|Ironbridge Studios",
                     LibraryLists.studioNames("Cobalt Television|about:blank|Ironbridge Studios"));
        assertEquals("", LibraryLists.studioNames("about:blank"));
        assertEquals("", LibraryLists.studioNames("https://example.com/a"));
        assertEquals("Out and About, Inc", LibraryLists.studioNames("Out and About, Inc"));
    }

    @Test
    public void fromStepsUpFromTheOldestYearAndBackToNoLimit()
    {
        assertArrayEquals(new int[] {2019, 0}, LibraryLists.step(PRESENT, 0, 0, true, 1));
        assertArrayEquals(new int[] {0, 0}, LibraryLists.step(PRESENT, 2019, 0, true, -1));
        assertArrayEquals("no further than the oldest", new int[] {0, 0}, LibraryLists.step(PRESENT, 0, 0, true, -1));
    }

    @Test
    public void toStepsDownFromTheNewestYearAndBackToNoLimit()
    {
        assertArrayEquals(new int[] {0, 2021}, LibraryLists.step(PRESENT, 0, 0, false, -1));
        assertArrayEquals(new int[] {0, 0}, LibraryLists.step(PRESENT, 0, 2021, false, 1));
        assertArrayEquals(new int[] {0, 0}, LibraryLists.step(PRESENT, 0, 0, false, 1));
    }

    @Test
    public void theTwoEndsNeverCross()
    {
        assertArrayEquals(new int[] {2021, 2021}, LibraryLists.step(PRESENT, 2021, 2021, true, 1));
        assertArrayEquals(new int[] {2021, 2021}, LibraryLists.step(PRESENT, 2021, 2021, false, -1));
    }

    @Test
    public void aYearWithNoTitlesStepsToTheNearestThatHasSome()
    {
        assertArrayEquals(new int[] {2019, 0}, LibraryLists.step(PRESENT, 2000, 0, true, 1));
        assertArrayEquals(new int[] {0, 0}, LibraryLists.step(PRESENT, 2000, 0, true, -1));
    }

    @Test
    public void theSameWordsForARangeEverywhere()
    {
        assertEquals("Any", LibraryLists.yearSummary(0, 0));
        assertEquals("From 1994", LibraryLists.yearSummary(1994, 0));
        assertEquals("Up to 2010", LibraryLists.yearSummary(0, 2010));
        assertEquals("1994 – 2010", LibraryLists.yearSummary(1994, 2010));
        assertEquals("2010", LibraryLists.yearSummary(2010, 2010));
    }
}
