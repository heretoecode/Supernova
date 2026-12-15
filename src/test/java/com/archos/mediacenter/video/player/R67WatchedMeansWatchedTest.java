package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import org.junit.Test;

/**
 * R67 + R68 (owner, 11 Dec): a stop inside the end credits counts as watched however it got there; without credits
 * data, a stop in the last 5 % (at most 3 minutes) does; once counted, no later save writes a resume point. Before the
 * fix a jump to the Credits chapter and a few seconds watched (made-up episode, 55:32 long, stopped at 54:54) kept a
 * resume point, because a real viewing of most of the episode was also asked for.
 */
public class R67WatchedMeansWatchedTest
{
    private static final long EPISODE = (55 * 60 + 32) * 1000L;

    @Test
    public void aStopInTheFilesCreditsChapterIsWatched()
    {
        List<PlaybackChapters.Chapter> chapters = List.of(new PlaybackChapters.Chapter(0, "Opening"),
                                                          new PlaybackChapters.Chapter(52 * 60 * 1000L, "Credits"));
        assertEquals("in_credits", CreditsWatched.why((54 * 60 + 54) * 1000L, null, chapters, EPISODE));
        assertNull("before the credits stays a resume point",
                   CreditsWatched.why(50 * 60 * 1000L, null, chapters, EPISODE));
    }

    @Test
    public void withoutCreditsDataTheLastFivePercentAtMostThreeMinutesIsWatched()
    {
        // 5 % of 55:32 is 2:47, inside the 3-minute cap.
        assertEquals("near_end", CreditsWatched.why(EPISODE - 2 * 60 * 1000L, null, null, EPISODE));
        assertNull(CreditsWatched.why(EPISODE - 3 * 60 * 1000L, null, null, EPISODE));
        long film = 2L * 60 * 60 * 1000;
        assertEquals("a two-hour film: the last 3 minutes", "near_end",
                     CreditsWatched.why(film - 170 * 1000L, null, null, film));
        assertNull(CreditsWatched.why(film - 4 * 60 * 1000L, null, null, film));
    }

    @Test
    public void theEndOfAFinishedEpisodeIsNeverAResumePoint()
    {
        long task = (61 * 60 + 27) * 1000L;
        assertEquals("61:27 of 61:27", "near_end", CreditsWatched.why(task, null, null, task));
        assertEquals("61:19 after reopening", "near_end", CreditsWatched.why(task - 8000, null, null, task));
    }

    @Test
    public void thePlayerAsksNoRealViewingAndKeepsTheCountOnceMade() throws Exception
    {
        String service = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/player/PlayerService.java")), StandardCharsets.UTF_8);
        int start = service.indexOf("private boolean stoppedInCredits(int positionMs)");
        String body = service.substring(start, service.indexOf("\n    }", start));
        assertTrue("no real-viewing condition", !body.contains("realViewingEligible"));
        assertTrue("counted once, kept", body.contains("if (mPlaybackSession.countedWatched)"));
        assertTrue("diagnostics say why", body.contains("\"counted_as_watched\""));
    }
}
