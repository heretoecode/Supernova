package com.archos.mediacenter.video.leanback;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks technical metadata enrichment covers physical versions and respects file fingerprints. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewTechnicalEnrichmentTest {
    private Entry entry(long id) {
        return new Entry(new Video(id, "/storage/file-" + id + ".mkv", "File", null, 10000, 0, 0, 0, false, false,
                             false, false, 0, 1000),
            0, 0, "");
    }
    @Test
    public void homePriorityStillIncludesEveryPhysicalVersion() {
        PreviewLibraryLoader.Snapshot snapshot = new PreviewLibraryLoader.Snapshot();
        Entry home = entry(1), visible = entry(2), alternate = entry(3);
        snapshot.continuingMovies.add(home);
        snapshot.movies.add(visible);
        snapshot.technical.addAll(Arrays.asList(home, visible, alternate));
        List<Entry> candidates = new ArrayList<>(PreviewMetadata.waiting(snapshot, 0).values());
        assertEquals(Arrays.asList(home, visible, alternate), candidates);
        visible.measured = true;
        assertEquals("not again", 2, PreviewMetadata.waiting(snapshot, 0).size());
    }
    @Test
    public void detailsShowsWhatTheLibraryKnowsOfTheFile() {
        Application app = RuntimeEnvironment.getApplication();
        Entry entry = entry(17);
        entry.modified = 100;
        PreviewLibraryLoader.Snapshot snapshot = new PreviewLibraryLoader.Snapshot();
        snapshot.technical.add(entry);
        entry.hdr = "HLG";
        Video reloaded = (Video) entry(17).media;
        assertEquals("HLG", PreviewVariants.dynamicRange(app, reloaded, snapshot));
        entry.hdr = "";
        assertEquals("", PreviewVariants.dynamicRange(app, reloaded, snapshot));
        assertEquals("", PreviewVariants.dynamicRange(app, reloaded, null));
        assertNull(reloaded.getMetadata());
    }
}
