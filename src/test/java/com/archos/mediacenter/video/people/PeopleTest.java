package com.archos.mediacenter.video.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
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
        people.renamed(SALT, TIDE);
        assertEquals(Set.of(alex.id, me.id), again().usersOf(TIDE));
        assertEquals(Set.of(classics.id), again().tagsOf(TIDE));
        People.of(app).moved(TIDE, LIGHTS);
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

    @Test
    public void aThousandTitlesAreOneChange()
    {
        List<String> many = new ArrayList<>();
        for (int n = 0; n < 1000; n++)
        {
            many.add("tmdb:movie:" + (1000 + n));
        }
        int before = people.version();
        people.giveTo(many, alex.id, true);
        assertEquals("pages are told once", before + 1, people.version());
        assertEquals(1000, again().titlesOf(alex.id).size());
    }
}
