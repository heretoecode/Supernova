package com.archos.mediacenter.video.leanback;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * P9 and P10 (owner, 27 Nov): a Continue Watching card's menu offers Remove from Continue Watching; a watched or started
 * title offers Reset watch status, one not started Mark as watched.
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
        spec.resetWatch = () -> {
        };
        spec.removeFromContinueWatching = () -> {
        };
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec);
        assertTrue(rows.labels.contains("Remove from Continue Watching"));
        assertTrue("R245: a started title has both", rows.labels.contains("Mark as watched"));
        assertTrue("started means Reset watch status", rows.labels.contains("Reset watch status"));
    }

    @Test
    public void notStartedOffersMarkAsWatchedAndNoRemoval() {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = "Fixture Film";
        spec.play = () -> {
        };
        spec.markWatched = () -> {
        };
        spec.resetWatch = () -> {
        };
        LibraryItemMenu.Rows rows = LibraryItemMenu.rows(spec);
        assertFalse(rows.labels.contains("Remove from Continue Watching"));
        assertTrue(rows.labels.contains("Mark as watched"));
        assertFalse("nothing to reset yet", rows.labels.contains("Reset watch status"));
        spec.watched = true;
        assertFalse(LibraryItemMenu.rows(spec).labels.contains("Mark as watched"));
        assertTrue(LibraryItemMenu.rows(spec).labels.contains("Reset watch status"));
    }

    /** R244, R245: no two icons alike in Continue Watching's menu (RULES §10). */
    @Test
    public void noTwoIconsAlike() {
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        Runnable any = () -> {
        };
        spec.started = true;
        spec.play = any;
        spec.playFromStart = any;
        spec.markWatched = any;
        spec.resetWatch = any;
        spec.removeFromContinueWatching = any;
        spec.fixMatch = any;
        spec.remove = any;
        spec.delete = any;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (String icon : LibraryItemMenu.rows(spec).icons)
            assertTrue("used twice: " + icon, icon == null || seen.add(icon));
    }
}
