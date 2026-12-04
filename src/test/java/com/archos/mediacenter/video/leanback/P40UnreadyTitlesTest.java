package com.archos.mediacenter.video.leanback;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.NonIndexedVideo;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * P40 (owner, 30 Nov): "Léon: The Professional (1994) {tmdb-…}" showed in Recently added as its bare folder name. A
 * title appears on no page until it is matched; the unmatched file stays in Library Care.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P40UnreadyTitlesTest {
    @Test
    public void anUnmatchedFileIsNotRecentlyAdded() {
        Video bare = new NonIndexedVideo("sftp://seedbox.example/media/Leon (1994) {tmdb-101}/Leon.mkv");
        Movie matched = new Movie(2, "/fixture/film", "A Matched Film", 2, "Synopsis", 2024, 7, "", null, 100000, 0,
                                  0, 0, false, false, false, false, 2, 2, 1920, 1080, null, null, null, null, 0, 1,
                                  1000, 0);
        List<Entry> videos = new ArrayList<>();
        videos.add(new Entry(bare, 1, 0, ""));
        videos.add(new Entry(matched, 2, 0, "Drama"));
        Snapshot snapshot = PreviewLibraryLoader.build(videos, Collections.emptyList());
        assertEquals("the unmatched file is kept for Library Care", 1, snapshot.unmatched.size());
        for (Entry e : snapshot.recent)
            assertNotSame("not on Recently added", bare, e.media);
        assertTrue("the matched film is", snapshot.recent.stream().anyMatch(e -> e.media == matched));
    }
}
