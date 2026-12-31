package com.archos.mediacenter.video.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Who there is, whose a title is and what is tagged (USERS_TAGS.md › How it behaves), one test per rule. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class PeopleTest
{
    private static final String SALT = "tmdb:movie:42";
    private static final String LIGHTS = "tmdb:tv:500";
    private static final String TIDE = "tmdb:movie:77";

    private Application app;
    private People people;
    private Person me;
    private Person alex;

    @Before
    public void meAndAlex()
    {
        app = RuntimeEnvironment.getApplication();
        People.reread();
        people = People.of(app);
        me = people.user(Person.FIRST);
        alex = people.addPerson("Alex", "Rocket");
    }

    private static List<String> names(Collection<Person> users)
    {
        List<String> names = new ArrayList<>();
        users.forEach(user -> names.add(user.name));
        return names;
    }

    /** What is there after the app starts again. */
    private People again()
    {
        People.reread();
        return People.of(app);
    }

    @Test
    public void supernovaStartsWithMeAndGuest()
    {
        people.delete(alex.id, 0, Set.of());
        assertEquals(List.of("Me", "Guest"), names(again().users()));
        assertFalse("one person needs nobody told apart", again().several());
    }

    /** R322: with no room left on the device, the next tick closed the app. */
    @Test
    public void onAFullDeviceAChangeLastsUntilTheAppCloses()
    {
        Tag rain = people.addTag("Rainy days", "", me.id);
        room(1);
        String longest = "Sam ".repeat(5_000).trim();
        Person sam = people.addPerson(longest, "Rocket");
        assertNotEquals("a number of their own", alex.id, sam.id);
        assertSame(sam, people.user(sam.id));
        Tag wet = people.addTag("Wet ".repeat(5_000), "", me.id);
        assertNotEquals(rain.id, wet.id);
        people.tag(List.of(SALT), wet.id, true);
        assertEquals(Set.of(wet.id), people.tagsOf(SALT));
        room(1 << 30);
        assertNull("it couldn't be kept", again().user(sam.id));
        assertEquals("and nothing else is lost", "Alex", again().user(alex.id).name);
    }

    /** How many pages the database may grow to; the one connection that writes has to be asked. */
    private void room(int pages)
    {
        SQLiteDatabase db = PeopleStore.of(app);
        db.beginTransaction();
        try (Cursor set = db.rawQuery("PRAGMA max_page_count=" + pages, null))
        {
            assertTrue(set.moveToFirst());
            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
    }

    @Test
    public void eachUserSeesTheirOwnTitlesAndUntaggedOnes()
    {
        assertTrue("a new title is everyone's", people.sees(me, SALT) && people.sees(alex, SALT));
        people.giveTo(Set.of(SALT), alex.id, true);
        assertTrue(people.sees(alex, SALT));
        assertFalse("once it is Alex's it leaves Me's view", people.sees(me, SALT));
        assertTrue("Guest sees everything", people.sees(people.guest(), SALT));
        people.giveTo(Set.of(SALT), me.id, true);
        assertTrue("a title can have several users", people.sees(me, SALT) && people.sees(alex, SALT));
        assertEquals(Set.of(me.id, alex.id), again().usersOf(SALT));
    }

    @Test
    public void aGroupSeesItsOwnTitlesAndUntaggedOnes()
    {
        Person together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, me.id));
        people.giveTo(Set.of(SALT), alex.id, true);
        people.giveTo(Set.of(TIDE), together.id, true);
        assertFalse("not its members' own", people.sees(together, SALT));
        assertTrue(people.sees(together, TIDE));
        assertTrue(people.sees(together, LIGHTS));
        assertFalse("and its titles aren't one member's alone", people.sees(me, TIDE));
        assertEquals("Alex and Me", people.membersOf(together));
        assertEquals("counts for every member", Set.of(alex.id, me.id), ViewRules.countsFor(together));
        assertTrue("one person's counts for nobody else", ViewRules.countsFor(alex).isEmpty());
    }

    @Test
    public void aGroupNeedsTwoPeopleAndNeverGuest()
    {
        assertThrows(IllegalArgumentException.class,
                     () -> people.addGroup("Alone", Person.GROUP_ICON, List.of(alex.id)));
        assertFalse(people.mayBeGroup(List.of(alex.id, people.guest().id)));
        Person together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, me.id));
        assertFalse("unticking below two is refused", people.setMembers(together.id, List.of(alex.id)));
        assertEquals(Set.of(alex.id, me.id), again().user(together.id).members);
        Person jo = People.of(app).addPerson("Jo", "Flower");
        assertTrue(People.of(app).setMembers(together.id, List.of(alex.id, me.id, jo.id)));
        assertEquals("Alex, Jo and Me", again().membersOf(People.of(app).user(together.id)));
        assertEquals("a person can be in several groups", 1, People.of(app).groupsOf(jo.id).size());
    }

    @Test
    public void deletingAGroupGivesItsTitlesToAllItsMembers()
    {
        Person together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, me.id));
        people.giveTo(Set.of(SALT), together.id, true);
        assertEquals(List.of("Together"), names(people.delete(together.id, 0, Set.of())));
        assertEquals(Set.of(alex.id, me.id), again().usersOf(SALT));
        assertEquals("nobody else goes", List.of("Me", "Alex", "Guest"), names(again().users()));
    }

    @Test
    public void deletingAPersonTakesTheirGroupOfTwoAndMovesTheTitles()
    {
        Person together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, me.id));
        Person jo = people.addPerson("Jo", "Flower");
        Person three = people.addGroup("Film night", Person.GROUP_ICON, List.of(alex.id, me.id, jo.id));
        people.giveTo(Set.of(SALT), alex.id, true);
        people.giveTo(Set.of(TIDE), together.id, true);
        Tag hers = people.addTag("Loud ones", "Star", alex.id);
        Tag kept = people.addTag("Classics", "Film reel", alex.id);
        people.tag(Set.of(SALT), hers.id, true);
        people.tag(Set.of(SALT), kept.id, true);
        assertEquals(List.of("Alex", "Together"), names(people.delete(alex.id, me.id, Set.of(hers.id))));
        People after = again();
        assertEquals("Alex's go where they were told", Set.of(me.id), after.usersOf(SALT));
        assertEquals("the group's too", Set.of(me.id), after.usersOf(TIDE));
        assertEquals("a group of three carries on as two", Set.of(me.id, jo.id), after.user(three.id).members);
        assertEquals("a tag marked Delete goes, the other stays", Set.of(kept.id), after.tagsOf(SALT));
        assertNull(after.tag(hers.id));
    }

    @Test
    public void theLastPersonAndGuestStay()
    {
        people.giveTo(Set.of(SALT), alex.id, true);
        people.delete(alex.id, 0, Set.of());
        assertTrue("left untagged, it is everyone's again", again().usersOf(SALT).isEmpty());
        assertTrue(People.of(app).delete(me.id, 0, Set.of()).isEmpty());
        assertTrue(People.of(app).delete(People.of(app).guest().id, 0, Set.of()).isEmpty());
        assertEquals(List.of("Me", "Guest"), names(again().users()));
    }

    @Test
    public void aDeletedUsersNumberIsNeverUsedAgain()
    {
        people.delete(alex.id, 0, Set.of());
        Person next = again().addPerson("Sam", "Dog");
        assertNotEquals("what Alex watched can't become Sam's", alex.id, next.id);
    }

    /** Check 14: what was skipped, filtered or shown on Android's Home for a deleted tag became the next tag's. */
    @Test
    public void aDeletedTagsNumberIsNeverUsedAgain()
    {
        Tag rain = people.addTag("Rainy days", "", me.id);
        people.skip(SALT, "tag:" + rain.id, true);
        people.deleteTag(rain.id);
        Tag snow = again().addTag("Snowy days", "", me.id);
        assertNotEquals(rain.id, snow.id);
        assertFalse("nobody said no to this one", People.of(app).skipped(SALT, "tag:" + snow.id));
        People.of(app).delete(alex.id, 0, Set.of(snow.id));
        assertNotEquals("gone with who made it", snow.id, again().addTag("Fog", "", me.id).id);
    }

    /** Check 14: Undo of a suggested tag deleted the tag of that name made by hand in the meantime. */
    @Test
    public void undoingASuggestedTagLeavesOneMadeByHand()
    {
        Tag heist = people.addTag("Heist", "", me.id);
        people.tag(List.of(SALT), heist.id, true);
        people.make("Heist", "Crime", me.id, List.of(SALT, TIDE)).run();
        assertEquals("still there, and on the title it was on", Set.of(heist.id), again().tagsOf(SALT));
        assertTrue("not on the one it was suggested for", People.of(app).tagsOf(TIDE).isEmpty());
        people = People.of(app);
        Runnable undo = people.make("Ghibli", "Film reel", me.id, List.of(TIDE));
        assertEquals(Set.of(people.tag("Ghibli").id), people.tagsOf(TIDE));
        undo.run();
        assertNull("a tag only the suggestion made goes with it", again().tag("Ghibli"));
    }

    @Test
    public void namesStayApartWithoutAsking()
    {
        assertEquals("Alex 2", people.addPerson("alex", "Cat").name.replace("alex", "Alex"));
        people.rename(alex.id, "Alex");
        assertEquals("their own name is no clash", "Alex", people.user(alex.id).name);
        people.rename(alex.id, "Me");
        assertEquals("Me 2", again().user(alex.id).name);
    }

    @Test
    public void aTagOfTheSameNameIsThatTag()
    {
        Tag classics = people.addTag("Classics", "Film reel", me.id);
        assertSame(classics, people.addTag(" classics ", "Star", alex.id));
        assertEquals(1, again().tags().size());
        assertEquals("who made it is recorded", me.id, again().tag("Classics").madeBy);
    }

    @Test
    public void deletingATagLeavesItsTitles()
    {
        Tag classics = people.addTag("Classics", "Film reel", me.id);
        people.tag(Set.of(SALT, TIDE), classics.id, true);
        people.giveTo(Set.of(SALT), alex.id, true);
        assertEquals(2, people.titlesWith(classics.id).size());
        people.deleteTag(classics.id);
        assertTrue(again().tagsOf(SALT).isEmpty());
        assertEquals(Set.of(alex.id), again().usersOf(SALT));
    }

    @Test
    public void aSeasonMayRunOverNewYear()
    {
        Tag christmas = new Tag(1, "Christmas", "Christmas tree", 1, Tag.SEASON, 1201, 106);
        assertTrue(christmas.onHome(1201) && christmas.onHome(1231) && christmas.onHome(101)
                   && christmas.onHome(106));
        assertFalse(christmas.onHome(107) || christmas.onHome(1130));
        Tag autumn = new Tag(2, "Autumn", "Sun", 1, Tag.SEASON, 901, 1130);
        assertTrue(autumn.onHome(901) && autumn.onHome(1130));
        assertFalse(autumn.onHome(831) || autumn.onHome(1201));
        assertFalse(new Tag(3, "Off", "Sun", 1, Tag.OFF, 101, 1231).onHome(601));
        assertTrue(new Tag(4, "Always", "Sun", 1, Tag.ALWAYS, 101, 102).onHome(601));
    }

    @Test
    public void undoPutsTitlesBackAsTheyWere()
    {
        Tag classics = people.addTag("Classics", "Film reel", me.id);
        people.tag(Set.of(SALT), classics.id, true);
        People.Kept kept = people.keep(Set.of(SALT, TIDE));
        people.giveTo(Set.of(SALT, TIDE), alex.id, true);
        people.tag(Set.of(SALT), classics.id, false);
        people.putBack(kept);
        assertEquals(Set.of(classics.id), again().tagsOf(SALT));
        assertTrue(again().usersOf(SALT).isEmpty() && again().usersOf(TIDE).isEmpty());
    }

    @Test
    public void undoAfterTheTagHasGoneBringsNothingImpossibleBack()
    {
        Tag classics = people.addTag("Classics", "Film reel", me.id);
        people.tag(Set.of(SALT), classics.id, true);
        People.Kept kept = people.keep(Set.of(SALT));
        people.deleteTag(classics.id);
        people.putBack(kept);
        assertTrue(again().tagsOf(SALT).isEmpty());
    }

    @Test
    public void aFolderRuleGivesEachTitleOnceAndStopsWithoutUntagging()
    {
        FolderRule rule = people.addRule("smb://nas/children", "children", "NAS", alex.id, 0);
        assertSame("the same folder twice is one rule", rule,
                   people.addRule("smb://nas/children/", "children", "NAS", alex.id, 0));
        assertEquals(Set.of(SALT, TIDE), people.applyRule(rule, List.of(SALT, TIDE)));
        people.giveTo(Set.of(SALT), alex.id, false);
        assertTrue("taken off by hand, it stays off", people.applyRule(rule, List.of(SALT, TIDE)).isEmpty());
        assertTrue(again().applyRule(rule, List.of(SALT, TIDE)).isEmpty());
        assertEquals("a new video there is Alex's", Set.of(LIGHTS),
                     People.of(app).applyRule(rule, List.of(SALT, TIDE, LIGHTS)));
        People.of(app).removeRule(rule.id);
        assertTrue(again().rules().isEmpty());
        assertEquals("titles keep what they have", Set.of(TIDE, LIGHTS), again().titlesOf(alex.id));
    }

    @Test
    public void aTitleInTwoRuledFoldersGetsBoth()
    {
        Tag christmas = people.addTag("Christmas", "Christmas tree", me.id);
        people.applyRule(people.addRule("smb://nas/children/", "children", "NAS", alex.id, 0), List.of(SALT));
        people.applyRule(people.addRule("smb://nas/children/", "children", "NAS", 0, christmas.id), List.of(SALT));
        assertEquals(Set.of(alex.id), again().usersOf(SALT));
        assertEquals(Set.of(christmas.id), again().tagsOf(SALT));
    }

    @Test
    public void aRulesUserOrTagGoingTakesTheRule()
    {
        Tag christmas = people.addTag("Christmas", "Christmas tree", me.id);
        people.addRule("smb://nas/a/", "a", "NAS", alex.id, 0);
        people.addRule("smb://nas/b/", "b", "NAS", 0, christmas.id);
        people.delete(alex.id, 0, Set.of());
        people.deleteTag(christmas.id);
        assertTrue(people.rules().isEmpty());
        assertTrue(again().rules().isEmpty());
    }

    @Test
    public void aSkippedSuggestionStaysSkipped()
    {
        people.skip(SALT, "tag:4", true);
        assertTrue(again().skipped(SALT, "tag:4"));
        assertFalse("for that title and that tag only", again().skipped(TIDE, "tag:4") || again().skipped(SALT, "tag:5"));
        People.of(app).skip(SALT, "tag:4", false);
        assertFalse(again().skipped(SALT, "tag:4"));
    }

    @Test
    public void aFixedMatchTakesItsUsersAndTagsAlong()
    {
        Tag classics = people.addTag("Classics", "Film reel", me.id);
        people.giveTo(Set.of(SALT), alex.id, true);
        people.tag(Set.of(SALT), classics.id, true);
        people.giveTo(Set.of(TIDE), me.id, true);
        people.renamed(SALT, TIDE, false);
        assertEquals(Set.of(alex.id, me.id), again().usersOf(TIDE));
        assertEquals(Set.of(classics.id), again().tagsOf(TIDE));
        People.of(app).moved(Map.of(TIDE, LIGHTS));
        assertFalse("a file now matched leaves nothing under its old name", again().has(TIDE));
        assertEquals(Set.of(alex.id, me.id), again().usersOf(LIGHTS));
    }

    @Test
    public void whoWatchedEachPlayIsKeptFromTheStart()
    {
        people.played(alex.id, SALT, 1_790_000_000L, true);
        people.played(me.id, SALT, 1_790_000_100L, false);
        people.played(alex.id, TIDE, 1_790_000_200L, false);
        assertEquals(Set.of(alex.id, me.id), again().whoWatched().get(SALT));
        assertEquals(Set.of(alex.id), again().whoWatched().get(TIDE));
    }

    private static List<String> aThousand()
    {
        List<String> many = new ArrayList<>();
        for (int n = 0; n < 1000; n++)
        {
            many.add("tmdb:movie:" + (1000 + n));
        }
        return many;
    }

    @Test
    public void aThousandTitlesAreOneChange()
    {
        int before = people.version();
        people.giveTo(aThousand(), alex.id, true);
        assertEquals("pages are told once", before + 1, people.version());
        assertEquals(1000, again().titlesOf(alex.id).size());
    }

    @Test
    public void aUserWithAThousandTitlesGoesInOneChange()
    {
        Person jo = people.addPerson("Jo", "Flower");
        Person pair = people.addGroup("Pair", Person.GROUP_ICON, List.of(alex.id, jo.id));
        Person all = people.addGroup("Everyone", Person.GROUP_ICON, List.of(alex.id, jo.id, me.id));
        Tag theirs = people.addTag("Space", "Rocket", alex.id);
        people.giveTo(aThousand(), alex.id, true);
        people.giveTo(Set.of(SALT, TIDE), pair.id, true);
        people.giveTo(Set.of(TIDE), jo.id, true);
        people.tag(Set.of(SALT), theirs.id, true);
        int before = people.version();
        assertEquals(List.of("Alex", "Pair"), names(people.delete(alex.id, me.id, Set.of(theirs.id))));
        assertEquals("all of it, or none", before + 1, people.version());
        for (People now : List.of(people, again()))
        {
            assertEquals(1002, now.titlesOf(me.id).size());
            assertEquals(Set.of(jo.id, me.id), now.usersOf(TIDE));
            assertTrue(now.titlesOf(alex.id).isEmpty() && now.titlesOf(pair.id).isEmpty());
            assertEquals(Set.of(jo.id, me.id), now.user(all.id).members);
            assertNull(now.tag(theirs.id));
            assertTrue(now.tagsOf(SALT).isEmpty());
        }
    }

    @Test
    public void everythingAScanMatchedIsOneChange()
    {
        Map<String, String> matched = new HashMap<>();
        List<String> files = new ArrayList<>();
        for (int n = 0; n < 200; n++)
        {
            files.add("file:" + n);
            matched.put("file:" + n, "tmdb:movie:" + n);
        }
        people.giveTo(files, alex.id, true);
        int before = people.version();
        people.moved(matched);
        assertEquals(before + 1, people.version());
        assertEquals(200, again().titlesOf(alex.id).size());
        assertFalse(People.of(app).anyUnmatched());
    }

    @Test
    public void aRuleRemovedWhileTheLibraryIsReadGivesNothing()
    {
        FolderRule rule = people.addRule("smb://nas/children/", "children", "NAS", alex.id, 0);
        people.removeRule(rule.id);
        assertTrue(people.applyRule(rule, List.of(SALT)).isEmpty());
        assertTrue(again().usersOf(SALT).isEmpty());

        Tag christmas = People.of(app).addTag("Christmas", "Christmas tree", me.id);
        FolderRule tagging = People.of(app).addRule("smb://nas/b/", "b", "NAS", 0, christmas.id);
        People.of(app).deleteTag(christmas.id);
        assertTrue(People.of(app).applyRule(tagging, List.of(SALT)).isEmpty());
        assertTrue(again().tagsOf(SALT).isEmpty());
    }

    @Test
    public void aNumberNeverStandsForTwoStates()
    {
        int before = people.version();
        assertTrue("what was made before a restore is made again", again().version() > before);
    }

    @Test
    public void theFileStaysOpenBetweenChanges()
    {
        SQLiteDatabase first = PeopleStore.of(app);
        people.giveTo(Set.of(SALT), alex.id, true);
        assertSame(first, PeopleStore.of(app));
        assertTrue(first.isWriteAheadLoggingEnabled());
    }

    /** R343: Home asks who is watching as it is drawn; by then they have been read on another thread. */
    @Test
    public void readWhileSupernovaStarts() throws Exception
    {
        People.reread();
        People.readAhead(app).join(10_000);
        People read = ReflectionHelpers.getStaticField(People.class, "shared");
        assertNotNull("read before anybody asks", read);
        assertSame(read, People.of(app));
        assertEquals("Alex", read.user(alex.id).name);
    }

    /** R343: a device too full to open the file still opens Supernova; everybody is there the next time. */
    @Test
    public void aFileThatCannotBeOpenedLeavesMe() throws Exception
    {
        PeopleStore.of(app).close();
        File kept = app.getDatabasePath(PeopleStore.DATABASE);
        File aside = new File(kept.getParentFile(), "aside");
        assertTrue(kept.renameTo(aside));
        assertTrue("nothing can be opened there", kept.mkdir());
        People.reread();
        assertEquals(List.of("Me"), names(People.of(app).users()));
        assertEquals("Me", Viewer.now(app).name);
        assertTrue(kept.delete() && aside.renameTo(kept));
        People.reread();
        assertEquals("Alex", People.of(app).user(alex.id).name);
    }
}
