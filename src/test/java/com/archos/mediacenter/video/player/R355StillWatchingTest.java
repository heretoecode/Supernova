package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.media.session.MediaSession;
import android.os.Looper;
import android.view.KeyEvent;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * R355: "Still watching?" by time counts from the last press, whichever part of the player takes it, and a film played
 * with the episodes choice asks after three hours and is never counted as one of the episodes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, manifest = Config.NONE, sdk = 30)
public class R355StillWatchingTest
{
    private final Context app = RuntimeEnvironment.getApplication();
    private final PlayerService service = new PlayerService();
    private final PlayerService before = PlayerService.sPlayerService;

    @Before
    public void somethingPlays()
    {
        ReflectionHelpers.callInstanceMethod(service, "attachBaseContext", ClassParameter.from(Context.class, app));
        PlayerService.sPlayerService = service;
    }

    @After
    public void close()
    {
        service.playbackLimits().close();
        PlayerService.sPlayerService = before;
        ReflectionHelpers.<ExecutorService>getField(service, "playerEpisodeWorker").shutdownNow();
    }

    private void playing(boolean episode)
    {
        VideoDbInfo info = new VideoDbInfo();
        info.isShow = episode;
        ReflectionHelpers.setField(service, "mVideoInfo", info);
    }

    private void chosen(int episodes, int minutes)
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putBoolean(PlaybackLimits.KEY_COUNT_EPISODES, episodes > 0)
            .putInt(PlaybackLimits.KEY_EPISODES, episodes)
            .putInt(PlaybackLimits.KEY_IDLE_MINUTES, minutes)
            .commit();
    }

    private static void passes(int minutes)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(minutes));
    }

    /** A key as the player's screen gets it: here with the "It didn't open" panel up, which takes every key. */
    private static void press(int key)
    {
        PlayerActivity activity = mock(PlayerActivity.class);
        when(activity.dispatchKeyEvent(any())).thenCallRealMethod();
        OpenFailurePanel panel = mock(OpenFailurePanel.class);
        when(panel.handleKey(any())).thenReturn(true);
        ReflectionHelpers.setField(activity, "mOpenFailure", panel);
        assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
    }

    private MediaSession.Callback fromTheSystem()
    {
        ReflectionHelpers.callInstanceMethod(service, "setNowPlayingCard");
        Object session = ReflectionHelpers.getField(service, "mSession");
        Object handler = ReflectionHelpers.getField(session, "mCallback");
        return ReflectionHelpers.getField(handler, "mCallback");
    }

    @Test
    public void anyPressStartsTheTimeAgain()
    {
        playing(false);
        chosen(0, 120);
        PlaybackLimits limits = service.playbackLimits();
        passes(119);
        press(KeyEvent.KEYCODE_VOLUME_UP);
        passes(119);
        assertFalse("pressed two hours less a minute ago", limits.questionPending());
        passes(1);
        assertTrue("nothing pressed for two hours", limits.questionPending());
        assertEquals(2, limits.quietHours());
    }

    @Test
    public void playAndPauseFromElsewhereCountAsPresses()
    {
        playing(false);
        chosen(0, 120);
        PlaybackLimits limits = service.playbackLimits();
        MediaSession.Callback commands = fromTheSystem();
        passes(119);
        commands.onPause();
        passes(119);
        commands.onPlay();
        passes(119);
        commands.onMediaButtonEvent(new Intent(Intent.ACTION_MEDIA_BUTTON)
            .putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
        passes(119);
        assertFalse(limits.questionPending());
        passes(1);
        assertTrue(limits.questionPending());
    }

    @Test
    public void aFilmWithTheEpisodesChoiceAsksAfterThreeHours()
    {
        playing(false);
        chosen(2, 0);
        PlaybackLimits limits = service.playbackLimits();
        for (int films = 0; films < 4; films++)
            assertTrue("a film is not an episode", limits.allowAutoAdvance());
        passes(179);
        assertFalse(limits.questionPending());
        passes(1);
        assertTrue("three hours", limits.questionPending());
        assertEquals(3, limits.quietHours());
    }

    @Test
    public void episodesAreStillCounted()
    {
        playing(true);
        chosen(2, 0);
        PlaybackLimits limits = service.playbackLimits();
        passes(300);
        assertFalse("no time was chosen", limits.questionPending());
        assertTrue(limits.allowAutoAdvance());
        assertFalse("the second in a row asks", limits.allowAutoAdvance());
        assertTrue(limits.questionPending());
        assertEquals("the episodes were counted, not the hours", 0, limits.quietHours());
    }
}
