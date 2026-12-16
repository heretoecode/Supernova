package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;

/** P127 (owner, 11 Dec): Details, with the info icon, is the first row of every Home row's long-press menu. */
public class P127HomeMenuDetailsTest
{
    private static LibraryItemMenu.Spec spec()
    {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = "Fixture Film";
        spec.started = true;
        spec.play = () -> {
        };
        spec.details = () -> {
        };
        spec.markWatched = () -> {
        };
        return spec;
    }

    @Test
    public void homeRowMenusStartWithDetails()
    {
        LibraryItemMenu.Spec spec = spec();
        spec.detailsFirst = true;
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec);
        assertEquals("Details", rows.labels.get(0));
        assertEquals("details", rows.icons.get(0));
        assertEquals("once only", rows.labels.indexOf("Details"), rows.labels.lastIndexOf("Details"));
        assertEquals("— Playback", rows.labels.get(1));
    }

    @Test
    public void otherMenusKeepDetailsAfterPlayback()
    {
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec());
        assertEquals("— Playback", rows.labels.get(0));
        assertTrue(rows.labels.indexOf("Details") > 1);
    }

    @Test
    public void everyHomeRowCardAsksForDetailsFirst() throws Exception
    {
        String pages = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java")));
        assertTrue(pages.contains("libraryMenu(e, v, true);"));
        assertTrue(pages.contains("spec.detailsFirst = true;"));
    }
}
