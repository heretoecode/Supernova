package com.archos.mediacenter.video.leanback.scrapping;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.video.leanback.files.MatchRepair;
import com.archos.mediacenter.video.people.FolderRule;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Rematch;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediaprovider.video.VideoProvider;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.ShowTags;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * R349: a corrected match keeps whose the title is, its tags and what its folders gave it, whichever page corrects
 * it, in the library's real database.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class R349RematchTest
{
    private static final String SHARE = "smb://nas/films/";
    private static final Uri RAW = Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files_scanned");
    private static final String WRONG = "tmdb:movie:42";
    private static final String RIGHT = "tmdb:movie:77";

    private Context context;
    private People people;
    private Person alex;
    private Tag classics;

    @Before
    public void aFilmOfAlexs()
    {
        context = RuntimeEnvironment.getApplication();
        Robolectric.setupContentProvider(VideoProvider.class, VideoStore.AUTHORITY);
        // The provider keeps one library open for the whole class: a film of the last test is another copy in this one.
        context.getContentResolver().delete(RAW, null, null);
        People.reread();
        people = People.of(context);
        alex = people.addPerson("Alex", "Rocket");
        classics = people.addTag("Classics", "Film reel", Person.FIRST);
        people.giveTo(Set.of(WRONG), alex.id, true);
        people.tag(Set.of(WRONG), classics.id, true);
    }

    private long file(String name)
    {
        ContentValues values = new ContentValues();
        values.put("_data", SHARE + name);
        values.put("_display_name", name);
        values.put("title", name);
        values.put("_size", 2_100_000_000L);
        values.put("media_type", 3);
        ContentUris.parseId(context.getContentResolver().insert(RAW, values));
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {VideoStore.Video.VideoColumns._ID}, "_data=?", new String[] {SHARE + name}, null))
        {
            assertTrue(name + " is in the library", found != null && found.moveToFirst());
            return found.getLong(0);
        }
    }

    private static MovieTags film(String name, long number)
    {
        MovieTags tags = new MovieTags();
        tags.setTitle(name);
        tags.setOnlineId(number);
        tags.setYear(2026);
        return tags;
    }

    private static EpisodeTags episode(String name, long number, int episode)
    {
        ShowTags show = new ShowTags();
        show.setTitle(name);
        show.setOnlineId(number);
        EpisodeTags tags = new EpisodeTags();
        tags.setTitle("Episode " + episode);
        tags.setOnlineId(number * 100 + episode);
        tags.setSeason(1);
        tags.setEpisode(episode);
        tags.setShowTitle(name);
        tags.setShowTags(show);
        return tags;
    }

    private long matched(String name)
    {
        long file = file(name);
        assertTrue(film("The Salt Road", 42).save(context, file) > 0);
        return file;
    }

    /** What is there after the app starts again. */
    private People again()
    {
        People.reread();
        return People.of(context);
    }

    private void isAlexs(String title)
    {
        assertEquals(title, Set.of(alex.id), again().usersOf(title));
        assertEquals(title, Set.of(classics.id), again().tagsOf(title));
    }

    private void isNobodys(String title)
    {
        assertTrue(title, again().usersOf(title).isEmpty());
        assertTrue(title, again().tagsOf(title).isEmpty());
    }

    @Test
    public void fixMatchKeepsWhoseTheFilmIsAndItsTags() throws IOException
    {
        long file = matched("Tide.mkv");
        FixMatchTitleFragment.persistAcceptedMatch(context, film("Tide Tables", 77), file);
        isAlexs(RIGHT);
        isNobodys(WRONG);
    }

    @Test
    public void puttingTheMatchBackPutsThemBack() throws IOException
    {
        long file = matched("Tide.mkv");
        FixMatchTitleFragment.persistAcceptedMatch(context, film("Tide Tables", 77), file);
        FixMatchTitleFragment.persistAcceptedMatch(context, film("The Salt Road", 42), file);
        isAlexs(WRONG);
        isNobodys(RIGHT);
    }

    @Test
    public void theOldTitleKeepsItsOwnWhileAnotherFileHasIt() throws IOException
    {
        long file = matched("Tide.mkv");
        matched("Salt.mkv");
        FixMatchTitleFragment.persistAcceptedMatch(context, film("Tide Tables", 77), file);
        isAlexs(RIGHT);
        isAlexs(WRONG);
    }

    @Test
    public void aTitleTheLibraryAlreadyHasKeepsItsOwn() throws IOException
    {
        long file = matched("Tide.mkv");
        assertTrue(film("Tide Tables", 77).save(context, file("Tide, another copy.mkv")) > 0);
        FixMatchTitleFragment.persistAcceptedMatch(context, film("Tide Tables", 77), file);
        isNobodys(RIGHT);
        FixMatchTitleFragment.persistAcceptedMatch(context, film("The Salt Road", 42), file);
        isAlexs(WRONG);
    }

    @Test
    public void aWholeShowTakesThemAlongToo()
    {
        List<Long> files = new ArrayList<>();
        for (int number = 1; number <= 3; number++)
        {
            long file = file("Lights.S01E0" + number + ".mkv");
            assertTrue(episode("Harbour Wives", 500, number).save(context, file) > 0);
            files.add(file);
        }
        people.giveTo(Set.of("tmdb:tv:500"), alex.id, true);
        people.tag(Set.of("tmdb:tv:500"), classics.id, true);
        Rematch rematch = new Rematch(context, files);
        for (int number = 1; number <= 3; number++)
        {
            assertTrue(episode("Harbour Lights", 600, number).save(context, files.get(number - 1)) > 0);
        }
        rematch.saved();
        isAlexs("tmdb:tv:600");
        isNobodys("tmdb:tv:500");
    }

    @Test
    public void acceptAllAndItsUndo()
    {
        long file = matched("Tide.mkv");
        List<MatchRepair.Title> titles = MatchRepair.library(context);
        MatchRepair.Lookup lookup = title -> new MatchRepair.Found()
        {
            @Override public String name()
            {
                return "Tide";
            }

            @Override public boolean save()
            {
                return Rematch.save(context, title.id(), () -> film("Tide Tables", 77).save(context, title.id()) >= 0);
            }
        };
        MatchRepair.Matches matches = MatchRepair.matches(context);
        MatchRepair.Accepted accepted = MatchRepair.acceptAll(titles, lookup, matches);
        assertEquals(List.of(file), accepted.matched);
        isAlexs(RIGHT);
        assertEquals(1, MatchRepair.undo(accepted, matches));
        isAlexs(WRONG);
        isNobodys(RIGHT);
    }

    @Test
    public void aTitleTakenOffAFoldersUserByHandStaysOffUnderItsNewName() throws IOException
    {
        long file = matched("Tide.mkv");
        Person jo = people.addPerson("Jo", "Flower");
        FolderRule rule = people.addRule(SHARE, "films", "NAS", jo.id, 0);
        people.applyRule(rule, Set.of(WRONG));
        people.giveTo(Set.of(WRONG), jo.id, false);
        people.skip(WRONG, "tag:9", true);
        FixMatchTitleFragment.persistAcceptedMatch(context, film("Tide Tables", 77), file);
        for (People now : List.of(People.of(context), again()))
        {
            assertTrue(now.applyRule(rule, Set.of(RIGHT)).isEmpty());
            assertEquals(Set.of(alex.id), now.usersOf(RIGHT));
            assertTrue(now.skipped(RIGHT, "tag:9"));
            assertFalse(now.skipped(WRONG, "tag:9"));
        }
    }

    /** The next page that changes a match can't forget it, as every one of these had. */
    @Test
    public void everyWayOfChangingAMatchHandsItOn() throws IOException
    {
        Set<String> without = new TreeSet<>();
        int changing = 0;
        try (Stream<Path> files = Files.walk(new File("src/main/java/com/archos/mediacenter/video").toPath()))
        {
            for (Path path : (Iterable<Path>) files.filter(one -> one.toString().endsWith(".java"))::iterator)
            {
                String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
                boolean changes = text.contains("import com.archos.mediascraper.")
                    && (text.contains("saveIfMatchable(") || text.matches("(?s).*(tags?|snapshot\\)|Show)\\.save\\(.*")
                        || text.contains("addSaveOperation("));
                changing += changes ? 1 : 0;
                if (changes && !text.contains("Rematch"))
                {
                    without.add(path.getFileName().toString());
                }
            }
        }
        assertEquals(Set.of(), without);
        assertEquals("Fix match for a title and for a show, Accept all best guesses, Check matches", 4, changing);
    }
}
