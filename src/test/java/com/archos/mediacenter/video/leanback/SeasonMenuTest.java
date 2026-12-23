package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitchAccess;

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
import java.util.Set;

/**
 * R332: a season's menu (DETAILS.md › Episodes tab and More; USERS_TAGS.md › Tag from anywhere). The season page's
 * More had no Tags, and holding OK on a season's card did nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SeasonMenuTest
{
    private static final long HARBOUR = 500;
    private Application app;
    private People people;
    private Tag christmas;
    private String harbour;
    private PeopleScreen page;
    private PreviewMoviePage details;

    @Before
    public void aHousehold()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        people = People.of(app);
        christmas = people.addTag("Christmas", "Christmas tree", Person.FIRST);
        harbour = Titles.show(HARBOUR, "Harbour Lights");
    }

    @After
    public void close() throws Exception
    {
        page.close();
        UserSwitchAccess.now(app, Person.FIRST);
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

    /** @param only one season's own page, or 0 for the show's */
    private void open(int only)
    {
        Snapshot library = new Snapshot();
        Tvshow show = new Tvshow(8, "Harbour Lights", null, 2, 6, 0, "/fixture");
        Entry entry = new Entry(show, 1, 8, "Drama");
        entry.onlineId = HARBOUR;
        library.shows.add(entry);
        for (int number = 1; number <= 2; number++)
        {
            for (Episode episode : season(number))
            {
                Entry one = new Entry(episode, 1, 8, "Drama");
                one.onlineId = HARBOUR;
                library.episodes.add(one);
            }
        }
        page = new PeopleScreen("home", library);
        details = new PreviewMoviePage(page.activity(), ArrayObjectAdapter::new, action -> {
        }, () -> {
        }, uri -> {
        });
        details.setSnapshot(library);
        if (only > 0)
        {
            details.bindSeason(show, only, season(only), () -> {
            });
        }
        else
        {
            details.bindShow(show, () -> {
            });
            details.setSeason(1, season(1));
            details.setSeason(2, season(2));
        }
        page.show(details);
        page.settle();
    }

    private void more()
    {
        View more = details.findViewWithTag("action:More");
        assertNotNull(more);
        page.press(more);
        page.settle();
    }

    private void hold()
    {
        assertTrue(details.findViewWithTag("section:Episodes").requestFocus());
        page.settle();
        View card = details.findViewWithTag("season-card");
        assertNotNull("the season's card leads its row", card);
        assertTrue(card.requestFocus());
        assertTrue("OK held", card.performLongClick());
        page.settle();
    }

    private void tagIt() throws Exception
    {
        assertNotNull(page.text("For the whole show"));
        page.pressText("Tags");
        page.settle();
        page.pressText("Christmas");
        page.settle();
        assertEquals("the whole show has it", Set.of(christmas.id), people.tagsOf(harbour));
    }

    @Test
    public void theSeasonPagesMoreHasTagsForTheWholeShow() throws Exception
    {
        open(2);
        more();
        assertNotNull(page.text("Series details"));
        assertNotNull(page.text("Delete season"));
        page.picture("r332-1-season-more");
        tagIt();
    }

    @Test
    public void holdingOkOnASeasonsCardOpensItsMenu() throws Exception
    {
        open(0);
        hold();
        assertTrue(page.dialogShowing());
        assertNull("its page's own rows stay there", page.text("Series details"));
        assertNotNull(page.text("Delete season"));
        page.picture("r332-2-season-card-menu");
        tagIt();
    }

    @Test
    public void guestChangesNothingFromEither() throws Exception
    {
        UserSwitchAccess.now(app, people.guest().id);
        open(0);
        for (String locked : List.of("Tags", "Delete season"))
        {
            hold();
            page.pressText(locked);
            assertNotNull(locked, page.text("Guest watches anything; changes nothing."));
            assertFalse(locked + " opens nothing", page.dialogShowing());
            page.pass(8000);
        }
        assertTrue(people.tagsOf(harbour).isEmpty());
    }
}
