package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * P39 (owner, 30 Nov): The Agency, one season of 10 episodes in the library, showed TMDB's "2 Seasons · 20 Episodes"
 * before correcting itself. A library show counts only what the library holds, from the first frame.
 */
public class P39LibraryCountsTest {
    @Test
    public void aLibraryShowNeverShowsTmdbTotals() {
        assertEquals("snapshot not ready: the show's own library count", 1,
                     PreviewMoviePage.libraryCount(true, -1, 1, 2));
        assertEquals(10, PreviewMoviePage.libraryCount(true, -1, 10, 20));
        assertEquals("snapshot ready", 1, PreviewMoviePage.libraryCount(true, 1, 1, 2));
        assertEquals("nothing known yet shows nothing", 0, PreviewMoviePage.libraryCount(true, -1, 0, 2));
    }

    @Test
    public void aStreamingTitleShowsTmdbTotals() {
        assertEquals(2, PreviewMoviePage.libraryCount(false, -1, 0, 2));
    }
}
