package com.archos.mediacenter.video.people;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.leanback.WorkDone;
import android.app.Application;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** What is suggested and why (USERS_TAGS.md › Tag suggestions from TMDB and from your own use; Bulk auto-tagging). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class SuggestionsTest
{
    private People people;
    private Person alex;
    private final List<TitleFacts> library = new ArrayList<>();

    @Before
    public void meAndAlex()
    {
        Application app = RuntimeEnvironment.getApplication();
        People.reread();
        people = People.of(app);
        alex = people.addPerson("Alex", "Rocket");
    }

    private TitleFacts film(String name)
    {
        TitleFacts one = new TitleFacts("tmdb:movie:" + (library.size() + 1), name, false);
        one.year = 2015;
        one.rating = 6;
        library.add(one);
        return one;
    }

    private List<TitleFacts> films(String name, int count)
    {
        List<TitleFacts> made = new ArrayList<>();
        for (int n = 1; n <= count; n++)
        {
            made.add(film(name + " " + n));
        }
        return made;
    }

    private Suggestions look()
    {
        return Suggestions.of(people, library, Map.of(), Person.FIRST);
    }

    private static String line(Suggestions found, TitleFacts title)
    {
        List<Suggestions.Suggestion> has = found.byTitle.get(title.title);
        return has == null ? null : has.get(0).name() + ": " + has.get(0).why;
    }

    @Test
    public void aTagsNameAmongTheKeywords()
    {
        people.addTag("Christmas", "Christmas tree", 1);
        TitleFacts eve = film("The Long Night");
        eve.keywords.add("christmas eve");
        TitleFacts war = film("The Warrior");
        war.keywords.add("christmastide");
        assertEquals("Christmas: \"christmas eve\" in its TMDB keywords", line(look(), eve));
        assertNull("whole words only", line(look(), war));
    }

    @Test
    public void aFolderNamedAfterAUserOrATag()
    {
        TitleFacts garden = film("Garden Wars");
        garden.folders.add("Alex");
        assertEquals("Alex: in the folder Alex", line(look(), garden));
    }

    /** A Mac spells the letter in a folder's name as an e and two dots after it. */
    @Test
    public void anAccentCountsHoweverTheFolderSpellsIt()
    {
        people.addTag("No\u00ebl", "Christmas tree", 1);
        TitleFacts tree = film("Tree");
        tree.folders.add("Noe\u0308l");
        assertEquals("No\u00ebl: in the folder Noe\u0308l", line(look(), tree));
    }

    @Test
    public void aNameWithoutALetterIsOnlyItself()
    {
        people.addTag("\uD83C\uDF84", "Christmas tree", 1);
        TitleFacts other = film("Other");
        other.folders.add("!!!");
        other.keywords.add("\u2026");
        TitleFacts tree = film("Tree");
        tree.folders.add("\uD83C\uDF84");
        Suggestions found = look();
        assertNull("not whatever else has no letters", line(found, other));
        assertEquals("\uD83C\uDF84: in the folder \uD83C\uDF84", line(found, tree));
    }

    /** Fifteen keywords each, as TMDB gives them: many titles share a few, most words belong to one or two. */
    private void aLargeLibrary()
    {
        Random random = new Random(7);
        for (int n = 0; n < 10_000; n++)
        {
            TitleFacts one = film("Title " + n);
            one.year = 1950 + random.nextInt(75);
            one.rating = 4 + random.nextInt(50) / 10.0;
            one.genres.add("Genre " + n % 18);
            one.studios.add("Studio " + random.nextInt(2000));
            one.directors.add("Director " + random.nextInt(3000));
            one.leads.add("Lead " + random.nextInt(4000));
            one.folders.add("Folder " + n % 400);
            one.keywords.add(random.nextInt(40) == 0 ? "christmas party" : "heist gone wrong " + n % 50);
            for (int word = 0; word < 14; word++)
            {
                one.keywords.add("word " + random.nextInt(20_000) + " of many");
            }
        }
    }

    @Test
    public void tenThousandTitlesAreLookedThroughInMoments()
    {
        aLargeLibrary();
        for (int n = 0; n < 12; n++)
        {
            Tag tag = people.addTag("Tag " + n, "Star", 1);
            List<String> some = new ArrayList<>();
            library.subList(n * 100, n * 100 + 60).forEach(one -> some.add(one.title));
            people.tag(some, tag.id, true);
        }
        people.addTag("Christmas", "Christmas tree", 1);
        long started = WorkDone.nanos();
        Suggestions found = look();
        Suggestions.Plan plan = found.plan(null, 2);
        long took = TimeUnit.NANOSECONDS.toMillis(WorkDone.nanos() - started);
        assertTrue(plan.adds.size() > 100);
        System.out.println("suggestions for 10,000 titles: " + took + " ms");
        assertTrue("every keyword is read once, not once for each tag and subject: " + took + " ms", took < 6000);
    }

    @Test
    public void theRestOfACollection()
    {
        Tag classics = people.addTag("Classics", "Film reel", 1);
        List<TitleFacts> tide = films("Tide", 4);
        tide.forEach(one -> one.collection = "The Tide Collection");
        people.tag(List.of(tide.get(0).title, tide.get(1).title, tide.get(2).title), classics.id, true);
        assertEquals("Classics: same collection as 3 you tagged Classics", line(look(), tide.get(3)));
        assertNull("not for one that has it", line(look(), tide.get(0)));
    }

    @Test
    public void aSequelOfAUsersFilm()
    {
        List<TitleFacts> tide = films("Tide", 2);
        tide.forEach(one -> one.collection = "The Tide Collection");
        people.giveTo(Set.of(tide.get(0).title), alex.id, true);
        assertEquals("Alex: same collection as 1 you tagged Alex", line(look(), tide.get(1)));
        people.giveTo(Set.of(tide.get(1).title), Person.FIRST, true);
        assertNull("a title that is somebody's already isn't offered to another", line(look(), tide.get(1)));
    }

    @Test
    public void aDirectorMostlyTaggedAlready()
    {
        Tag classics = people.addTag("Classics", "Film reel", 1);
        List<TitleFacts> north = films("North", 5);
        north.forEach(one -> one.directors.add("Ada North"));
        for (TitleFacts one : north.subList(0, 4))
        {
            people.tag(Set.of(one.title), classics.id, true);
        }
        assertEquals("Classics: 4 North films are tagged Classics", line(look(), north.get(4)));
    }

    @Test
    public void aLargeStudioSaysNothing()
    {
        Tag classics = people.addTag("Classics", "Film reel", 1);
        List<TitleFacts> many = films("Many", 5);
        many.forEach(one -> one.studios.add("Warner Bros. Pictures"));
        for (TitleFacts one : many.subList(0, 4))
        {
            people.tag(Set.of(one.title), classics.id, true);
        }
        assertNull(line(look(), many.get(4)));
        assertTrue("nor makes a tag", look().newTags.isEmpty());
    }

    @Test
    public void whatATagsTitlesHaveInCommon()
    {
        Tag classics = people.addTag("Classics", "Film reel", 1);
        films("Newer", 30);
        List<TitleFacts> old = films("Old", 7);
        old.forEach(one -> {
            one.year = 1958;
            one.rating = 8.4;
        });
        old.subList(0, 6).forEach(one -> people.tag(Set.of(one.title), classics.id, true));
        TitleFacts poor = film("Old and poor");
        poor.year = 1950;
        poor.rating = 4;
        assertEquals("Classics: looks like your Classics: older, highly rated", line(look(), old.get(6)));
        assertNull("one thing in common isn't enough", line(look(), poor));
    }

    @Test
    public void onlyOneOfYouWatchesIt()
    {
        TitleFacts garden = film("Garden Wars");
        TitleFacts salt = film("The Salt Road");
        Map<String, Set<Long>> watched = Map.of(garden.title, Set.of(alex.id), salt.title, Set.of(Person.FIRST));
        Suggestions found = Suggestions.of(people, library, watched, Person.FIRST);
        assertEquals("Alex: only Alex watches this", line(found, garden));
        assertNull("the default user watches most things alone: that says nothing", line(found, salt));
        Suggestions both = Suggestions.of(people, library, Map.of(garden.title, Set.of(alex.id, Person.FIRST)), 1);
        assertNull(line(both, garden));
    }

    @Test
    public void theStrongestReasonIsShownAndASkippedOneNeverComesBack()
    {
        Tag christmas = people.addTag("Christmas", "Christmas tree", 1);
        TitleFacts eve = film("The Long Night");
        eve.keywords.add("christmas");
        eve.folders.add("Christmas");
        Suggestions found = look();
        assertEquals("one row a title", 1, found.strongest().size());
        assertEquals("one suggestion for each tag", 1, found.byTitle.get(eve.title).size());
        assertEquals("Christmas: \"christmas\" in its TMDB keywords", line(found, eve));
        people.skip(eve.title, found.strongest().get(0).what(), true);
        assertNull(line(look(), eve));
        assertTrue("other titles are still offered it", !people.skipped("tmdb:movie:9", "tag:" + christmas.id));
    }

    @Test
    public void fiveOfAKindOfferANewTag()
    {
        List<TitleFacts> heron = films("Heron", 4);
        heron.forEach(one -> one.studios.add("Heron Animation Studios"));
        assertTrue("four aren't enough", look().newTags.isEmpty());
        TitleFacts fifth = film("Heron 5");
        fifth.studios.add("Heron Animation Studios");
        library.forEach(one -> one.genres.add("Animation"));
        List<Suggestions.NewTag> found = look().newTags;
        assertEquals(1, found.size());
        assertEquals("Heron", found.get(0).name);
        assertEquals("5 Heron Animation Studios films, none tagged yet · icon: Animation", found.get(0).why);
        assertEquals("5 films", found.get(0).count());
        people.skip(Suggestions.NEW, found.get(0).what, true);
        assertTrue("skipped, it stays away", look().newTags.isEmpty());
    }

    /** #316: a title's own list has what suits it, the strongest first, new tags among them. */
    @Test
    public void oneTitlesStrongestFew()
    {
        List<TitleFacts> heron = films("Heron", 9);
        heron.forEach(one -> one.studios.add("Heron Studios"));
        TitleFacts first = heron.get(0);
        people.addTag("Christmas", "Christmas tree", 1);
        people.addTag("Rainy", "Star", 1);
        first.keywords.add("christmas eve");
        first.folders.add("Rainy");
        first.folders.add("Alex");
        List<Object> found = look().forTitle(first.title, 3);
        assertEquals(3, found.size());
        assertEquals("Christmas", ((Suggestions.Suggestion) found.get(0)).name());
        List<Object> all = look().forTitle(first.title, 9);
        assertEquals("the weakest of four", "Heron", ((Suggestions.NewTag) all.get(3)).name);
        assertEquals("only the new tag suits this one", 1, look().forTitle(heron.get(4).title, 3).size());
        people.skip(first.title, "user:" + alex.id, true);
        assertEquals("a skipped one stays skipped", 3, look().forTitle(first.title, 9).size());
        assertTrue(look().forTitle("tmdb:movie:none", 3).isEmpty());
    }

    /** #316: with the tag made for one of nine, the others are still suggested. */
    @Test
    public void theOthersOfATagMadeForOneAreStillSuggested()
    {
        List<TitleFacts> heron = films("Heron", 9);
        heron.forEach(one -> one.studios.add("Heron Studios"));
        Suggestions.NewTag offered = look().newTags.get(0);
        assertEquals("The other 8 Heron Studios films", offered.others());
        Tag made = people.addTag(offered.name, offered.icon, 1);
        people.tag(List.of(heron.get(0).title), made.id, true);
        assertNull(line(look(), heron.get(0)));
        assertEquals("Heron: one of 9 Heron Studios films", line(look(), heron.get(8)));
        assertEquals(8, look().strongest().size());
        people.skip(heron.get(8).title, "tag:" + made.id, true);
        assertNull(line(look(), heron.get(8)));
    }

    @Test
    public void noNewTagForWhatATagAlreadyGathers()
    {
        List<TitleFacts> heron = films("Heron", 6);
        heron.forEach(one -> one.keywords.add("time travel"));
        assertEquals("Time travel", look().newTags.get(0).name);
        Tag clocks = people.addTag("Clocks", "Star", 1);
        people.tag(List.of(heron.get(0).title, heron.get(1).title, heron.get(2).title), clocks.id, true);
        assertTrue(look().newTags.isEmpty());
        people.deleteTag(clocks.id);
        people.addTag("Time travel", "Star", 1);
        assertTrue("nor for a tag that is there", look().newTags.isEmpty());
    }

    @Test
    public void aSubjectNobodyWouldNameATagAfterMakesNone()
    {
        films("Paper", 8).forEach(one -> one.keywords.add("based on novel or book"));
        assertTrue(look().newTags.isEmpty());
    }

    @Test
    public void severalAtOnceTakesTheStrongestAndNeverAddsAUser()
    {
        Tag christmas = people.addTag("Christmas", "Christmas tree", 1);
        Tag night = people.addTag("Night", "Moon", 1);
        List<TitleFacts> snow = films("Snow", 6);
        snow.forEach(one -> {
            one.keywords.add("christmas");
            one.keywords.add("heist");
            one.folders.add("Alex");
        });
        snow.get(0).folders.add("Night");
        Suggestions found = look();
        assertTrue("Alex is suggested, one at a time",
                   found.byTitle.get(snow.get(0).title).stream().anyMatch(one -> one.user != null));
        Suggestions.Plan one = found.plan(null, 1);
        assertEquals("one each, the strongest", 6, one.tags);
        assertTrue(one.newTags.isEmpty());
        Suggestions.Plan two = found.plan(null, 2);
        assertEquals(12, two.tags);
        assertEquals("Heist, shared by six", 1, two.newTags.size());
        assertTrue("nothing changes until Apply", people.tagsOf(snow.get(0).title).isEmpty());
        List<Tag> made = two.apply(people, 1);
        assertEquals("Heist", made.get(0).name);
        assertEquals(Set.of(christmas.id, night.id), people.tagsOf(snow.get(0).title));
        assertEquals(Set.of(christmas.id, made.get(0).id), people.tagsOf(snow.get(1).title));
        snow.forEach(title -> assertTrue("users are never added", people.usersOf(title.title).isEmpty()));
    }

    /** Check 14: Undo of Add suggested tags takes back only the tags it made. */
    @Test
    public void aSuggestedTagMadeByHandMeanwhileIsNotTheirsToTakeBack()
    {
        List<TitleFacts> snow = films("Snow", 6);
        snow.forEach(one -> one.keywords.add("heist"));
        Suggestions.Plan plan = look().plan(null, 2);
        Tag own = people.addTag("Heist", "", 1);
        assertTrue(plan.apply(people, 1).isEmpty());
        assertEquals("used all the same", Set.of(own.id), people.tagsOf(snow.get(0).title));
    }

    @Test
    public void forTheTickedTitlesANewTagNeedsFiveOfThem()
    {
        List<TitleFacts> snow = films("Snow", 6);
        snow.forEach(one -> one.keywords.add("heist"));
        Set<String> four = Set.of(snow.get(0).title, snow.get(1).title, snow.get(2).title, snow.get(3).title);
        assertTrue(look().plan(four, 2).adds.isEmpty());
        assertEquals(6, look().plan(null, 2).adds.size());
    }

    @Test
    public void castAndDirectorsAreNamesWithoutTheirParts()
    {
        assertEquals(List.of("Ada North", "Bo West"), TitleFacts.people("Ada North (Mia, the pilot), Bo West", 3));
        assertEquals(List.of("Ada North"), TitleFacts.people("Ada North, Bo West", 1));
        assertTrue(TitleFacts.people(null, 3).isEmpty());
    }

    @Test
    public void shortNamesForNewTags()
    {
        assertEquals("Ghibli", TagTopics.shorter("Studio Ghibli"));
        assertEquals("The Long Night", TagTopics.shorter("The Long Night Collection"));
        assertEquals("christmas", TagTopics.subject("christmas party"));
        assertEquals("the longer subject wins", "space travel", TagTopics.subject("space travel"));
        assertNull(TagTopics.subject("based on novel or book"));
        assertFalse(TagTopics.large("Heron Films"));
    }
}
