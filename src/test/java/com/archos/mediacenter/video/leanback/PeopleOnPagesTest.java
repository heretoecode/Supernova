package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.people.HeroPeople;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.leanback.people.WatchWithout;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.archos.mediacenter.video.leanback.search.TitleMenu;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitchAccess;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.Viewer;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediascraper.MovieTags;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Users and tags on the pages that were there already (USERS_TAGS.md › Screens 05, 08 to 12, 14, 16, 26, 27): the
 * long-press menu, Filters, select mode, Home's rows, Search, Library Care, Details and Play.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class PeopleOnPagesTest
{
    private Application app;
    private People people;
    private Person alex;
    private Person together;
    private Tag christmas;
    private Snapshot library;
    private List<String> films;
    private PeopleScreen page;

    @Before
    public void aHousehold()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        people = People.of(app);
        alex = people.addPerson("Alex", "Rocket");
        together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, Person.FIRST));
        christmas = people.addTag("Christmas", "Christmas tree", Person.FIRST);
        library = Review0158Fixture.snapshot();
        films = PeopleScreen.names(library.movies);
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
    }

    private void open(String tab)
    {
        page = new PeopleScreen(tab, library);
    }

    private void picture(String name) throws Exception
    {
        page.picture(name);
    }

    private String facts()
    {
        return ((TextView) page.row("library.toolbar.facts")).getText().toString();
    }

    private View poster(String name)
    {
        View poster = Review0158Fixture.byDescription(page.pages, name);
        assertNotNull(name + " is on the page", poster);
        return poster;
    }

    private void hold(View card)
    {
        card.requestFocus();
        assertTrue(card.performLongClick());
        page.settle();
    }

    // 05 The long-press menu.

    @Test
    public void everyTitlesMenuHasItsTags() throws Exception
    {
        people.tag(List.of(films.get(0)), christmas.id, true);
        open("movies");
        hold(poster("Conclave"));
        assertNotNull("the title's own under the row", page.text("Christmas"));
        picture("people-05-long-press");
        page.pressText("Tags");
        page.press("tags.user:" + alex.id);
        picture("people-06-over-the-menu");
        assertEquals(Set.of(alex.id), people.usersOf(films.get(0)));
        page.back();
        assertNotNull("the row keeps up", page.text("Alex, Christmas"));
        assertNotNull(page.text("Select titles"));
    }

    @Test
    public void homesCardsHaveItToo()
    {
        open("home");
        hold(poster("Anora"));
        assertNotNull(page.text("Tags"));
    }

    // What the view hides, and 09 Filters.

    @Test
    public void somebodyElsesTitlesLeaveThePageAndFiltersBringThemBack() throws Exception
    {
        people.giveTo(films.subList(0, 3), alex.id, true);
        people.giveTo(films.subList(3, 4), together.id, true);
        people.tag(films.subList(4, 6), christmas.id, true);
        open("movies");
        assertNull(Review0158Fixture.byDescription(page.pages, "Conclave"));
        assertEquals("10 titles · 4 hidden by Me", facts());
        page.press("control:0");
        assertNotNull(page.text("Me's view hides Alex and Together"));
        picture("people-09-filters");
        View row = page.clickable("Alex");
        page.key(row, KeyEvent.KEYCODE_DPAD_LEFT);
        assertNotNull("Off: theirs are back among the rest", Review0158Fixture.byDescription(page.pages, "Conclave"));
        assertEquals("13 titles · 1 hidden by Me", facts());
        page.key(row, KeyEvent.KEYCODE_DPAD_RIGHT);
        page.key(row, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertNull("Only: nothing else", Review0158Fixture.byDescription(page.pages, "Dune"));
        assertNotNull(Review0158Fixture.byDescription(page.pages, "Conclave"));
        picture("people-09-only-alex");
    }

    @Test
    public void aPageThatIsAllSomebodyElsesSaysSo() throws Exception
    {
        people.giveTo(films, alex.id, true);
        open("movies");
        assertNotNull(page.text("hidden by Me"));
        picture("people-09-everything-hidden");
    }

    @Test
    public void homeShowsTheUsersOwnAndATagsRow() throws Exception
    {
        people.giveTo(films.subList(4, 6), alex.id, true);
        people.tag(films.subList(5, 9), christmas.id, true);
        people.change(new Tag(christmas.id, christmas.name, christmas.icon, christmas.madeBy, Tag.ALWAYS, 0, 0));
        open("home");
        assertNotNull("the tag has a row", page.text("Christmas"));
        assertNull("without what is hidden", Review0158Fixture.byDescription(page.pages, "Dune: Part Two"));
        picture("people-15-tag-row-on-home");
        assertEquals("the library itself is whole", films.size(), library.movies.size());
        assertEquals(films.size() - 2, UserViews.of(app, library).movies.size());
    }

    // 11 Select mode.

    @Test
    public void severalTitlesAreTickedAndTaggedAtOnce() throws Exception
    {
        open("movies");
        hold(poster("Anora"));
        page.pressText("Select titles");
        assertEquals("Select mode · 1 of 14 ticked", facts());
        page.press(poster("Not ticked, Conclave"));
        page.press(poster("Not ticked, Flow"));
        picture("people-11-select-mode");
        assertNotNull(page.text("Tag 3 titles"));
        page.press("control:select.tag");
        page.press("tags.tag:" + christmas.id);
        assertEquals(Set.copyOf(films.subList(0, 3)), Set.copyOf(people.titlesWith(christmas.id)));
        page.back();
        page.press("control:select.all");
        assertEquals("Select mode · 14 of 14 ticked", facts());
        assertNotNull(page.text("Untick all"));
        page.press("control:select.done");
        assertNull("as it was", page.find("control:select.done"));
        assertNotNull(Review0158Fixture.byDescription(page.pages, "Conclave"));
    }

    // 12 Search.

    @Test
    public void searchFindsEverythingAndSaysWhoseItIs() throws Exception
    {
        people.giveTo(films.subList(0, 1), alex.id, true);
        open("home");
        PreviewSearch search = new PreviewSearch(page.activity(), 0, null);
        page.show(search);
        PreviewSearchTestAccess.results(search, "co", List.of(library.movies.get(0).media, library.movies.get(1).media),
                                        null);
        page.settle();
        picture("people-12-search");
        assertNotNull(page.text("Alex’s, hidden from Me’s view"));
        assertEquals("only the one that is hidden", 1, page.count("hidden from"));
    }

    // 10, 16 Library Care.

    private void suggestions()
    {
        long now = System.currentTimeMillis() / 1000;
        for (int i = 0; i < library.movies.size(); i++)
        {
            Entry old = library.movies.get(i);
            Entry film = new Entry(old.media, i < 3 ? now - i * 86_400L : old.added, 0, old.genres);
            film.collection = i < 5 ? "The Lantern Collection" : null;
            film.studio = i > 7 ? "Studio Ghibli" : null;
            library.movies.set(i, film);
        }
        people.tag(films.subList(0, 3), christmas.id, true);
    }

    private FilesPage care()
    {
        page = new PeopleScreen("home", library);
        FilesPage files = new FilesPage(page.activity());
        page.show(files);
        page.tabs().select(FilesPage.LIBRARY_CARE);
        page.settle();
        return files;
    }

    @Test
    public void libraryCareListsNewTitlesNobodyHas() throws Exception
    {
        suggestions();
        care();
        page.waitFor(() -> page.text("Looking…") == null);
        assertNotNull(page.text("New titles without a user"));
        assertNotNull("three came this month", page.text("3 titles"));
        picture("people-10-library-care");
        page.focus("New titles without a user");
        page.pressText("Show them");
        assertNotNull(page.text("New titles without a user · 3 titles"));
        picture("people-10-new-titles");
        page.press(page.clickable("Conclave"));
        page.press("tags.user:" + alex.id);
        page.back();
        assertEquals(Set.of(alex.id), people.usersOf(films.get(0)));
        assertNotNull("one fewer", page.text("New titles without a user · 2 titles"));
    }

    @Test
    public void tagThemTicksTheNewOnesOnTheirPageAndDoneComesBack() throws Exception
    {
        suggestions();
        open("network");
        page.tabs().select(FilesPage.LIBRARY_CARE);
        page.waitFor(() -> page.text("Looking…") == null);
        page.focus("New titles without a user");
        page.pressText("Tag them");
        assertNotNull(page.text("Tag 3 titles"));
        assertEquals("Select mode · 3 of 3 ticked", facts());
        page.press("control:select.done");
        assertNotNull("back where it was pressed", page.text("New titles without a user"));
    }

    // More Like This and Search have the same menu.

    @Test
    public void aTitleMetElsewhereHasTheSameTagsRow() throws Exception
    {
        open("home");
        View card = poster("Conclave");
        Base film = library.movies.get(0).media;
        LibraryItemMenu.show(page.activity(), card, TitleMenu.of(page.activity(), film, List.of()));
        page.settle();
        page.pressText("Tags");
        page.press("tags.tag:" + christmas.id);
        assertEquals(Set.of(christmas.id), people.tagsOf(films.get(0)));
    }

    // A file that gets its match, and a folder with a rule.

    @Test
    public void aNewMatchKeepsWhatTheFileWasGivenAndNewVideosFollowTheirFolder()
    {
        Entry matched = library.movies.get(0);
        String before = Titles.movie(0, matched.path);
        people.giveTo(List.of(before), alex.id, true);
        people.tag(List.of(before), christmas.id, true);
        String folder = matched.path.substring(0, matched.path.lastIndexOf('/') + 1);
        people.addRule(folder, "Movies", "Backup #2", together.id, 0);
        UserViews.afterRead(app, library);
        assertEquals("both the file's own and its folder's", Set.of(alex.id, together.id),
                     people.usersOf(films.get(0)));
        assertEquals(Set.of(christmas.id), people.tagsOf(films.get(0)));
        assertEquals(Set.of(together.id), people.usersOf(films.get(5)));
    }

    // 13 Guest: the rows are there and say why not.

    @Test
    public void guestsMenuSaysWhyNot() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(StreamingRepository.ENABLED, true)
            .commit();
        assertTrue(StreamingRepository.enabled(app));
        UserSwitchAccess.now(app, people.guest().id);
        open("movies");
        for (String locked : List.of("Tags", "Select titles", "Fix match", "Remove from library", "Delete file"))
        {
            hold(poster("Conclave"));
            page.pressText(locked);
            assertNotNull(locked, page.text("Guest watches anything; changes nothing."));
            assertFalse(locked + " opens nothing", page.dialogShowing());
            page.pass(8000);
        }
        assertTrue(people.tagsOf(films.get(0)).isEmpty());
        assertFalse("no streaming for Guest", StreamingRepository.enabled(app));
    }

    @Test
    public void suggestedTagsAreAddedOneByOneOrMade() throws Exception
    {
        suggestions();
        care();
        page.waitFor(() -> page.text("Looking…") == null);
        page.press(page.clickable("Suggested tags"));
        page.settle();
        picture("people-27-suggested-tags");
        assertNotNull(page.text("same collection as 3 you tagged Christmas"));
        assertNotNull("a tag for six films by one studio", page.text("Ghibli"));
        page.focus("Ghibli");
        picture("people-16b-new-tag");
        page.press(page.clickable("Ghibli"));
        Tag made = people.tag("Ghibli");
        assertNotNull(made);
        assertEquals(6, people.titlesWith(made.id).size());
        picture("people-16c-new-tag-made");
        page.pressText("Undo");
        assertNull("Undo takes the tag back too", people.tag("Ghibli"));
        assertTrue(people.titlesWith(made.id).isEmpty());
        page.press(page.clickable(((Video) library.movies.get(3).media).getName()));
        assertTrue(people.tagsOf(films.get(3)).contains(christmas.id));
        page.press("files.row.first");
        page.waitFor(page::dialogShowing);
        picture("people-26-preview");
        page.press("suggested.choice.0");
        assertTrue("applied to every title at once", people.tagsOf(films.get(4)).contains(christmas.id));
    }

    /** #316, `suggested-tags-list/01`, `02`. */
    @Test
    public void theTagsListSuggestsAndStaysOpenForAsManyAsYouLike() throws Exception
    {
        suggestions();
        String film = films.get(9);
        library.movies.get(9).collection = "The Lantern Collection";
        Tag quiet = people.addTag("Quiet", "Star", Person.FIRST);
        open("home");
        TagsList.forAll(page.activity(), List.of(film), () -> {
        });
        String offered = "tags.suggested:studio:Studio Ghibli";
        page.waitFor(() -> page.find(offered) != null);
        assertNotNull(page.text("Suggested"));
        assertNotNull("with the reason", page.text("Same collection as 3 you tagged Christmas"));
        assertNotNull(page.text("6 Studio Ghibli films, none tagged yet"));
        assertNull("not again under Tags", page.find("tags.tag:" + christmas.id));
        page.focus("New: Ghibli");
        picture("tags-list-suggested");
        page.press(offered);
        Tag made = people.tag("Ghibli");
        assertEquals("this title only", Set.of(film), people.titlesWith(made.id));
        assertNotNull(page.text("The other 5 Studio Ghibli films are in Library Care › Suggested tags."));
        picture("tags-list-new-tag-made");
        page.pressText("Undo");
        assertNull(people.tag("Ghibli"));
        assertEquals("suggested again, the remote on it", offered, page.focused());
        page.press("tags.suggested:tag:" + christmas.id);
        assertEquals(Set.of(christmas.id), people.tagsOf(film));
        assertNull(page.find("tags.suggested:tag:" + christmas.id));
        assertEquals("the next one is where it was", offered, page.focused());
        page.press("tags.tag:" + quiet.id);
        page.press("tags.user:" + alex.id);
        assertEquals("still open, two tags and a user ticked", Set.of(christmas.id, quiet.id), people.tagsOf(film));
        assertEquals(Set.of(alex.id), people.usersOf(film));
        assertNotNull(page.row("tags.new"));
    }

    // 08 Details.

    @Test
    public void detailsShowsWhoseItIsAndItsTags() throws Exception
    {
        open("home");
        HeroPeople hero = new HeroPeople(page.activity(), () -> films.get(0));
        assertEquals("nothing to say, no line", View.GONE, hero.getVisibility());
        people.giveTo(films.subList(0, 1), alex.id, true);
        people.tag(films.subList(0, 1), christmas.id, true);
        page.show(hero);
        page.settle();
        assertEquals(View.VISIBLE, hero.getVisibility());
        assertNotNull(page.text("Alex"));
        assertNotNull(page.text("Christmas"));
        assertFalse("for reading only", hero.isFocusable() || focusable(hero));
    }

    private static boolean focusable(ViewGroup group)
    {
        for (int i = 0; i < group.getChildCount(); i++)
        {
            if (group.getChildAt(i).isFocusable())
            {
                return true;
            }
        }
        return false;
    }

    /** "We're both here" switches the user; the page behind was read as the one before (R312). */
    @Test
    public void detailsStaysUpWhenSomebodyElseIsWatchingAMomentLater()
    {
        open("home");
        library.viewer = Person.FIRST;
        MovieTags tags = new MovieTags();
        tags.setTitle("Conclave");
        tags.addGenreIfAbsent("Drama");
        PreviewMoviePage details =
            new PreviewMoviePage(page.activity(), ArrayObjectAdapter::new, action -> {
            });
        details.bind((Movie) library.movies.get(0).media);
        details.setTags(tags, null, null);
        details.setSnapshot(library);
        assertNotNull("another drama", Review0158Fixture.byDescription(details, "The Zone of Interest"));
        UserSwitchAccess.now(app, alex.id);
        details.setSnapshot(library);
        assertNull(Review0158Fixture.byDescription(details, "The Zone of Interest"));
    }

    // 14 Watch without Alex?

    /** #307 (owner, 25 Dec): 49 px over the heading's words, 29 under the buttons. */
    private void sameRoomAboveAndBelow()
    {
        android.widget.TextView heading = (android.widget.TextView) page.text("Watch without Alex?");
        ViewGroup panel = (ViewGroup) heading.getParent();
        android.graphics.Rect capital = new android.graphics.Rect();
        heading.getPaint().getTextBounds("W", 0, 1, capital);
        int above = heading.getTop() + heading.getBaseline() + capital.top;
        View buttons = panel.getChildAt(panel.getChildCount() - 1);
        int below = panel.getHeight() - buttons.getBottom();
        assertEquals("as much room above as below", below, above, 2);
    }

    @Test
    public void aGroupsFilmStartedAloneAsksFirst() throws Exception
    {
        people.giveTo(films.subList(0, 1), together.id, true);
        open("home");
        Video film = (Video) library.movies.get(0).media;
        AtomicInteger played = new AtomicInteger();
        assertTrue(WatchWithout.asked(page.activity(), film, played::incrementAndGet));
        page.waitFor(page::dialogShowing);
        picture("people-14-watch-without");
        assertEquals("waiting has the remote", "watch.wait", page.focused());
        assertNotNull(page.text("Alex hasn’t seen Conclave yet."));
        sameRoomAboveAndBelow();
        page.press("watch.wait");
        assertEquals("nothing plays", 0, played.get());
        assertTrue(WatchWithout.asked(page.activity(), film, played::incrementAndGet));
        page.waitFor(page::dialogShowing);
        page.press("watch.now");
        assertEquals(1, played.get());
        assertEquals("still Me", Person.FIRST, Viewer.id(app));
        assertTrue(WatchWithout.asked(page.activity(), film, played::incrementAndGet));
        page.waitFor(page::dialogShowing);
        page.press("watch.together");
        page.waitFor(() -> played.get() == 2);
        assertEquals("it counts for them both", together.id, Viewer.id(app));
    }

    @Test
    public void nothingIsAskedOfAnybodyElse()
    {
        open("home");
        Runnable play = () -> {
        };
        Video film = (Video) library.movies.get(0).media;
        assertFalse("nobody's", WatchWithout.asked(page.activity(), film, play));
        people.giveTo(films.subList(0, 1), alex.id, true);
        assertFalse("Alex's alone", WatchWithout.asked(page.activity(), film, play));
        people.giveTo(films.subList(0, 1), together.id, true);
        people.giveTo(films.subList(0, 1), Person.FIRST, true);
        assertFalse("mine as well", WatchWithout.asked(page.activity(), film, play));
        people.giveTo(films.subList(0, 1), Person.FIRST, false);
        UserSwitchAccess.now(app, people.guest().id);
        assertFalse("Guest", WatchWithout.asked(page.activity(), film, play));
        UserSwitchAccess.now(app, together.id);
        assertFalse("the group itself", WatchWithout.asked(page.activity(), film, play));
        assertNotNull(Titles.of(library.movies.get(0)));
    }
}
