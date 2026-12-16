package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * R193 (owner, 14 Dec): some show captions carried a year ("Nocturne 2026", "The Agency 2024") and others didn't; the
 * third line was a bare "11 Dec 2026" where Movies say "Added 8 Dec 2026". The year goes from the shown name; the date
 * says what it is ("New episode …" when sorted by last episode added, "Added …" otherwise).
 */
public class R193TvCaptionsTest
{
    @Test
    public void aTrailingYearIsDroppedFromTheShownName()
    {
        assertEquals("Nocturne", LibraryPageModel.shownTitle("Nocturne 2026"));
        assertEquals("The Agency", LibraryPageModel.shownTitle("The Agency (2024)"));
        assertEquals("Blade Runner 2049", LibraryPageModel.shownTitle("Blade Runner 2049 2017"));
        assertEquals("1923", LibraryPageModel.shownTitle("1923"));
        assertEquals("Slow Horses", LibraryPageModel.shownTitle("Slow Horses"));
    }

    @Test
    public void theDateSaysWhatItIs() throws IOException
    {
        String model = new String(Files.readAllBytes(
            Paths.get("src/main/java/com/archos/mediacenter/video/leanback/LibraryPageModel.java")),
            StandardCharsets.UTF_8);
        assertTrue(model.contains("return \"New episode \" + value;"));
        assertTrue(model.contains("return \"Added \" + value;"));
        String pages = new String(Files.readAllBytes(
            Paths.get("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java")),
            StandardCharsets.UTF_8);
        assertTrue("shows' captions use the shown name", pages.contains("LibraryPageModel.shownTitle("));
    }
}
