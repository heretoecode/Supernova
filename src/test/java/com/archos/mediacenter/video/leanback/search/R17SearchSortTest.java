package com.archos.mediacenter.video.leanback.search;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * R17 (owner, 5 Dec 2026): a Search crash. A result with no name reached the case-insensitive sort, which threw a
 * NullPointerException on the search worker and took the app down. A missing name now sorts as its file name or "".
 */
public class R17SearchSortTest
{
    private static class Item
    {
        final int rank;
        final String name;

        Item(int rank, String name)
        {
            this.rank = rank;
            this.name = name;
        }
    }

    @Test
    public void aTitleWithNoNameSortsWithoutACrash()
    {
        List<Item> found = new ArrayList<>(Arrays.asList(new Item(2, "dune"), new Item(2, null),
                                                         new Item(3, "Dune Part Two"), new Item(2, "Arrival")));
        PreviewSearch.sortByRankThenName(found, item -> item.rank, item -> item.name);
        assertEquals("Dune Part Two", found.get(0).name);
        assertEquals(null, found.get(1).name);
        assertEquals("Arrival", found.get(2).name);
        assertEquals("dune", found.get(3).name);
    }

    @Test
    public void aTitleWithNoNameIsListedByItsFileName()
    {
        assertEquals("Some.Film.2024.1080p.mkv", PreviewSearch.shownName(null, "/storage/films/Some.Film.2024.1080p.mkv"));
        assertEquals("Some.Film.2024.1080p.mkv", PreviewSearch.shownName("  ", "/storage/films/Some.Film.2024.1080p.mkv"));
        assertEquals("Dune", PreviewSearch.shownName("Dune", "/storage/films/dune.mkv"));
        assertEquals("", PreviewSearch.shownName(null, null));
    }
}
