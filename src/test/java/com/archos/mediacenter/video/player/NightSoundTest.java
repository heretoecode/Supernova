package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/** #369: when Night mode is on, by hand and by itself, and what the engine is told. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class NightSoundTest
{
    private static final long MINUTE = 60_000;

    private SharedPreferences prefs;

    @Before
    public void setUp()
    {
        prefs = PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication());
        prefs.edit().clear().commit();
    }

    private static long at(int day, int hour, int minute)
    {
        Calendar when = Calendar.getInstance();
        when.clear();
        when.set(2027, Calendar.JANUARY, day, hour, minute);
        return when.getTimeInMillis();
    }

    @Test
    public void byHandItStaysUntilSwitchedOff()
    {
        assertFalse(NightSound.on(prefs, at(1, 23, 0)));
        NightSound.set(prefs, true, at(1, 20, 0));
        assertTrue(NightSound.on(prefs, at(2, 12, 0)));
        NightSound.set(prefs, false, at(2, 12, 0));
        assertFalse(NightSound.on(prefs, at(2, 23, 0)));
        assertEquals("nothing to wait for", -1, NightSound.untilNextLook(prefs, at(2, 23, 0)));
    }

    @Test
    public void byItselfFromItsTimeUntilTheMorning()
    {
        prefs.edit().putString(NightSound.FROM, "22:00").commit();
        assertFalse(NightSound.on(prefs, at(1, 21, 59)));
        assertTrue(NightSound.on(prefs, at(1, 22, 0)));
        assertTrue(NightSound.on(prefs, at(2, 6, 59)));
        assertFalse(NightSound.on(prefs, at(2, 7, 0)));
        assertEquals("in the middle of a film", 30 * MINUTE, NightSound.untilNextLook(prefs, at(1, 21, 30)));
        assertEquals(9 * 60 * MINUTE, NightSound.untilNextLook(prefs, at(1, 22, 0)));
    }

    /** Off means off for that night, and the next evening it comes on again. */
    @Test
    public void switchedOffForTheNight()
    {
        prefs.edit().putString(NightSound.FROM, "22:00").commit();
        NightSound.set(prefs, false, at(1, 22, 30));
        assertFalse(NightSound.on(prefs, at(1, 22, 31)));
        assertFalse(NightSound.on(prefs, at(2, 6, 0)));
        assertTrue(NightSound.on(prefs, at(2, 22, 0)));
        NightSound.set(prefs, false, at(2, 23, 0));
        NightSound.set(prefs, true, at(2, 23, 5));
        assertTrue(NightSound.on(prefs, at(2, 23, 5)));
        assertFalse("it was on for the night, not for good", NightSound.on(prefs, at(3, 12, 0)));
    }

    @Test
    public void theTimesGoRound()
    {
        assertEquals("", NightSound.from(prefs));
        NightSound.stepFrom(prefs, 1);
        assertEquals("19:00", NightSound.from(prefs));
        NightSound.stepFrom(prefs, -1);
        NightSound.stepFrom(prefs, -1);
        assertEquals("01:00", NightSound.from(prefs));
        NightSound.stepFrom(prefs, 1);
        assertEquals("", NightSound.from(prefs));
    }

    /** As stream_filter_audio_compress.c reads it: the lowest bit, then the dialogue's level. */
    @Test
    public void oneNumberForTheEngine()
    {
        assertEquals(0, NightSound.forEngine(false, 0));
        assertEquals(1, NightSound.forEngine(true, 0));
        assertEquals(6, NightSound.forEngine(false, 3));
        assertEquals(5, NightSound.forEngine(true, 2));
    }
}
