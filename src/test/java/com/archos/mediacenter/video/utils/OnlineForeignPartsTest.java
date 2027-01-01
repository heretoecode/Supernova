package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.app.Application;
import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.player.ForeignPartsOverlay;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** #191, #367: what OpenSubtitles marks as "foreign parts only" goes with a whole subtitle, never in its place. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class OnlineForeignPartsTest
{
    private final Context context = RuntimeEnvironment.getApplication();
    private final OpenSubtitlesSearchResult parts = result("1", "en", true);
    private final OpenSubtitlesSearchResult whole = result("2", "en", false);
    private final OpenSubtitlesSearchResult german = result("3", "de", true);

    private static OpenSubtitlesSearchResult result(String id, String language, boolean foreign)
    {
        OpenSubtitlesSearchResult result = new OpenSubtitlesSearchResult(id, "Tidelands." + id + ".srt", language);
        result.setForeignPartsOnly(foreign);
        return result;
    }

    @Test
    public void aWholeSubtitleComesFirst()
    {
        assertEquals(List.of(whole, parts, german), OnlineSubtitles.wholeFirst(List.of(parts, whole, german)));
    }

    @Test
    public void thePartsComeWithASubtitleOfTheSameLanguage()
    {
        assertSame(parts, OnlineSubtitles.foreignParts(context, List.of(german, whole, parts), whole));
        assertNull("they were what was chosen", OnlineSubtitles.foreignParts(context, List.of(parts), parts));
        assertNull(OnlineSubtitles.foreignParts(context, List.of(german, whole), whole));
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(ForeignPartsOverlay.KEY, false)
            .commit();
        assertNull("switched off", OnlineSubtitles.foreignParts(context, List.of(parts, whole), whole));
    }

    /** So the player and the search beside the film know the file for what it is. */
    @Test
    public void theFileSaysWhatItIs()
    {
        assertEquals("forced.en", OnlineSubtitles.subtitleLanguage(parts));
        assertEquals("en", OnlineSubtitles.subtitleLanguage(whole));
    }
}
