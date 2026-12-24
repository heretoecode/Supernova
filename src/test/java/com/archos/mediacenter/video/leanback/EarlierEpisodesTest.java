package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.EarlierEpisodes.Episode;
import com.archos.mediacenter.video.leanback.EarlierEpisodes.Step;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** "Also delete ‹ None · Watched only · All earlier ›" (`details-v3/tv/28`): what each choice says and takes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class EarlierEpisodesTest
{
    private static List<Episode> earlier(int last, Integer... unwatched)
    {
        List<Episode> episodes = new ArrayList<>();
        for (int number = 1; number <= last; number++)
        {
            Uri file = Uri.parse("smb://nas/tv/Greenwood S01E" + number + ".mkv");
            episodes.add(new Episode(number, !List.of(unwatched).contains(number),
                                     List.of(new DeleteWarning.File(file, "", "", "", 0))));
        }
        return episodes;
    }

    private static List<String> words(List<Step> steps)
    {
        List<String> words = new ArrayList<>();
        steps.forEach(step -> words.add(step.words() + " (" + step.files().size() + ")"));
        return words;
    }

    @Test public void asDrawnTheOneNotWatchedYetIsNamed()
    {
        List<Step> steps = EarlierEpisodes.steps(earlier(10, 7));
        assertEquals(List.of("None (0)", "Watched only · E1 – E10 except E7 (9)", "All earlier · E1 – E10 (10)"),
                     words(steps));
        assertEquals("it starts on those already watched", 1, EarlierEpisodes.first(steps));
    }

    @Test public void withNoneOfThemWatchedItStartsOnNone()
    {
        List<Step> steps = EarlierEpisodes.steps(earlier(2, 1, 2));
        assertEquals(List.of("None (0)", "All earlier · E1 and E2 (2)"), words(steps));
        assertEquals(0, EarlierEpisodes.first(steps));
    }

    @Test public void theFirstEpisodeHasNothingBeforeIt()
    {
        assertTrue(EarlierEpisodes.steps(List.of()).isEmpty());
    }

    /** An episode in two files is one episode, and both go. */
    @Test public void everyCopyGoesWithItsEpisode()
    {
        DeleteWarning.File one = new DeleteWarning.File(Uri.parse("smb://nas/a.mkv"), "", "", "", 0);
        DeleteWarning.File two = new DeleteWarning.File(Uri.parse("smb://nas/b.mkv"), "", "", "", 0);
        List<Step> steps = EarlierEpisodes.steps(List.of(new Episode(1, true, List.of(one, two))));
        assertEquals(List.of("None (0)", "Watched only · E1 (2)", "All earlier · E1 (2)"), words(steps));
    }

    @Test public void aRangeNamesWhatStays()
    {
        List<Integer> ten = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        assertEquals("E3", EarlierEpisodes.range(List.of(3), ten));
        assertEquals("E2 and E9", EarlierEpisodes.range(List.of(2, 9), ten));
        assertEquals("E1 – E10", EarlierEpisodes.range(ten, ten));
        assertEquals("E2 – E4", EarlierEpisodes.range(List.of(2, 3, 4), ten));
        assertEquals("E1 – E6 except E2 and E4", EarlierEpisodes.range(List.of(1, 3, 5, 6), ten));
        assertEquals("three to name are too many", "4 of E1 – E7", EarlierEpisodes.range(List.of(1, 3, 5, 7), ten));
        assertEquals("an episode the library never had isn't missed", "E1 – E5",
                     EarlierEpisodes.range(List.of(1, 2, 5), List.of(1, 2, 5, 8)));
        assertEquals("too long to fit", "3 of E1201 – E1205",
                     EarlierEpisodes.range(List.of(1201, 1203, 1205), List.of(1201, 1202, 1203, 1204, 1205)));
    }
}
