package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** #411 (R482): titles that start with an accented letter stood after Z, and 10 before 2. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class R482TitleOrderTest
{
    private static Entry title(String name)
    {
        return new Entry(new Tvshow(name.hashCode(), name, null, 1, 4, 0, "/made-up/" + name), 1, 1, "Drama");
    }

    private static List<String> names(List<Entry> titles)
    {
        return titles.stream().map(PreviewPages::displayName).collect(Collectors.toList());
    }

    private static List<String> sorted(String... names)
    {
        List<String> list = new ArrayList<>(Arrays.asList(names));
        list.sort(TitleOrder.BY_NAME);
        return list;
    }

    @Test
    public void anAccentedLetterStandsBesideThePlainOne()
    {
        assertEquals(Arrays.asList("Ämber Ashes", "Apple", "Eager", "Éclair Street", "Edge", "Øresund", "Zebra"),
                     sorted("Zebra", "Éclair Street", "Øresund", "Edge", "Ämber Ashes", "Eager", "Apple"));
    }

    @Test
    public void figuresCountAsNumbers()
    {
        assertEquals(Arrays.asList("2 Spoons", "007 Spoons", "10 Spoons", "Part 2", "Part 10", "Part 10 b"),
                     sorted("Part 10 b", "10 Spoons", "Part 10", "007 Spoons", "Part 2", "2 Spoons"));
    }

    @Test
    public void capitalsMakeNoDifferenceAndNoTwoNamesAreOne()
    {
        assertEquals(0, TitleOrder.BY_NAME.compare("the salt road", "The Salt Road"));
        assertTrue(TitleOrder.BY_NAME.compare("Emile", "Émile") < 0);
        assertTrue(TitleOrder.BY_NAME.compare("Émile", "Emile") > 0);
        assertTrue(TitleOrder.BY_NAME.compare("Ember", "Ember Days") < 0);
    }

    @Test
    public void theLibraryPageSortsThisWay()
    {
        List<Entry> titles = new ArrayList<>();
        for (String name : new String[] {"Zebra", "Éclair Street", "10 Spoons", "Edge", "2 Spoons"})
        {
            titles.add(title(name));
        }
        List<Entry> up = LibraryArrangement.sortEntries(titles, 1, true, null);
        assertEquals(Arrays.asList("2 Spoons", "10 Spoons", "Éclair Street", "Edge", "Zebra"), names(up));
        List<Entry> down = LibraryArrangement.sortEntries(titles, 1, false, null);
        assertEquals(Arrays.asList("Zebra", "Edge", "Éclair Street", "10 Spoons", "2 Spoons"), names(down));
    }
}
