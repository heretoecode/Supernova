package com.archos.mediacenter.video.leanback.onboarding;

import com.archos.mediacenter.video.leanback.settings.BackupFolder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Onboarding's words that depend on what was found ({@code onboarding-v5}). Pure. */
public final class OnboardingWords
{
    private OnboardingWords()
    {
    }

    /** "Today · 21:10", "Yesterday · 21:10", "14 Dec · 21:10", and with its year once that has changed. */
    public static String when(long when, long now)
    {
        Calendar day = Calendar.getInstance(Locale.UK);
        day.setTimeInMillis(now);
        int thisYear = day.get(Calendar.YEAR);
        String time = " · " + format("HH:mm", when);
        if (sameDay(day, when))
        {
            return "Today" + time;
        }
        day.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(day, when))
        {
            return "Yesterday" + time;
        }
        day.setTimeInMillis(when);
        return format(day.get(Calendar.YEAR) == thisYear ? "d MMM" : "d MMM yyyy", when) + time;
    }

    private static boolean sameDay(Calendar day, long when)
    {
        Calendar other = Calendar.getInstance(Locale.UK);
        other.setTimeInMillis(when);
        return other.get(Calendar.YEAR) == day.get(Calendar.YEAR)
            && other.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR);
    }

    private static String format(String pattern, long when)
    {
        return new SimpleDateFormat(pattern, Locale.UK).format(new Date(when));
    }

    /** "Everything · 4.2 MB · from Supernova 0.159.3". */
    static String backup(BackupFolder.Facts facts)
    {
        List<String> parts = new ArrayList<>();
        if (facts.what != null)
        {
            parts.add(facts.what);
        }
        parts.add(BackupFolder.size(facts.bytes));
        if (facts.version != null && !facts.version.isEmpty())
        {
            parts.add("from Supernova " + facts.version);
        }
        return String.join(" · ", parts);
    }

    /** What a restore is doing, from how far it has gone ({@code BackupOperationModel.progress}). */
    static String restoring(int percent)
    {
        if (percent < 33)
        {
            return "Checking the backup against what is here.";
        }
        if (percent < 43)
        {
            return "Putting your settings, rows and pages back.";
        }
        if (percent < 53)
        {
            return "Settings, rows and pages are back. Now your viewing history.";
        }
        return percent < 94 ? "Your viewing history is back. Now your matches and connections." : "Nearly there.";
    }

    /** "SFTP · Movies, TV Shows", with "Added in Files" first when that is where it came from. */
    static String server(String kind, String folders, boolean addedInFiles)
    {
        List<String> parts = new ArrayList<>();
        if (addedInFiles)
        {
            parts.add("Added in Files");
        }
        parts.add(kind);
        if (!folders.isEmpty())
        {
            parts.add(folders);
        }
        return String.join(" · ", parts);
    }
}
