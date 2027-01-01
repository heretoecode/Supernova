package com.archos.mediacenter.video.leanback.homescreen;

import android.content.Context;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.leanback.TonightRows;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The rows that can go on the home screen: Home's own, in Home's order. Continue Watching isn't one of them (it is
 * Play Next), and neither is a Trakt list row: its titles are on streaming services, so there is no Details to open.
 */
final class HomeScreenRows
{
    private static final Map<String, String[]> BUILT_IN = Map.of(
        "recent", new String[] {"Recently Added", "20 newest titles"},
        "watchnext", new String[] {"Watch Next", "Titles you’ve saved for later"},
        "trending", new String[] {"Trending on Trakt", "Only titles in your library"},
        "popular", new String[] {"Popular on Trakt", "Only titles in your library"},
        "watched", new String[] {"Recently Watched", "What you finished last"},
        "similar", new String[] {"Because You Watched", "Similar titles in your library"},
        TonightRows.TONIGHT, new String[] {"Something for Tonight", "Unwatched and highly rated"},
        TonightRows.SHORT, new String[] {"Under 90 Minutes", "Unwatched films"},
        TonightRows.GEMS, new String[] {"Hidden Gems", "Highly rated, never opened"});

    /** One switch of the panel. */
    static final class Choice
    {
        final String id;
        final String name;
        final String second;
        final String icon;
        /** The Home row, or null for a tag's. */
        final PreviewHomeRows.Row row;
        final Tag tag;

        private Choice(String id, String name, String second, String icon, PreviewHomeRows.Row row, Tag tag)
        {
            this.id = id;
            this.name = name;
            this.second = second;
            this.icon = icon;
            this.row = row;
            this.tag = tag;
        }
    }

    private HomeScreenRows()
    {
    }

    static List<Choice> of(Context context, PreviewHomeRows home)
    {
        List<Choice> choices = new ArrayList<>();
        boolean tagged = false;
        for (PreviewHomeRows.Row row : home.rows)
        {
            if (!tagged && !row.id.equals("continue") && !row.id.equals("watchnext"))
            {
                tags(context, choices);
                tagged = true;
            }
            if (!row.visible || row.trakt() || row.id.equals("continue"))
            {
                continue;
            }
            String[] known = BUILT_IN.get(row.id);
            if (known != null)
            {
                choices.add(new Choice(row.id, known[0], known[1], PreviewHomeRows.iconName(row), row, null));
            }
            else if (row.custom())
            {
                choices.add(new Choice(row.id, row.name, "Your own row", PreviewHomeRows.iconName(row), row, null));
            }
            else if (row.page())
            {
                choices.add(new Choice(row.id, row.name, "Your own library page", PreviewHomeRows.iconName(row), row,
                                       null));
            }
        }
        return choices;
    }

    /** Tags with a row on Home stand where Home puts them; one that is out of season keeps its switch. */
    private static void tags(Context context, List<Choice> choices)
    {
        for (Tag tag : People.of(context).tags())
        {
            if (!tag.home.equals(Tag.OFF))
            {
                choices.add(new Choice("tag:" + tag.id, tag.name, "Titles with this tag",
                                       PickerIcons.mark(tag.icon), null, tag));
            }
        }
    }

    /** "2 rows" beside Rows on the home screen. */
    static String count(Context context)
    {
        Set<String> wanted = HomeScreen.rows(HomeScreen.prefs(context));
        int count = 0;
        for (Choice choice : of(context, PreviewHomeRows.toRead(context)))
        {
            count += wanted.contains(choice.id) ? 1 : 0;
        }
        return count == 0 ? "None" : count == 1 ? "1 row" : count + " rows";
    }
}
