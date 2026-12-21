package com.archos.mediacenter.video.browser.adapters.object;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** The stray years (owner, 17 Dec 2026): a show's title never carries the year it is filed under. */
public class ShowTitlesTest
{
    @Test
    public void theFiledYearIsNotPartOfTheTitle()
    {
        assertEquals("Harbour Lights", ShowTitles.shown("Harbour Lights 2019", 2019));
        assertEquals("Harbour Lights", ShowTitles.shown("Harbour Lights (2019)", 2019));
        assertEquals("Harbour Lights", ShowTitles.shown("Harbour Lights 2019 2019", 2019));
        assertEquals("an episode learns it from the show", "Harbour Lights", ShowTitles.shown("Harbour Lights 2019"));
    }

    @Test
    public void numbersThatBelongStay()
    {
        assertEquals("Station 1923", ShowTitles.shown("Station 1923", 2020));
        assertEquals("1923", ShowTitles.shown("1923", 1923));
        assertEquals("1999", ShowTitles.shown("1999", 0));
        assertEquals("Quiet Shore", ShowTitles.shown("Quiet Shore", 2021));
        assertNull(ShowTitles.shown(null, 2021));
    }

    @Test
    public void aShowIsShownWithoutIt()
    {
        Tvshow show = new Tvshow(4, "Quiet Shore 2021", null, 1, 8, 0, false, false, "", "", "", 2021, 7f, "", 0, "");
        assertEquals("Quiet Shore", show.getName());
        assertEquals(2021, show.getYear());
    }
}
