package com.archos.mediacenter.video.requests;

import org.json.JSONArray;

import java.util.HashMap;
import java.util.Map;

/** TMDB's genres by number, as Seerr's lists give them. */
final class GenreNames
{
    private static final Map<Integer, String> NAMES = new HashMap<>();

    static
    {
        String[] all = {
            "28 action", "12 adventure", "16 animation", "35 comedy", "80 crime", "99 documentary", "18 drama",
            "10751 family", "14 fantasy", "36 history", "27 horror", "10402 music", "9648 mystery", "10749 romance",
            "878 science fiction", "10770 TV film", "53 thriller", "10752 war", "37 western",
            "10759 action and adventure", "10762 kids", "10763 news", "10764 reality", "10765 sci-fi and fantasy",
            "10766 soap", "10767 talk", "10768 war and politics"
        };
        for (String one : all)
        {
            int space = one.indexOf(' ');
            NAMES.put(Integer.parseInt(one.substring(0, space)), one.substring(space + 1));
        }
    }

    private GenreNames()
    {
    }

    /** The first one it knows, in small letters as it stands within a line; empty for none. */
    static String first(JSONArray numbers)
    {
        for (int i = 0; numbers != null && i < numbers.length(); i++)
        {
            String name = NAMES.get(numbers.optInt(i));
            if (name != null)
            {
                return name;
            }
        }
        return "";
    }
}
