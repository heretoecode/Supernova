package com.archos.mediacenter.video.leanback.onboarding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;

/** Onboarding's words that depend on what was found (onboarding-v5). */
public class OnboardingWordsTest
{
    private static long at(int year, int month, int day, int hour, int minute)
    {
        Calendar time = Calendar.getInstance(Locale.UK);
        time.clear();
        time.set(year, month, day, hour, minute);
        return time.getTimeInMillis();
    }

    @Test
    public void aBackupsDayIsSaidThePlainWay()
    {
        long now = at(2026, Calendar.DECEMBER, 22, 9, 0);
        assertEquals("Today · 08:59", OnboardingWords.when(at(2026, Calendar.DECEMBER, 22, 8, 59), now));
        assertEquals("Yesterday · 21:10", OnboardingWords.when(at(2026, Calendar.DECEMBER, 21, 21, 10), now));
        assertEquals("14 Dec · 21:10", OnboardingWords.when(at(2026, Calendar.DECEMBER, 14, 21, 10), now));
        assertEquals("7 Dec 2025 · 09:44", OnboardingWords.when(at(2025, Calendar.DECEMBER, 7, 9, 44), now));
    }

    @Test
    public void yesterdayIsRightOnNewYearsDay()
    {
        assertEquals("Yesterday · 23:59", OnboardingWords.when(at(2026, Calendar.DECEMBER, 31, 23, 59),
                                                               at(2027, Calendar.JANUARY, 1, 0, 5)));
    }

    @Test
    public void aServerSaysWhereItCameFrom()
    {
        assertEquals("Added in Files · SFTP · Movies, TV Shows",
                     OnboardingWords.server("SFTP", "Movies, TV Shows", true));
        assertEquals("SMB", OnboardingWords.server("SMB", "", false));
    }

    @Test
    public void aRestoreSaysWhatItIsDoingAsItGoes()
    {
        String[] said = {OnboardingWords.restoring(0), OnboardingWords.restoring(40), OnboardingWords.restoring(50),
                         OnboardingWords.restoring(60), OnboardingWords.restoring(99)};
        for (int i = 1; i < said.length; i++)
        {
            assertNotEquals(said[i - 1], said[i]);
        }
    }

    @Test
    public void stepsAreNumberedInWords()
    {
        assertEquals("", Onboarding.Screen.WELCOME.label(Onboarding.Path.NONE));
        assertEquals("Step 1 of 4", Onboarding.Screen.ACCESS.label(Onboarding.Path.FRESH));
        assertEquals("Step 3 of 4 · optional", Onboarding.Screen.WHO.label(Onboarding.Path.FRESH));
        assertEquals("Step 1 of 3", Onboarding.Screen.ACCESS.label(Onboarding.Path.RESTORE));
        assertEquals("Step 2 of 3", Onboarding.Screen.CHOOSE_BACKUP.label(Onboarding.Path.RESTORE));
        assertEquals("Step 3 of 3", Onboarding.Screen.RESTORED.label(Onboarding.Path.RESTORE));
    }
}
