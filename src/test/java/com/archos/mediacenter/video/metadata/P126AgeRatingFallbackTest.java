package com.archos.mediacenter.video.metadata;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** P126 (R64): no rating for the chosen country → another country's, then OMDb's, on the chosen country's scale. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class P126AgeRatingFallbackTest
{
    private static JSONObject show(String... pairs) throws Exception
    {
        JSONArray results = new JSONArray();
        for (int i = 0; i < pairs.length; i += 2)
            results.put(new JSONObject().put("iso_3166_1", pairs[i]).put("rating", pairs[i + 1]));
        return new JSONObject().put("results", results);
    }

    private static JSONObject film(String country, String certification) throws Exception
    {
        JSONArray releases = new JSONArray();
        releases.put(new JSONObject().put("type", 3).put("certification", certification));
        JSONArray results = new JSONArray();
        results.put(new JSONObject().put("iso_3166_1", country).put("release_dates", releases));
        return new JSONObject().put("results", results);
    }

    @Test
    public void theChosenCountrysOwnRatingIsUsedAsItIs() throws Exception
    {
        AgeRatingFallback.Rating rating = AgeRatingFallback.choose(show("US", "TV-MA", "GB", "15"), "GB", null, true);
        assertEquals("15", rating.rating);
        assertFalse(rating.converted());
        assertEquals("", rating.source());
    }

    @Test
    public void theUsRatingIsConvertedToTheUkScale() throws Exception
    {
        AgeRatingFallback.Rating rating = AgeRatingFallback.choose(show("DE", "16", "US", "TV-MA"), "GB", null, true);
        assertEquals("18", rating.rating);
        assertEquals("US", rating.fromCountry);
        assertEquals("From the US rating TV-MA", rating.source());
        assertEquals("15", AgeRatingFallback.choose(show("US", "TV-14"), "GB", null, true).rating);
        assertEquals("12A", AgeRatingFallback.choose(film("US", "PG-13"), "GB", null, false).rating);
        assertEquals("18", AgeRatingFallback.choose(film("US", "R"), "GB", null, false).rating);
        assertEquals("PG", AgeRatingFallback.choose(film("US", "PG"), "GB", null, false).rating);
    }

    @Test
    public void anotherCountryIsUsedWhenTheUsHasNone() throws Exception
    {
        AgeRatingFallback.Rating rating = AgeRatingFallback.choose(show("DE", "16"), "GB", null, true);
        assertEquals("18", rating.rating);
        assertEquals("DE", rating.fromCountry);
        assertEquals("12", AgeRatingFallback.choose(show("DE", "12"), "GB", null, true).rating);
    }

    @Test
    public void omdbsRatingComesLastAndOnlyWhenKept() throws Exception
    {
        JSONObject none = new JSONObject().put("results", new JSONArray());
        assertNull(AgeRatingFallback.choose(none, "GB", null, true));
        AgeRatingFallback.Rating rating = AgeRatingFallback.choose(none, "GB", "TV-MA", true);
        assertEquals("18", rating.rating);
        assertEquals(AgeRatingFallback.OMDB, rating.fromCountry);
        assertTrue(rating.source().contains("OMDb"));
        assertNull(AgeRatingFallback.choose(none, "GB", "Not Rated", true));
        assertEquals("15", AgeRatingFallback.choose(show("US", "TV-14"), "GB", "TV-MA", true).rating);
    }

    @Test
    public void otherCountriesGetTheirOwnScale() throws Exception
    {
        assertEquals("TV-MA", AgeRatingFallback.choose(show("GB", "18"), "US", null, true).rating);
        assertEquals("PG-13", AgeRatingFallback.choose(film("GB", "12A"), "US", null, false).rating);
        assertEquals("16", AgeRatingFallback.choose(show("GB", "15"), "DE", null, true).rating);
    }
}
