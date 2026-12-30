package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.net.Uri;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.EntryFacts;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.TrackFacts;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** A show's Technical information is its episodes' files summed up (#318; DETAILS.md › Details tab). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class EpisodeFilesTest
{
    private static final String DRIVE = "/storage/1A2B-3C4D/TV Shows/Harbour Lights/";
    private final List<Entry> files = new ArrayList<>();

    private Entry add(int season, int number, String codec, long bytes)
    {
        long id = season * 100L + number;
        Episode episode = new Episode(id, number, season, number, "Episode", 0, 0, "", "", "Harbour Lights",
                                      DRIVE + "Season " + season + "/" + number + ".mkv", null, null, 0, 0, 0, 0,
                                      false, false, false, false, 0, 0, 1920, 1080, null, null, null, null, 0, 1,
                                      bytes);
        Entry file = new Entry(episode, 0, 7, "");
        file.codec = codec;
        files.add(file);
        return file;
    }

    private void twenty()
    {
        for (int i = 0; i < 20; i++)
        {
            Entry file = add(1 + i / 10, 1 + i % 10, i < 1 ? "AV1" : i < 6 ? "H.264" : "HEVC/H.265", 493_000_000);
            EntryFacts.looked(file, "", "23.976|en|" + (i % 2 == 0 ? "en" : "en,fr"));
        }
    }

    @Test
    public void whatMostOfThemAreComesFirstAndTheRestIsACount()
    {
        twenty();
        assertEquals("1080p", EpisodeFiles.resolution(files));
        assertEquals("1080p HEVC · 14 episodes, and 2 more", EpisodeFiles.video(files));
        assertEquals("SDR", EpisodeFiles.range(files));
        assertEquals("23.976 fps", EpisodeFiles.frameRate(files));
        assertEquals("English", EpisodeFiles.languages(files, TrackFacts.AUDIO));
        assertEquals("English, French", EpisodeFiles.languages(files, TrackFacts.SUBTITLES));
        assertEquals("Average 493 MB · total 9.9 GB", EpisodeFiles.size(RuntimeEnvironment.getApplication(), files));
        assertEquals("1080p AV1 · 1 episode", EpisodeFiles.video(files.subList(0, 1)));
    }

    @Test
    public void whatNobodyHasLookedIntoSaysNothing()
    {
        add(1, 1, "", 0);
        add(1, 2, "HEVC/H.265", 900_000_000);
        assertEquals("", EpisodeFiles.range(files));
        assertEquals("", EpisodeFiles.frameRate(files));
        assertEquals("", EpisodeFiles.languages(files, TrackFacts.AUDIO));
        assertEquals("At least 900 MB", EpisodeFiles.size(RuntimeEnvironment.getApplication(), files));
        EntryFacts.looked(files.get(0), "HDR10+", "25.000||");
        assertEquals("HDR10+", EpisodeFiles.range(files));
        assertEquals("25.000 fps", EpisodeFiles.frameRate(files));
    }

    @Test
    public void whereItIsIsThePlaceAndTheFolderInPlainWords()
    {
        twenty();
        Application app = RuntimeEnvironment.getApplication();
        assertEquals("USB drive · Harbour Lights", EpisodeFiles.location(app, files, false));
        assertEquals("a season by its own folder", "USB drive · Season 1",
                     EpisodeFiles.location(app, files.subList(0, 10), true));
        assertEquals("USB drive · Movies",
                     EpisodeFiles.location(app, Uri.parse("file:///storage/1A2B-3C4D/Movies/Slow Burn.mkv")));
    }

    @Test
    public void aLongListOfLanguagesEndsInACount()
    {
        Entry file = add(1, 1, "HEVC", 1);
        EntryFacts.looked(file, "", "24.000|en|en,fr,de,es,it,nl,pl");
        assertEquals("English, French and 5 more",
                     EpisodeFiles.languages(files, TrackFacts.SUBTITLES));
    }

    @Test
    public void theStatusSaysItsSeasonsOnce() throws Exception
    {
        JSONObject show = new JSONObject().put("number_of_seasons", 4).put("number_of_episodes", 39);
        Map<String, String> key = new TreeMap<>(Map.of("Status", "Returning · 4 seasons"));
        Map<String, String> technical = new TreeMap<>();
        DetailsKindFacts.add("show", key, technical, show, null, null, -1, 0, 20);
        assertEquals("Returning · 4 seasons", key.get("Status"));
        assertEquals("20 episodes", technical.get("Files"));
        assertEquals("Files", DetailsBlueprintPanel.techFields("show")[8][0]);
        assertEquals("File", DetailsBlueprintPanel.techFields("movie")[8][0]);
    }
}
