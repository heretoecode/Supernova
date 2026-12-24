package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.leanback.WorkDone;
import android.app.Activity;
import android.app.Application;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.people.People;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R13 (DIAGNOSTICS_0158_19; BRIEF_0158_E §1.1). The owner's Files page froze for 4–11 s on every tab switch: the
 * "looks mismatched" check ran over the whole library (2,059 titles) on the main thread at every page update,
 * compiling a pattern per word. Fails before the fix (the check runs on the main thread from the badge and the list);
 * passes after (worked out once, off the main thread, and read from the store).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R13FilesLagTest
{
    @Before
    public void setUp()
    {
        MismatchStore.clear();
        MatchSanity.mainThreadRuns = 0;
    }

    /** 2,000 titles like the owner's: films and episodes with release clutter, a few matched to the wrong show. */
    static List<Base> library()
    {
        List<Base> media = new ArrayList<>();
        for (int i = 1; i <= 1000; i++)
        {
            media.add(new Movie(i, "/storage/Films/A Made Up Film " + i + " (2021)/A.Made.Up.Film." + i
                                    + ".2021.1080p.WEB-DL.mkv", "A Made Up Film " + i, i, "", 2021, 7, "", null,
                                100000, 0, 0, 0, false, false, false, false, i, 0, 1920, 1080, null, null, null, null,
                                0, 1, 1000, 0));
        }
        for (int i = 1; i <= 1000; i++)
        {
            long id = 5000 + i;
            String show = i % 250 == 0 ? "Surfside 6" : "Fixture Brothers";
            media.add(new Episode(id, id, 1, i, "Episode " + i, 0, 0, "", "", show,
                                  "/storage/TV/Fixture Brothers/Season 01/Fixture.Brothers.S01E" + i + ".mkv", null,
                                  null, 0, 0, 0, 0, false, false, false, false, 1, 0, 1920, 1080, null, null, null,
                                  null, 0, 1, 2000));
        }
        return media;
    }

    @Test
    public void theMismatchCheckNeverRunsOnTheMainThread()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        List<Base> media = library();
        page.update(LibraryCareCounts.count(media, false, video -> false), media.size(), 0, false);
        page.setMedia(media);
        PageTabs tabs = FilesPageTest.findTabs(page);
        // As in the app, which reads its users and tags as it starts; the first test to do so unpacks the database engine.
        People.of(activity);
        long started = WorkDone.nanos();
        tabs.select(FilesPage.LIBRARY_CARE);
        tabs.select(FilesPage.THIS_DEVICE);
        tabs.select(FilesPage.LIBRARY_CARE);
        long tookMs = (WorkDone.nanos() - started) / 1_000_000;
        assertEquals("the word check ran on the main thread", 0, MatchSanity.mainThreadRuns);
        assertTrue("three tab switches took " + tookMs + " ms", tookMs < 3 * 400);
    }

    @Test
    public void storedAnswersFindTheWrongMatchesOnce()
    {
        List<Base> media = library();
        assertEquals(2000, MismatchStore.workOutNow(media));
        // Worked out once: a second pass checks nothing.
        assertEquals(0, MismatchStore.workOutNow(media));
        int wrong = 0;
        for (Base item : media)
            if (MismatchStore.looksWrong((com.archos.mediacenter.video.browser.adapters.object.Video) item))
                wrong++;
        // Episodes 250, 500, 750 and 1000 are matched as Surfside 6.
        assertEquals(4, wrong);
        assertTrue(MismatchStore.upToDate(media));
    }
}
