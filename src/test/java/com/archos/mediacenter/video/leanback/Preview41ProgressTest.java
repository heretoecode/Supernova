package com.archos.mediacenter.video.leanback;
import android.app.Application;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import java.util.*;
import org.junit.*;
import org.junit.After;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks committed episode progress, completion thresholds and shared home playback targets. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class Preview41ProgressTest {
    @org.junit.Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    Application context;
    PreviewPagesTest fixture = new PreviewPagesTest();

    @Before
    public void setup() {
        context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
    }

    Entry episode(int n, int resume, boolean watched, long time) {
        Entry e = fixture.episode(n, resume, watched, time, n);
        e.onlineId = 7;
        return e;
    }

    @Test
    public void finalEpisodePositiveBookmarkWinsOverSeenThreshold() {
        Entry finalEpisode = episode(9, 986000, true, 20);
        assertFalse(PreviewSeriesJourney.completed((Video) finalEpisode.media));
        assertSame(finalEpisode, PreviewSeriesJourney.select(context, Arrays.asList(finalEpisode)).episode);
    }

    @Test
    public void briefLaterVisitPreservesCommittedEpisode() {
        Entry first = episode(1, 5000, false, 10), later = episode(4, 2000, false, 30);
        PreviewSeriesJourney.select(context, Arrays.asList(first));
        VideoDbInfo info = new VideoDbInfo();
        info.id = 4;
        info.isShow = true;
        info.scraperShowId = "7";
        info.scraperSeasonNr = 1;
        info.scraperEpisodeNr = 4;
        info.duration = 1800000;
        info.lastTimePlayed = 30;
        PreviewSeriesJourney.record(context, info, false, 2000);
        assertSame(first, PreviewSeriesJourney.select(context, Arrays.asList(first, later)).episode);
        PreviewSeriesJourney.record(context, info, false, 180000);
        assertSame(later, PreviewSeriesJourney.select(context, Arrays.asList(first, later)).episode);
    }

    /** The 0.160 audit, A2: "Reset watch status" on the episode just finished puts it up next again. */
    @Test
    public void aResetEpisodeIsUpNextAgain() {
        VideoDbInfo info = new VideoDbInfo();
        info.id = 3;
        info.isShow = true;
        info.scraperShowId = "7";
        info.scraperSeasonNr = 1;
        info.scraperEpisodeNr = 3;
        info.lastTimePlayed = 30;
        PreviewSeriesJourney.record(context, info, true, 200000);
        List<Entry> season = Arrays.asList(episode(2, -2, true, 20), episode(3, 0, false, 0), episode(4, 0, false, 0));
        assertSame(season.get(2), PreviewSeriesJourney.select(context, season).episode);
        PreviewSeriesJourney.reset(context, info, true);
        assertSame(season.get(1), PreviewSeriesJourney.select(context, season).episode);
        PreviewSeriesJourney.reset(context, info, false);
        List<Entry> unseen = Arrays.asList(episode(2, 0, false, 0), episode(3, 0, false, 0));
        assertFalse("a reset season starts afresh", PreviewSeriesJourney.select(context, unseen).started);
    }

    /** 0.161.1: with its file gone the show left Continue Watching, and Play began at its first episode again. */
    @Test
    public void whenTheBegunEpisodeHasGoneTheNextOneIsUp() {
        VideoDbInfo info = new VideoDbInfo();
        info.id = 3;
        info.isShow = true;
        info.scraperShowId = "7";
        info.scraperSeasonNr = 1;
        info.scraperEpisodeNr = 3;
        info.duration = 1800000;
        info.lastTimePlayed = 30;
        PreviewSeriesJourney.record(context, info, false, 600000);
        Entry first = episode(1, 0, false, 0), begun = episode(3, 600000, false, 30), next = episode(4, 0, false, 0);
        assertSame(begun, PreviewSeriesJourney.select(context, Arrays.asList(first, begun, next)).episode);
        assertSame(next, PreviewSeriesJourney.select(context, Arrays.asList(first, next)).episode);
    }

    @Test
    public void thresholdHasCentralBounds() {
        assertEquals(60000, PreviewSeriesJourney.meaningfulViewMs(100000));
        assertEquals(120000, PreviewSeriesJourney.meaningfulViewMs(1200000));
        assertEquals(180000, PreviewSeriesJourney.meaningfulViewMs(3600000));
    }

    @Test
    public void completionAdvancesToNextAvailableEpisode() {
        Entry first = episode(1, -2, true, 10), next = episode(2, 0, false, 0);
        assertSame(next, PreviewSeriesJourney.select(context, Arrays.asList(first, next)).episode);
    }

    @Test
    public void seriesHeroLabelUsesTheSameCommittedTargetAsPlayback() {
        assertEquals("Play",
            PreviewSeriesJourney.playLabel(
                PreviewSeriesJourney.select(context, Arrays.asList(episode(1, 0, false, 0)))));
        assertEquals("Resume S1 E3",
            PreviewSeriesJourney.playLabel(
                PreviewSeriesJourney.select(context, Arrays.asList(episode(3, 12000, false, 20)))));
        assertEquals(
            "Play", PreviewSeriesJourney.playLabel(PreviewSeriesJourney.select(context, Collections.emptyList())));
    }
}
