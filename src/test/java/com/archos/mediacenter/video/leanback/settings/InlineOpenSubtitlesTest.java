package com.archos.mediacenter.video.leanback.settings;

import java.util.TimeZone;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

/** `settings-v3/tv/05c`: the account panel's words, worked out without the network. */
public class InlineOpenSubtitlesTest {
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    /** 9 Dec 2026 18:40 UTC. */
    private static final long NOW = 1796774400000L + 18 * 3600000L + 40 * 60000L;

    @Test
    public void downloadsLeftReadsAsSomeOfAll() {
        assertEquals("17 of 20", InlineOpenSubtitles.downloadsLeft(17, 20));
        assertEquals("20 of 20", InlineOpenSubtitles.downloadsLeft(25, 20));
        assertEquals("Unknown", InlineOpenSubtitles.downloadsLeft(-1, -1));
        assertEquals("Next 20 from", InlineOpenSubtitles.nextLabel(20));
        assertEquals("More from", InlineOpenSubtitles.nextLabel(-1));
    }

    @Test
    public void nextDownloadsSayTodayTomorrowOrTheDate() {
        assertEquals("Tomorrow 01:00", InlineOpenSubtitles.nextFrom("2026-12-10T01:00:00.000Z", NOW, UTC));
        assertEquals("Today 21:30", InlineOpenSubtitles.nextFrom("2026-12-09T21:30:00Z", NOW, UTC));
        assertEquals("12 Dec 01:00", InlineOpenSubtitles.nextFrom("2026-12-12T01:00:00.000Z", NOW, UTC));
        assertEquals("Unknown", InlineOpenSubtitles.nextFrom("", NOW, UTC));
        assertEquals("Unknown", InlineOpenSubtitles.nextFrom("soon", NOW, UTC));
    }
}
