package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.StrayEpisodes.Said;
import com.archos.mediacenter.video.utils.DbUtils;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * 0.161.1, R389 (LIBRARY.md › Delete warnings): "Delete all episode files" listed every other video of the folders its
 * show lies in, ticked. Only the show's own episodes may be offered there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class StrayEpisodesTest
{
    private Application app;
    private ServedFolder server;
    private final List<Uri> known = new ArrayList<>();

    @Before public void twoSeasonsInFoldersThatOthersUseToo() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        RealLibrary.empty();
        server = new ServedFolder();
        greenwood("TV/Greenwood.S01E01.mkv", 1, 1);
        greenwood("TV/Greenwood.S01E02.mkv", 1, 2);
        greenwood("Series/Greenwood.S02E01.mkv", 2, 1);
    }

    @After public void serverOff() throws Exception
    {
        server.close();
    }

    private String greenwood(String path, int season, int number) throws Exception
    {
        String file = server.add(path);
        RealLibrary.episode(file, "Greenwood", 70, season, number);
        known.add(Uri.parse(file));
        return file;
    }

    private List<String> found(int season)
    {
        List<String> found = new ArrayList<>();
        long show = RealLibrary.show(known.get(0).toString());
        for (DeleteWarning.File file : StrayEpisodes.beside(app, known, show, season))
        {
            assertFalse("the pill says so", file.inLibrary);
            assertTrue(file.ticked);
            found.add(file.name + " = " + file.episode);
        }
        return found;
    }

    /** Red before: all of these were listed, ticked for deletion. */
    @Test public void nothingButItsOwnEpisodesIsOffered() throws Exception
    {
        for (String other : new String[] {"Tidelands.S01E03.mkv", "The.Last.Crossing.2025.mkv", "holiday.mp4",
                                          "Greenwood.mkv", "Greenwood.2024.S01E03.mkv", "Greenwood.UK.S01E03.mkv",
                                          "Greenwoods.S01E03.mkv", "The.Greenwood.S01E03.mkv", "S01E03.mkv",
                                          "Greenwood.S01E03.en.srt", "Greenwood.Extras.mkv"})
        {
            server.add("TV/" + other);
        }
        assertEquals(List.of(), found(-1));
    }

    @Test public void anEpisodeTheLibraryMissesIs() throws Exception
    {
        server.add("TV/greenwood - s01e03 - A Name.mp4");
        server.add("Series/Greenwood 2x05.mkv");
        assertEquals(List.of("greenwood - s01e03 - A Name.mp4 = S1 E3 · Episode 3",
                             "Greenwood 2x05.mkv = S2 E5 · Episode 5"), found(-1));
        assertEquals("only of the season that was asked for",
                     List.of("Greenwood 2x05.mkv = S2 E5 · Episode 5"), found(2));
    }

    /** What its name says doesn't count against what the library has it as. */
    @Test public void whatIsSomethingElseToTheLibraryStays() throws Exception
    {
        RealLibrary.episode(server.add("TV/Greenwood.S01E04.mkv"), "Tidelands", 80, 1, 4);
        RealLibrary.film(server.add("TV/Greenwood.S01E05.mkv"), "Greenwood, the Film", 501);
        assertEquals(List.of(), found(-1));
    }

    /** "Remove from library" leaves the file where it is: with the show's other files it can go too. */
    @Test public void anEpisodeThatWasRemovedFromTheLibraryIsOneOfThem() throws Exception
    {
        String removed = server.add("TV/Greenwood.S01E06.mkv");
        DbUtils.markAsHiddenByUser(app, RealLibrary.episode(removed, "Greenwood", 70, 1, 6));
        long until = System.currentTimeMillis() + 60_000;
        while (RealLibrary.read(removed) != null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
        }
        assertEquals(List.of("Greenwood.S01E06.mkv = S1 E6 · Episode 6"), found(-1));
        assertEquals(List.of(), found(2));
    }

    @Test public void withTheServerOffNothingIsAdded() throws Exception
    {
        server.add("TV/Greenwood.S01E03.mkv");
        server.close();
        assertEquals(List.of(), found(-1));
    }

    /** In a season's own folder the files may leave the show's name out. */
    @Test public void namesWithoutAShowGoByTheirFolder() throws Exception
    {
        known.clear();
        greenwood("Greenwood/Season 3/S03E01.mkv", 3, 1);
        server.add("Greenwood/Season 3/S03E02 - Another.mkv");
        server.add("Greenwood/Season 3/Tidelands.S03E03.mkv");
        assertEquals(List.of("S03E02 - Another.mkv = S3 E2 · Episode 2"), found(-1));
    }

    @Test public void whatANameSays()
    {
        assertEquals("a year tells two shows of one name apart", new Said("matchoftheday|1964|", 2026, 1202),
                     StrayEpisodes.said("Match of the Day 1964 S2026E1202.mkv"));
        assertEquals(new Said("greenwood||", 2, 5), StrayEpisodes.said("Greenwood.s02e05.1080p.mkv"));
        assertEquals(new Said("", 1, 3), StrayEpisodes.said("s01e03.mkv"));
        assertNull(StrayEpisodes.said("Greenwood.Special.mkv"));
        assertNull(StrayEpisodes.said("The Last Crossing (2025).mkv"));
    }
}
