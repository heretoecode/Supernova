package com.archos.mediacenter.video.player;

import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** Settings › Subtitles › Subtitles for the hard of hearing: which track, and the order of those found online. */
public class HearingSubtitlesTest
{
    private static OpenSubtitlesSearchResult found(String id, boolean hearing, boolean exact)
    {
        OpenSubtitlesSearchResult result = new OpenSubtitlesSearchResult(id, id, "en");
        result.setHearingImpaired(hearing);
        result.setMoviehashMatch(exact);
        return result;
    }

    private static List<String> order(String choice)
    {
        List<String> ids = new ArrayList<>();
        for (OpenSubtitlesSearchResult result : HearingSubtitles.order(choice, Arrays.asList(
                 found("plain", false, false), found("hearing", true, false), found("exact", false, true),
                 found("plain 2", false, false))))
        {
            ids.add(result.getFileId());
        }
        return ids;
    }

    @Test
    public void theKindYouWantIsFirstOnlineAndThisFilesOwnStaysOnTop()
    {
        assertEquals(Arrays.asList("exact", "hearing", "plain", "plain 2"), order(HearingSubtitles.PREFER));
        assertEquals(Arrays.asList("exact", "plain", "plain 2", "hearing"), order(HearingSubtitles.AVOID));
        assertEquals("left alone", Arrays.asList("plain", "hearing", "exact", "plain 2"),
                     order(HearingSubtitles.EITHER));
    }

    @Test
    public void nothingChosenStaysNothing()
    {
        assertNull(HearingSubtitles.pick(HearingSubtitles.PREFER, null, Arrays.asList(1, 2), track -> true));
        assertEquals(Integer.valueOf(1),
                     HearingSubtitles.pick("something old", 1, Arrays.asList(1, 2), track -> track == 2));
    }
}
