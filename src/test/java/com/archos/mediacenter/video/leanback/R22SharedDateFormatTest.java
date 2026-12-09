package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/**
 * R22 (report of 6 Dec 19:05): the library page made a new date format for every card it drew. It now shares one
 * per thread; the words are unchanged.
 */
public class R22SharedDateFormatTest
{
    @Test
    public void oneFormatterIsSharedForEveryCard() throws Exception
    {
        String source = Files.readString(
            Path.of("src/main/java/com/archos/mediacenter/video/leanback/LibraryPageModel.java"));
        Matcher made = Pattern.compile("new SimpleDateFormat\\(").matcher(source);
        int count = 0;
        while (made.find())
            count++;
        // Only the two shared formatters' first use; never one per call.
        assertEquals(2, count);
        assertSame(LibraryPageModel.DAY_MONTH_YEAR.get(), LibraryPageModel.DAY_MONTH_YEAR.get());
    }

    @Test
    public void theDatesReadTheSame()
    {
        java.util.TimeZone saved = java.util.TimeZone.getDefault();
        try
        {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"));
            LibraryPageModel.DAY_MONTH_YEAR.remove();
            assertEquals("2 Nov 2026", LibraryPageModel.date(1793577600L));
            assertEquals("", LibraryPageModel.date(0));
        }
        finally
        {
            java.util.TimeZone.setDefault(saved);
            LibraryPageModel.DAY_MONTH_YEAR.remove();
        }
    }
}
