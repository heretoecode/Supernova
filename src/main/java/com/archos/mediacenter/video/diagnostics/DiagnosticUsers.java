package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.os.SystemClock;

import com.archos.mediacenter.video.leanback.settings.InlineOpenSubtitles;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.TraktAccounts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** #285: what a screen says, for the report, with every user by number: "Watching as User 2", never a name. */
final class DiagnosticUsers
{
    /** The names are looked up once for a whole page, not once for each line of it. */
    private static final long ACCOUNTS_MS = 2_000;
    private static List<String> accounts;
    private static long accountsAt;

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
            List<Person> users = People.of(context).users();
            return withoutAccounts(accounts(context, users), hidden(users, words));
        }
        catch (RuntimeException unreadable)
        {
            // Rather nothing than a name.
            return "…";
        }
    }

    /** Check 14: the names the owner signs in with (OpenSubtitles, and Trakt for each user) are nobody's business. */
    private static synchronized List<String> accounts(Context context, List<Person> users)
    {
        long now = SystemClock.elapsedRealtime();
        if (accounts != null && now >= accountsAt && now - accountsAt < ACCOUNTS_MS)
            return accounts;
        List<String> found = new ArrayList<>();
        found.add(InlineOpenSubtitles.account(context));
        for (Person user : users)
            found.add(TraktAccounts.name(context, user.id));
        accounts = found;
        accountsAt = now;
        return found;
    }

    /** "Signed in as an account name". Pure. */
    static String withoutAccounts(List<String> accounts, String words)
    {
        String clean = words;
        for (String account : accounts)
        {
            if (account == null || account.trim().isEmpty() || !clean.contains(account))
                continue;
            Pattern name = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(account) + "(?![\\p{L}\\p{N}])");
            clean = name.matcher(clean).replaceAll("an account name");
        }
        return clean;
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
