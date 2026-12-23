package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import android.view.ViewGroup;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.people.People;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * R358 (RULES §2: the remote never lands in the top bar unasked). Two ways a Details page dropped the remote, and
 * the top bar caught it: an empty tab hiding while the remote stood on it, and a show read again (coming back from
 * a season's page does that) while the remote stood on a season's card.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R358DetailsRemoteTest
{
    private PeopleScreen page;
    private PreviewMoviePage details;

    @Before
    public void setUp()
    {
        Application app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
    }

    @After
    public void close() throws Exception
    {
        page.close();
    }

    private void open(Snapshot library)
    {
        page = new PeopleScreen("home", library);
        details = new PreviewMoviePage(page.activity(), ArrayObjectAdapter::new, action -> {
        }, () -> {
        }, uri -> {
        });
        details.setSnapshot(library);
    }

    private void show()
    {
        page.show(details);
        ((TopNavigation) details.getParent().getParent()).selectOrigin();
        details.focusInFirstFrame();
        page.settle();
    }

    private static List<Episode> season(int number)
    {
        List<Episode> episodes = new ArrayList<>();
        for (int n = 1; n <= 3; n++)
        {
            long id = number * 10L + n;
            episodes.add(new Episode(id, id, number, n, "Chapter " + n, 0, 0, "", "", "Harbour Lights",
                                     "/fixture/S" + number + "E" + n + ".mkv", null, null, 1800000, 0, 0, 0, false,
                                     false, false, false, 1, 0, 1920, 1080, "AAC", "h264", null, null, 0, 1, 1000));
        }
        return episodes;
    }

    private void aShow()
    {
        Snapshot library = new Snapshot();
        Tvshow show = new Tvshow(8, "Harbour Lights", null, 2, 6, 0, "/fixture");
        library.shows.add(new Entry(show, 1, 8, "Drama"));
        for (int number = 1; number <= 2; number++)
        {
            for (Episode episode : season(number))
            {
                library.episodes.add(new Entry(episode, 1, 8, "Drama"));
            }
        }
        open(library);
        details.bindShow(show, () -> {
        });
        readAgain();
        show();
    }

    /** What the show's page does each time it is in front again. */
    private void readAgain()
    {
        details.setSeason(1, season(1));
        details.setSeason(2, season(2));
    }

    private String remote()
    {
        View at = page.activity().getWindow().getDecorView().findFocus();
        return at == null ? "nothing" : String.valueOf(at.getTag());
    }

    private static List<View> tagged(View view, String tag, List<View> found)
    {
        if (tag.equals(view.getTag()))
        {
            found.add(view);
        }
        if (view instanceof ViewGroup)
        {
            for (int n = 0; n < ((ViewGroup) view).getChildCount(); n++)
            {
                tagged(((ViewGroup) view).getChildAt(n), tag, found);
            }
        }
        return found;
    }

    @Test
    public void aTabThatTurnsOutEmptyHandsTheRemoteToTheTabThatOpens() throws Exception
    {
        open(new Snapshot());
        details.bind((Movie) BigLibrary.film(41, 0));
        show();
        assertEquals("action:Play", remote());
        assertTrue(details.findViewWithTag("section:Extras").requestFocus());
        page.settle();
        assertEquals("section:Extras", remote());
        int stood = details.getScrollY();
        page.pass(PreviewMoviePage.TAB_SETTLE_MS + 100);
        page.settle();
        assertNull("nothing to show there", details.findViewWithTag("section:Extras"));
        assertEquals("section:Details", remote());
        assertEquals("the page stays where it was", stood, details.getScrollY());
    }

    @Test
    public void aShowReadAgainKeepsTheRemoteOnItsSeasonsCard()
    {
        aShow();
        assertTrue(details.findViewWithTag("section:Episodes").requestFocus());
        page.settle();
        List<View> cards = tagged(details, "season-card", new ArrayList<>());
        assertEquals(2, cards.size());
        assertTrue(cards.get(1).requestFocus());
        page.settle();
        assertEquals("season-card", remote());
        int stood = details.getScrollY();
        readAgain();
        page.settle();
        cards = tagged(details, "season-card", new ArrayList<>());
        assertEquals(2, cards.size());
        assertEquals("season-card", remote());
        assertSame("the same season's", cards.get(1), details.findFocus());
        assertEquals("the page stays where it was", stood, details.getScrollY());
    }

    @Test
    public void aShowReadAgainKeepsTheRemoteOnItsEpisode()
    {
        aShow();
        assertTrue(details.findViewWithTag("section:Episodes").requestFocus());
        page.settle();
        View card = details.findViewWithTag("episode:22");
        assertNotNull(card);
        assertTrue(card.requestFocus());
        page.settle();
        assertEquals("episode:22", remote());
        readAgain();
        page.settle();
        assertEquals("episode:22", remote());
    }
}
