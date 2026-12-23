package com.archos.mediacenter.video.streaming;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The countries to choose from for Where to watch. */
public final class StreamingCountries
{
    private StreamingCountries()
    {
    }

    /** Every country's code, in the order of their names. */
    public static List<String> codes()
    {
        List<String> codes = new ArrayList<>(Arrays.asList(Locale.getISOCountries()));
        codes.sort(Comparator.comparing(StreamingCountries::name));
        return codes;
    }

    public static String name(String code)
    {
        return Locale.forLanguageTag("und-" + code).getDisplayCountry();
    }
}
