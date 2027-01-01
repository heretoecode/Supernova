package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.view.KeyEvent;
import androidx.preference.PreferenceManager;
import java.util.concurrent.ExecutorService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * #386 (R457): rewind, fast forward and a place picked on a phone do in the player what the remote's own keys do, and
 * the phone is told where the film is.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R457FromAPhoneTest
{
    private final Context app = RuntimeEnvironment.getApplication();
    private final PlayerService service = new PlayerService();
    private final PlayerService before = PlayerService.sPlayerService;
    private final Player player = mock(Player.class);

    @Before
    public void aFilmPlays()
    {
        ReflectionHelpers.callInstanceMethod(service, "attachBaseContext", ClassParameter.from(Context.class, app));
        PlayerService.sPlayerService = service;
        when(player.canSeekBackward()).thenReturn(true);
        when(player.canSeekForward()).thenReturn(true);
        when(player.isPlaying()).thenReturn(true);
        when(player.getDuration()).thenReturn(600_000);
        when(player.getCurrentPosition()).thenReturn(60_000);
        ReflectionHelpers.setField(service, "mPlayer", player);
        service.mPlayerState = PlayerService.PlayerState.PLAYING;
    }

    @After
    public void close()
    {
        service.playbackLimits().close();
        PlayerService.sPlayerService = before;
        ReflectionHelpers.<ExecutorService>getField(service, "playerEpisodeWorker").shutdownNow();
    }

    private MediaSession.Callback fromTheSystem()
    {
        ReflectionHelpers.callInstanceMethod(service, "setNowPlayingCard");
        Object session = ReflectionHelpers.getField(service, "mSession");
        Object handler = ReflectionHelpers.getField(session, "mCallback");
        return ReflectionHelpers.getField(handler, "mCallback");
    }

    @Test
    public void rewindAndFastForwardAreTheRemotesSteps()
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(PlayerChoices.JUMP_BACK, "10")
            .putString(PlayerChoices.JUMP_FORWARD, "30")
            .commit();
        MediaSession.Callback commands = fromTheSystem();
        commands.onRewind();
        verify(player).seekTo(50_000);
        commands.onFastForward();
        verify(player).seekTo(90_000);
        commands.onSeekTo(200_000);
        verify(player).seekTo(200_000);
    }

    @Test
    public void neverPastEitherEnd()
    {
        MediaSession.Callback commands = fromTheSystem();
        when(player.getCurrentPosition()).thenReturn(3_000);
        commands.onRewind();
        verify(player).seekTo(0);
        when(player.getCurrentPosition()).thenReturn(599_000);
        commands.onFastForward();
        verify(player).seekTo(599_999);
    }

    @Test
    public void aStreamThatCannotBeMovedStaysWhereItIs()
    {
        when(player.canSeekBackward()).thenReturn(false);
        MediaSession.Callback commands = fromTheSystem();
        commands.onRewind();
        commands.onSeekTo(5_000);
        verify(player, never()).seekTo(anyInt());
        assertEquals(0, service.getAvailableActions() & PlaybackState.ACTION_REWIND);
    }

    @Test
    public void thePhoneIsOfferedThemAndToldWhereTheFilmIs()
    {
        fromTheSystem();
        ReflectionHelpers.callInstanceMethod(service, "updateNowPlayingState");
        long wanted = PlaybackState.ACTION_REWIND | PlaybackState.ACTION_FAST_FORWARD | PlaybackState.ACTION_SEEK_TO;
        assertEquals(wanted, service.getAvailableActions() & wanted);
        assertEquals(60_000, service.fromAPhone.position());
        service.mPlayerState = PlayerService.PlayerState.PREPARING;
        assertEquals(PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                     service.fromAPhone.position());
    }

    /** What the inspector's check sends: a media key, which Android turns into the command above. */
    @Test
    public void theKeyIsLeftToAndroidToTurnIntoTheCommand()
    {
        Intent key = new Intent(Intent.ACTION_MEDIA_BUTTON)
            .putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_REWIND));
        boolean taken = ReflectionHelpers.callInstanceMethod(service, "handleMediaButton",
                                                             ClassParameter.from(Intent.class, key));
        assertTrue("Android sends onRewind for it, as the session offers it", !taken);
    }
}
