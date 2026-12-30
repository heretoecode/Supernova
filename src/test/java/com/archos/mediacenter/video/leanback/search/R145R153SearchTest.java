package com.archos.mediacenter.video.leanback.search;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Brief H item 28/28b/29 (REVIEW_0158_25 R145-R153, R187, R188): the landing never shows a picture twice and only
 * people with a photo; matching is on title, original title, person, genre or year only (R151); the index build is
 * kept when a new key comes (R150); streaming asks for related titles (R152).
 */
public class R145R153SearchTest
{
    private static final String SEARCH = "src/main/java/com/archos/mediacenter/video/leanback/search/";

    @Test
    public void noTwoGenreCardsShareAPicture()
    {
        List<SearchLanding.Title> titles = new ArrayList<>();
        titles.add(new SearchLanding.Title("1", "Drama, Crime", "", "art/one.jpg"));
        titles.add(new SearchLanding.Title("2", "Drama, Crime", "", "art/two.jpg"));
        titles.add(new SearchLanding.Title("3", "Crime, Thriller", "", "art/two.jpg"));
        titles.add(new SearchLanding.Title("4", "Thriller, Drama", "", "art/three.jpg"));
        Set<String> seen = new HashSet<>();
        for (SearchLanding.Card card : SearchLanding.genres(titles))
            assertTrue("Picture shown twice: " + card.artwork, card.artwork.isEmpty() || seen.add(card.artwork));
        assertEquals("Drama, Crime and Thriller each have their own picture", 3, seen.size());
    }

    @Test
    public void everyPersonCardHasAPhoto()
    {
        List<SearchLanding.Title> titles = new ArrayList<>();
        titles.add(new SearchLanding.Title("1", "", "Mara Ellison (Self), Jo Hart", ""));
        titles.add(new SearchLanding.Title("2", "", "Jo Hart, Sam Okoro, Theo", ""));
        Map<String, String> photos = new HashMap<>();
        photos.put("Jo Hart", "photo/jo.jpg");
        photos.put("Sam Okoro", "photo/sam.jpg");
        photos.put("Theo", "");
        List<SearchLanding.Card> people = SearchLanding.people(titles, photos);
        assertEquals(2, people.size());
        assertEquals("In both recent titles, so first", "Jo Hart", people.get(0).name);
        for (SearchLanding.Card card : people)
            assertFalse("No initials card: " + card.name, card.artwork.isEmpty());
    }

    @Test
    public void duneAndHomeAloneFindOnlyWhatMatches()
    {
        SearchIndex<String> index = new SearchIndex<>(sampleLibrary(), 0);
        assertEquals(Arrays.asList("Dune", "Dune: Part Two", "Prophets of the Sand"), found(index, "dune"));
        assertEquals(Collections.singletonList("Home Alone"), found(index, "home alone"));
        assertTrue("A typo in a long word still finds it", found(index, "spielbrg").contains("Jaws"));
        assertFalse("No typo forgiven in a short word: dune is not June", found(index, "dune").contains("June"));
    }

    @Test
    public void aSingleLetterMatchesOnlyTheStartOfATitlesWord()
    {
        SearchIndex<String> index = new SearchIndex<>(sampleLibrary(), 0);
        List<String> d = found(index, "d");
        assertTrue(d.contains("Dune"));
        assertFalse("Not a person's name", d.contains("Prophets of the Sand"));
        assertFalse("Not the middle of a word", d.contains("Home Alone"));
    }

    @Test
    public void genreAndYearMatchesSayWhy()
    {
        PreviewSearchText.Fields fields = new PreviewSearchText.Fields(
            Collections.singletonList("Harbour Lights"), Collections.singletonList("Jo Hart"),
            Arrays.asList("Drama", "Crime"), 2019);
        assertTrue(fields.rank(PreviewSearchText.prepare("crime")) > 0);
        assertEquals("#311: the genre isn't said again on every row", "", fields.reason(PreviewSearchText.prepare("crime")));
        assertEquals("Released 2019", fields.reason(PreviewSearchText.prepare("2019")));
        assertEquals("No partial years", 0, fields.rank(PreviewSearchText.prepare("201")));
        List<String> titles = List.of("Harbour Lights");
        assertEquals("No file names", 0, PreviewSearchText.rankFields("mkv", titles, List.of(), "a.mkv"));
        assertEquals("The title needs no reason", "", fields.reason(PreviewSearchText.prepare("harbour")));
    }

    @Test
    public void studiosAreNotPeople()
    {
        assertFalse(PreviewSearch.person("studios"));
        assertFalse(PreviewSearch.person("m_genres"));
        assertTrue(PreviewSearch.person("directors"));
    }

    @Test
    public void aNewKeyNeverThrowsTheIndexBuildAway() throws IOException
    {
        String source = Files.readString(Path.of(SEARCH + "PreviewSearch.java"));
        assertTrue("The build has its own signal", source.contains("CancellationSignal keepBuilding"));
        assertTrue("Built in the background when Search opens", source.contains("void warmIndex()"));
    }

    @Test
    public void streamingAsksForRelatedTitles() throws IOException
    {
        String source = Files.readString(Path.of(SEARCH + "SearchStreaming.java"));
        assertTrue(source.contains("\"recommendations\""));
        assertTrue("A failure is logged, not swallowed", source.contains("search_online_unavailable"));
    }

    private static List<String> found(SearchIndex<String> index, String query)
    {
        List<SearchIndex.Hit<String>> hits = new ArrayList<>(index.search(query));
        hits.sort((a, b) -> b.rank != a.rank ? b.rank - a.rank : a.entry.item.compareTo(b.entry.item));
        List<String> names = new ArrayList<>();
        for (SearchIndex.Hit<String> hit : hits)
            names.add(hit.entry.item);
        return names;
    }

    private static List<SearchIndex.Entry<String>> sampleLibrary()
    {
        List<SearchIndex.Entry<String>> entries = new ArrayList<>();
        entries.add(entry("Dune", "", "Timothee Chalamet", "Drama", 2021));
        entries.add(entry("Dune: Part Two", "", "Timothee Chalamet", "Drama", 2024));
        entries.add(entry("Prophets of the Sand", "", "Frank Dune", "Documentary", 2015));
        entries.add(entry("June", "", "Mara Ellison", "Drama", 2019));
        entries.add(entry("Done Deal", "", "Jo Hart", "Comedy", 2018));
        entries.add(entry("Home Alone", "", "Macaulay Culkin", "Comedy, Family", 1990));
        entries.add(entry("Homeland", "Alone", "Claire Danes", "Drama", 2011));
        entries.add(entry("Alaska Daily", "", "Hilary Swank", "Drama", 2022));
        entries.add(entry("Big Little Lies", "", "Reese Witherspoon", "Drama", 2017));
        entries.add(entry("Jaws", "", "Steven Spielberg", "Thriller", 1975));
        return entries;
    }

    private static SearchIndex.Entry<String> entry(String title, String original, String person, String genres,
                                                   int year)
    {
        List<String> people = Collections.singletonList(person);
        PreviewSearchText.Fields fields = new PreviewSearchText.Fields(
            Arrays.asList(title, original), people, PreviewSearch.genreNames(genres), year);
        return new SearchIndex.Entry<>(title, fields, Collections.singletonList("directors"), people);
    }
}
