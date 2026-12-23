package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public class StreamingCountriesTest
{
    @Test
    public void everyCountryIsThereOnceInTheOrderOfItsName()
    {
        List<String> codes = StreamingCountries.codes();
        assertEquals(new HashSet<>(Arrays.asList(Locale.getISOCountries())), new HashSet<>(codes));
        assertEquals(Locale.getISOCountries().length, codes.size());
        for (int i = 1; i < codes.size(); i++)
        {
            String before = StreamingCountries.name(codes.get(i - 1));
            String name = StreamingCountries.name(codes.get(i));
            assertTrue(before + ", " + name, before.compareTo(name) <= 0);
        }
    }

    @Test
    public void aCountryHasItsNameAndNonsenseHasNone()
    {
        Locale own = Locale.getDefault();
        Locale.setDefault(Locale.UK);
        try
        {
            assertEquals("Ireland", StreamingCountries.name("IE"));
            assertEquals("United States", StreamingCountries.name("US"));
            assertEquals("", StreamingCountries.name("nowhere at all"));
            assertEquals("", StreamingCountries.name(""));
        }
        finally
        {
            Locale.setDefault(own);
        }
    }
}
