package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.introdb.IntroSegments;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** #367: the finer choices of Settings › Playback, as the player reads them. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PlayerChoicesTest
{
    private static final long HOUR = 3_600_000;

    private final Context context = RuntimeEnvironment.getApplication();
    private final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

    private void choose(String key, String value)
    {
        prefs.edit().putString(key, value).commit();
    }

    @Test
    public void untilAskedItPlaysAsItAlwaysHas()
    {
        assertTrue(PlayerChoices.showsEndTime(context));
        assertEquals(10_000, PlayerChoices.jumpMs(context, -1));
        assertEquals(10_000, PlayerChoices.jumpMs(context, 1));
        assertEquals(0, PlayerChoices.ratePauseMs(context));
        assertEquals(0, PlayerChoices.pictureFormat(prefs));
        assertEquals(0, PlayerChoices.watchedShare(prefs));
        assertTrue(PlayerChoices.nextByItself(prefs));
        assertEquals(30_000, PlayerChoices.nextBeforeMs(context));
    }

    @Test
    public void leftAndRightEachGoTheirOwnWay()
    {
        choose(PlayerChoices.JUMP_FORWARD, "30");
        assertEquals(30_000, PlayerChoices.jumpMs(context, 1));
        assertEquals(10_000, PlayerChoices.jumpMs(context, -1));
    }

    @Test
    public void playTheNextEpisodeIsThePlayMode()
    {
        PlayerChoices.setNextByItself(prefs, false);
        assertEquals(PlayerChoices.ONE_ONLY, prefs.getInt(PlayerChoices.PLAY_MODE, -1));
        assertFalse(PlayerChoices.nextByItself(prefs));
        PlayerChoices.setNextByItself(prefs, true);
        assertEquals(PlayerChoices.ONE_AFTER_ANOTHER, prefs.getInt(PlayerChoices.PLAY_MODE, -1));
        prefs.edit().putInt(PlayerChoices.PLAY_MODE, 2).commit();
        assertFalse("one that repeats is not one after another", PlayerChoices.nextByItself(prefs));
    }

    @Test
    public void whatIsWatchedIsWhatIsChosen()
    {
        long credits = HOUR - 60_000;
        assertNull("the credits are known, and not there yet",
                   CreditsWatched.counted(credits - 1, credits, HOUR, 0));
        assertEquals("in_credits", CreditsWatched.counted(credits, credits, HOUR, 0));
        assertNull(CreditsWatched.counted(HOUR * 89 / 100, -1, HOUR, 0));
        assertEquals("nobody knows the credits: nine tenths", "near_end",
                     CreditsWatched.counted(HOUR * 90 / 100, -1, HOUR, 0));
        assertEquals("near_end", CreditsWatched.counted(HOUR * 85 / 100, credits, HOUR, 85));
        assertNull("a share is a share, credits or no credits",
                   CreditsWatched.counted(HOUR * 94 / 100, HOUR * 92 / 100, HOUR, 95));
        assertNull(CreditsWatched.counted(0, -1, HOUR, 85));
    }

    @Test
    public void aPlayerThatIsntOursCountsTheSame()
    {
        assertFalse(PlayerChoices.watchedElsewhere(context, 89));
        assertTrue(PlayerChoices.watchedElsewhere(context, 90));
        choose(PlayerChoices.WATCHED_AT, "85");
        assertTrue(PlayerChoices.watchedElsewhere(context, 85));
        choose(PlayerChoices.WATCHED_AT, "95");
        assertFalse(PlayerChoices.watchedElsewhere(context, 94));
    }

    @Test
    public void filmsSkipByTheirOwnRulesOnlyWhenTheyHaveThem()
    {
        IntroSegments.Type intro = IntroSegments.Type.INTRO;
        choose(SegmentSkippingPolicy.key(intro), "AUTO");
        choose(SegmentSkippingPolicy.filmKey(intro), "COUNT");
        assertEquals(SegmentSkippingPolicy.Mode.AUTO, SegmentSkippingPolicy.mode(prefs, intro, true));
        prefs.edit().putBoolean(SegmentSkippingPolicy.FILMS, true).commit();
        assertEquals(SegmentSkippingPolicy.Mode.COUNT, SegmentSkippingPolicy.mode(prefs, intro, true));
        assertEquals(SegmentSkippingPolicy.Mode.AUTO, SegmentSkippingPolicy.mode(prefs, intro, false));
        assertEquals("a film isn't binge-watched", SegmentSkippingPolicy.Mode.PROMPT,
                     SegmentSkippingPolicy.mode(prefs, IntroSegments.Type.RECAP, true));
        assertTrue(SegmentSkippingPolicy.prompt(SegmentSkippingPolicy.Mode.COUNT, true));
        assertFalse(SegmentSkippingPolicy.auto(SegmentSkippingPolicy.Mode.COUNT, intro, true));
    }

    private static VideoDbInfo video(boolean show, String id)
    {
        VideoDbInfo video = new VideoDbInfo(Uri.parse("file:///fixture/Made Up.mkv"));
        video.id = 7;
        video.isShow = show;
        video.scraperShowId = show ? id : null;
        video.scraperMovieId = show ? null : id;
        return video;
    }

    @Test
    public void aFormatChangedInThePlayerIsThatFilmsOrThatShows()
    {
        PictureFormats.keep(context, video(true, "12"), 2);
        assertEquals("the show's next episode too", 2, PictureFormats.of(context, video(true, "12"), 0));
        assertEquals("a film of the same number isn't it", 0, PictureFormats.of(context, video(false, "12"), 0));
        assertEquals(1, PictureFormats.of(context, video(true, "13"), 1));
        PictureFormats.keep(context, video(true, "12"), 0);
        assertEquals("normal is a choice as well", 0, PictureFormats.of(context, video(true, "12"), 1));
        assertEquals(1, PictureFormats.of(context, null, 1));
    }
}
