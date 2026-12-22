package com.archos.mediacenter.video.leanback.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.people.FolderRule;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.UserSwitchAccess;
import com.archos.mediacenter.video.people.Viewer;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.util.List;
import java.util.Set;

/**
 * Users and tags on the screen (USERS_TAGS.md › Screens): every row pressed and where it leads, on the real Home, with
 * a picture of each to lay beside its mock-up.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class UsersAndTagsScreensTest
{
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();
    private Application app;
    private PeopleScreen page;
    private People people;
    private Person alex;
    private Person together;
    private Tag christmas;
    private Tag classics;
    private List<String> films;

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
        classics = people.addTag("Classics", "Film reel", alex.id);
        page = new PeopleScreen("home");
        films = page.films();
        people.giveTo(films.subList(0, 3), alex.id, true);
        people.giveTo(films.subList(3, 5), together.id, true);
        people.tag(films.subList(0, 6), christmas.id, true);
        people.change(new Tag(christmas.id, christmas.name, christmas.icon, christmas.madeBy, Tag.SEASON, 1201, 106));
        page.settle();
    }

    @After
    public void close() throws Exception
    {
        page.close();
    }

    private void picture(String name) throws Exception
    {
        page.picture(name);
    }

    private View row(String tag)
    {
        return page.row(tag);
    }

    private void press(String tag)
    {
        page.press(tag);
    }

    private String words(String row, String part)
    {
        return ((TextView) row(row).findViewWithTag(part)).getText().toString();
    }

    private void editor()
    {
        page.pressIcon();
        press("people.edit");
    }

    // 01 The user switcher.

    @Test
    public void theIconOpensEveryoneWithATickOnWhoIsWatching() throws Exception
    {
        View icon = page.icon();
        assertEquals("Watching as Me", icon.getContentDescription().toString());
        page.pressIcon();
        assertEquals("the remote is on Me", "people.watch:1", page.focused());
        assertEquals("Default user on this device", words("people.watch:1", "second"));
        assertEquals("Alex and Me", words("people.watch:" + together.id, "second"));
        assertEquals("Watches anything; changes nothing", words("people.watch:" + people.guest().id, "second"));
        picture("people-01-user-switcher");
        press("people.watch:" + alex.id);
        page.waitFor(() -> "Watching as Alex".contentEquals(page.icon().getContentDescription()));
        assertEquals(alex.id, Viewer.id(app));
        assertFalse("the menu closes", ShadowDialog.getLatestDialog().isShowing());
    }

    // 02, 23 Edit users and tags.

    @Test
    public void everybodyAndEveryTagIsInOnePanel() throws Exception
    {
        editor();
        picture("people-23-edit-users-and-tags");
        assertTrue(words("people.user:1", "second").startsWith("Default user on this device"));
        assertEquals("Alex and Me", words("people.user:" + together.id, "second").split(" · ")[0]);
        assertNotNull(row("people.add.user"));
        assertNotNull(row("people.add.group"));
        assertNotNull(row("people.add.tag"));
        press("people.default");
        assertEquals("people.default:1", page.focused());
        picture("people-02-default-user");
        press("people.default:" + alex.id);
        assertEquals(alex.id, Viewer.first(app).id);
        assertEquals("back on the row", "people.default", page.focused());
        assertEquals("nobody is switched by it", Person.FIRST, Viewer.id(app));
    }

    // 03, 19 Edit a user.

    @Test
    public void aUsersNameIconFoldersAndTrakt() throws Exception
    {
        editor();
        press("people.user:" + alex.id);
        picture("people-03-edit-a-user");
        assertEquals("Not connected", page.value("people.trakt"));
        press("people.icon");
        picture("people-17-icon-picker");
        page.pressDescribed("Crown");
        assertEquals("Crown", people.user(alex.id).icon);
        assertEquals("the picker closes on Icon", "people.icon", page.focused());
        press("people.folders");
        picture("people-20-folders-list");
        assertEquals("people.rule.add", page.focused());
        page.back();
        page.back();
        assertEquals("Back is the list, on Alex", "people.user:" + alex.id, page.focused());
    }

    @Test
    public void guestCanBeClearedButNotDeleted() throws Exception
    {
        editor();
        press("people.user:" + people.guest().id);
        picture("people-03g-edit-guest");
        assertNull("no Trakt for Guest", page.find("people.trakt"));
        assertNull(page.find("people.delete"));
        press("people.clear");
        picture("people-03g-guest-cleared");
        assertNotNull("done at once, with Undo", page.text("Guest cleared"));
    }

    // 04 Delete a user.

    @Test
    public void deletingAlexAsksWhereEverythingGoes() throws Exception
    {
        Viewer.setFirst(app, alex.id);
        editor();
        press("people.user:" + alex.id);
        press("people.delete");
        picture("people-04-delete-a-user");
        assertEquals("the safe choice has the remote", "people.delete.choice.0", page.focused());
        assertNotNull(page.text("Alex’s progress goes."));
        assertNotNull("Together would be one person", page.text("a group needs two people"));
        press("people.delete.choice.0");
        assertNotNull(people.user(alex.id));
        press("people.delete");
        press("people.delete.choice.1");
        assertNull(people.user(alex.id));
        assertNull("the group of two goes too", people.user(together.id));
        assertEquals("this device opens as somebody who is there", Person.FIRST, Viewer.first(app).id);
        assertEquals("a tag Alex made stays unless told", 2, people.tags().size());
        assertNull(page.find("people.user:" + alex.id));
    }

    // 24, 25 Groups.

    @Test
    public void aGroupsMembersAreTickedAtOnceAndNeverFewerThanTwo() throws Exception
    {
        Person jo = people.addPerson("Jo", "Flower");
        editor();
        press("people.user:" + together.id);
        press("people.members");
        picture("people-24-edit-a-group");
        press("people.member:" + jo.id);
        assertEquals(Set.of(alex.id, Person.FIRST, jo.id), people.user(together.id).members);
        press("people.member:" + jo.id);
        press("people.member:" + alex.id);
        assertEquals("two is the least", Set.of(alex.id, Person.FIRST), people.user(together.id).members);
        press("people.member:" + people.guest().id);
        assertEquals("Guest can't be in a group", 2, people.user(together.id).members.size());
        page.back();
        assertEquals("people.members", page.focused());
        press("people.delete");
        picture("people-24-delete-a-group");
        page.pressText("Delete Together");
        assertNull(people.user(together.id));
        assertEquals("its titles go back to them both", Set.of(alex.id, Person.FIRST), people.usersOf(films.get(3)));
    }

    @Test
    public void someoneNewIsNamedFirstThenPutInGroups() throws Exception
    {
        editor();
        press("people.add.user");
        assertTrue("the keyboard is open for the name", page.keyboard() != null);
        picture("people-25-add-a-user-name");
        page.type("Jo");
        Person jo = people.people().get(2);
        assertEquals("Jo", jo.name);
        press("people.groups");
        picture("people-25-also-in");
        press("people.group:" + together.id);
        assertTrue(people.user(together.id).members.contains(jo.id));
    }

    @Test
    public void withoutANameNobodyIsMade() throws Exception
    {
        int before = people.users().size();
        editor();
        press("people.add.user");
        page.type("");
        assertEquals(before, people.users().size());
        page.back();
        press("people.add.group");
        page.type("");
        assertEquals("nor a group", before, people.users().size());
    }

    // 15 Edit a tag.

    @Test
    public void aTagsRowOnHomeAndItsSeason() throws Exception
    {
        editor();
        press("people.tag:" + christmas.id);
        picture("people-15-edit-a-tag");
        assertEquals("1 Dec", page.value("people.from"));
        assertEquals("6 Jan", page.value("people.until"));
        press("people.from");
        picture("people-15-from-day");
        page.back();
        page.key("people.home", KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(Tag.ALWAYS, people.tag(christmas.id).home);
        assertFalse("no days for a row that is always there", row("people.from").isShown());
        press("people.delete");
        picture("people-15-delete-a-tag");
        page.back();
        assertEquals("Back keeps it, on the row it was asked from", "people.delete", page.focused());
        press("people.delete");
        page.pressText("Keep Christmas");
        assertEquals("people.delete", page.focused());
        press("people.delete");
        page.pressText("Delete Christmas");
        assertNull(people.tag(christmas.id));
        assertTrue("no title is lost", people.tagsOf(films.get(0)).isEmpty());
    }

    // 06, 07 The Tags list.

    @Test
    public void theTagsListTicksAtOnceAndMakesATagInside() throws Exception
    {
        String film = films.get(8);
        TagsList.forAll(page.activity(), List.of(film), () -> {
        });
        page.settle();
        picture("people-06-tags-list");
        press("tags.user:" + alex.id);
        assertEquals("no Save", Set.of(alex.id), people.usersOf(film));
        press("tags.tag:" + classics.id);
        press("tags.user:" + alex.id);
        assertTrue(people.usersOf(film).isEmpty());
        assertEquals(Set.of(classics.id), people.tagsOf(film));
        press("tags.new");
        assertTrue(page.keyboard() != null);
        picture("people-07-new-tag");
        page.type("Rainy days");
        Tag made = people.tag("Rainy days");
        assertNotNull(made);
        assertEquals("made and ticked", Set.of(classics.id, made.id), people.tagsOf(film));
        assertEquals("the list stays, on it", "tags.tag:" + made.id, page.focused());
    }

    @Test
    public void aTagMadeInTheListIsNoLongerThanOneMadeInSettings() throws Exception
    {
        String film = films.get(8);
        TagsList.forAll(page.activity(), List.of(film), () -> {
        });
        page.settle();
        press("tags.new");
        page.type("Rainy days with the whole family and both dogs");
        assertNotNull(people.tags().toString(), people.tag("Rainy days with the whole fami"));
        press("tags.new");
        page.type("Twenty-nine letters and a box\uD83C\uDF84");
        assertNotNull("never half of a picture", people.tag("Twenty-nine letters and a box"));
    }

    @Test
    public void forSeveralTitlesTheListSaysHowMany() throws Exception
    {
        List<String> eight = films.subList(0, 8);
        TagsList.forAll(page.activity(), eight, () -> {
        });
        page.settle();
        assertEquals("3 of 8", words("tags.user:" + alex.id, "second"));
        press("tags.user:" + alex.id);
        eight.forEach(film -> assertTrue(people.usersOf(film).contains(alex.id)));
        press("tags.user:" + alex.id);
        eight.forEach(film -> assertFalse(people.usersOf(film).contains(alex.id)));
    }

    // 19 to 22 Folder rules.

    /** The library's files in folders that are really there: three of Garden Wars, one film elsewhere. */
    private File drive() throws Exception
    {
        File drive = new File(folder.getRoot(), "Media Drive");
        for (String name : List.of("TV Shows/Garden Wars", "TV Shows/Harbour Lights", "Movies"))
        {
            assertTrue(new File(drive, name).mkdirs());
        }
        for (int i = 0; i < 4; i++)
        {
            String in = i < 3 ? "TV Shows/Garden Wars/" : "Movies/";
            page.library.technical.get(8 + i).path = new File(drive, in + "Part " + i + ".mkv").getPath();
        }
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putStringSet(BrowserSelection.ROOTS, Set.of(new File(drive, "TV Shows").toURI().toString(),
                                                         new File(drive, "Movies").toURI().toString())).commit();
        return drive;
    }

    @Test
    public void aFoldersVideosBecomeAlexsAtOnceAndUndoTakesThemBack() throws Exception
    {
        drive();
        editor();
        press("people.user:" + alex.id);
        assertEquals("None", page.value("people.folders"));
        press("people.folders");
        assertNotNull(page.text("No folders yet."));
        press("people.rule.add");
        page.waitFor(() -> page.text("Use this folder") != null);
        assertNotNull(page.text("Choose a folder for Alex"));
        picture("people-21-choose-a-folder");
        page.focus("› TV Shows");
        page.pressText("Open");
        page.waitFor(() -> page.text("Harbour Lights") != null);
        assertNotNull("what the library has in it", page.text("3 videos"));
        assertNotNull("nothing in this one", page.text("Nothing from here in your library yet"));
        page.focus("Garden Wars");
        picture("people-21-inside");
        page.pressText("Use this folder");
        List<String> three = films.subList(8, 11);
        three.forEach(film -> assertEquals(Set.of(alex.id), people.usersOf(film)));
        assertTrue("only what is in it", people.usersOf(films.get(11)).isEmpty());
        assertEquals(1, people.rulesOf(alex.id, 0).size());
        assertNotNull(page.text("Garden Wars added · 3 videos now Alex’s"));
        assertEquals("the notice has the remote", "undo.notice.understood", page.focused());
        picture("people-22-folder-added");
        page.pressText("Undo");
        three.forEach(film -> assertTrue(people.usersOf(film).isEmpty()));
        assertTrue(people.rulesOf(alex.id, 0).isEmpty());
        assertEquals("the list again, without it", "people.rule.add", page.focused());
        assertNotNull(page.text("No folders yet."));
        page.back();
        assertEquals("and the panel under it", "None", page.value("people.folders"));
        page.back();
        assertEquals("one panel, not two", "people.user:" + alex.id, page.focused());
    }

    @Test
    public void takingAFolderOffUntagsNothing() throws Exception
    {
        File drive = drive();
        String garden = new File(drive, "TV Shows/Garden Wars").getPath() + "/";
        FolderRule rule = people.addRule(garden, "Garden Wars", "Media Drive › TV Shows", 0, christmas.id);
        people.applyRule(rule, films.subList(8, 11));
        editor();
        press("people.tag:" + christmas.id);
        press("people.folders");
        assertNotNull(page.text("Media Drive › TV Shows · 3 videos"));
        row("people.rule:" + rule.id).requestFocus();
        page.pressText("Remove");
        assertTrue(people.rulesOf(0, christmas.id).isEmpty());
        assertTrue(people.tagsOf(films.get(8)).contains(christmas.id));
        assertNotNull(page.text("No folders yet."));
    }

    // 13 Guest.

    @Test
    public void guestGetsTheNoticeInsteadOfFilesAndSettings() throws Exception
    {
        UserSwitchAccess.now(app, people.guest().id);
        page.settle();
        for (String locked : List.of("network", "settings"))
        {
            page.press("semantic:topnav." + locked);
            assertNotNull(locked, page.text("Files and Settings aren’t available to Guest."));
            assertNotNull("Home stays", page.text("Continue Watching"));
            page.pass(8000);
        }
    }

    @Test
    public void guestIsToldAndNothingChanges() throws Exception
    {
        UserSwitchAccess.now(app, people.guest().id);
        page.settle();
        page.pressIcon();
        press("people.edit");
        assertFalse("nothing opens", page.dialogShowing());
        assertNotNull(page.text("You’re watching as Guest"));
        picture("people-13-guest-notice");
        assertTrue(GuestNotice.locks(page.activity()));
        page.pass(8000);
        assertNull("it goes by itself", page.text("You’re watching as Guest"));
    }
}
