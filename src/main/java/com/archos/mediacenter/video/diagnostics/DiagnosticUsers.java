package com.archos.mediacenter.video.diagnostics;

import android.content.Context;

import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** #285: what a screen says, for the report, with every user by number: "Watching as User 2", never a name. */
final class DiagnosticUsers
{
    private DiagnosticUsers()
    {
    }

    static String hidden(Context context, String words)
    {
        if (context == null || words.isEmpty())
        {
            return words;
        }
        try
        {
            return hidden(People.of(context).users(), words);
        }
        catch (RuntimeException unreadable)
        {
            // Rather nothing than a name.
            return "…";
        }
    }

    static String hidden(List<Person> users, String words)
    {
        String clean = words;
        // Longest first: a group is often named after the people in it.
        List<Person> longest = new ArrayList<>(users);
        longest.sort(Comparator.comparingInt(user -> -user.name.length()));
        for (Person user : longest)
        {
            if (!user.guest() && clean.contains(user.name) && !user.name.trim().isEmpty())
            {
                Pattern name = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(user.name) + "(?![\\p{L}\\p{N}])");
                clean = name.matcher(clean).replaceAll(Matcher.quoteReplacement("User " + user.id));
            }
        }
        return clean;
    }
}
