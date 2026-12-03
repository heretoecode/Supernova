package com.archos.mediacenter.video.leanback.search;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * P40 (owner, 30 Nov): a title appears nowhere, Search included, until it is matched. A bare file (still being
 * matched, or not matched) is not listed; a matched film or episode is.
 */
public class P40SearchReadyTest {
    @Test
    public void unmatchedFilesAreNotListed() {
        Video bare = new Video(1, "/server/Leon The Professional (1994) {tmdb-101}.mkv",
                               "Leon The Professional (1994) {tmdb-101}", null, 10000, 0, 0, 0, false, false, false,
                               false, 0, 1000);
        assertFalse(PreviewSearch.ready(bare));
    }

    @Test
    public void matchedTitlesAreListed() {
        Movie film = new Movie(2, "/server/film.mkv", "Fixture Film", 2, "A synopsis.", 2024, 7, "", null, 100000, 0,
                               0, 0, false, false, false, false, 1, 1, 1920, 1080, "AAC", null, null, null, 0, 1, 1000,
                               0);
        Episode episode = new Episode(3, 3, 1, 1, "Pilot", 1642377600000L, 0, "", "A synopsis.", "Fixture Show",
                                      "/server/show/S1E1.mkv", null, null, 0, 0, 0, 0, false, false, false, false, 1, 0,
                                      1920, 1080, null, null, null, null, 0, 1, 2000);
        assertTrue(PreviewSearch.ready(film));
        assertTrue(PreviewSearch.ready(episode));
    }
}
