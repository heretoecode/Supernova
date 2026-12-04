package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * P6 (b) (owner, 27 Nov): wrong matches nobody flagged. The owner's two examples are flagged; right matches, release
 * clutter and names with a TMDB ID are not.
 */
public class P6MatchSanityTest
{
    @Test
    public void theOwnersTwoWrongMatchesAreFlagged()
    {
        assertTrue(MatchSanity.looksWrong("Only Fools and Horses - S01E05 - A Slow Bus to Chingford.mp4",
                                          "Season 01", "Surfside 6"));
        assertTrue(MatchSanity.looksWrong("Only Fools and Horses - S03E03 - Friday the 14th.mp4", null,
                                          "Step by Step"));
    }

    @Test
    public void rightMatchesAreLeftAlone()
    {
        assertFalse(MatchSanity.looksWrong("Only Fools and Horses - S01E05 - A Slow Bus to Chingford [720p].mp4",
                                           "Only Fools and Horses (1981) [tmdbid-4592]", "Only Fools and Horses"));
        assertFalse(MatchSanity.looksWrong("Blue.Planet.III.S01E02.1080p.WEB.h264.mkv", null, "Blue Planet III"));
        assertFalse(MatchSanity.looksWrong("A Film (2020) [1080p].mkv", "A Film (2020) {tmdb-67890}", "A Film"));
        assertFalse("the folder names it even when the file doesn't",
                    MatchSanity.looksWrong("S02E10.mkv", "MobLand (2025)", "MobLand"));
    }

    @Test
    public void nothingToCompareIsNeverFlagged()
    {
        assertFalse(MatchSanity.looksWrong("S01E01.mkv", "Season 1", "Some Show"));
        assertFalse(MatchSanity.looksWrong("video.mkv", null, ""));
    }

    /** P6 (c): Check matches lists every title whose name shares no word with its file or folder, and only those. */
    @Test
    public void checkMatchesListsTheMismatches()
    {
        String[] wrong = {"Only Fools and Horses - S01E05 - A Slow Bus to Chingford.mp4", "Season 01", "Surfside 6"};
        String[] right = {"Only Fools and Horses - S01E01 - Big Brother.mp4", "Season 01", "Only Fools and Horses"};
        String[] film = {"Film Title (2020) [1080p].mkv", "Film Title (2020)", "Film Title"};
        java.util.List<String[]> found = MatchCheck.mismatches(java.util.Arrays.asList(wrong, right, film), n -> n);
        org.junit.Assert.assertEquals(1, found.size());
        org.junit.Assert.assertSame(wrong, found.get(0));
    }
}
