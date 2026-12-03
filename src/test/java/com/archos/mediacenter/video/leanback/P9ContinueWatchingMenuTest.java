package com.archos.mediacenter.video.leanback;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * P9 and P10 (owner, 27 Nov): a Continue Watching card's menu offers Remove from Continue Watching; a watched or started
 * title offers Mark as unwatched, one not started Mark as watched.
 */
public class P9ContinueWatchingMenuTest {
    @Test
    public void continueWatchingCardsOfferRemoval() {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = "Fixture Film";
        spec.started = true;
        spec.play = () -> {
        };
        spec.markWatched = () -> {
        };
        spec.removeFromContinueWatching = () -> {
        };
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec);
        assertTrue(rows.labels.contains("Remove from Continue Watching"));
        assertTrue("started means Mark as unwatched", rows.labels.contains("Mark as unwatched"));
    }

    @Test
    public void notStartedOffersMarkAsWatchedAndNoRemoval() {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = "Fixture Film";
        spec.play = () -> {
        };
        spec.markWatched = () -> {
        };
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec);
        assertFalse(rows.labels.contains("Remove from Continue Watching"));
        assertTrue(rows.labels.contains("Mark as watched"));
        spec.watched = true;
        assertTrue(LibraryItemMenu.rows(spec).labels.contains("Mark as unwatched"));
    }
}
