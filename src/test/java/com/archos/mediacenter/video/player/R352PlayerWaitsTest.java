package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.medialib.IMediaPlayer;
import java.time.Duration;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * R352: the player's loading ring shows while a seek, a slow line or a broken connection keeps the film waiting.
 * R353: a film that ran out and stopped to fill up is written down, so How Your Connections Did can count it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, manifest = Config.NONE, sdk = 30)
public class R352PlayerWaitsTest
{
    private final PlayerService service = new PlayerService();
    private final Player player = mock(Player.class);
    private final PlayerService.PlayerFrontend screen = mock(PlayerService.PlayerFrontend.class);
    private MockedStatic<Diagnostics> diary;
    private boolean playing = true;
    private Object seek;
    private long dryMs;
    private long position = 60_000;
    private Boolean reopening;

    @Before
    public void aFilmPlays()
    {
        diary = mockStatic(Diagnostics.class);
        ReflectionHelpers.setField(service, "mPlayer", player);
        ReflectionHelpers.setField(service, "mPlayerFrontend", screen);
        service.mPlayerState = PlayerService.PlayerState.PLAYING;
        when(player.look(anyBoolean(), anyBoolean())).thenAnswer(asked -> {
            playing = asked.getArgument(0);
            reopening = asked.getArgument(1);
            return new PlaybackWait.Look(playing, seek, reopening, dryMs, position);
        });
    }

    @After
    public void close()
    {
        PlaybackWaitWatch watch = ReflectionHelpers.getField(service, "waitWatch");
        watch.end();
        diary.close();
    }

    private void passes(long ms)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    private void plays(int halfSeconds)
    {
        for (int i = 0; i < halfSeconds; i++)
        {
            position += 500;
            passes(500);
        }
    }

    private void written(String event, int times)
    {
        diary.verify(() -> Diagnostics.event(eq(event), any(Object[].class)), times(times));
    }

    @Test
    public void aSeekThatTakesItsTimeShowsTheRingUntilItsPictureIsThere()
    {
        service.onPlay(PlayerController.STATE_NORMAL);
        plays(4);
        verify(screen, never()).onWaiting(anyBoolean());
        seek = new Object();
        position = 900_000;
        service.onSeekStart(900_000);
        passes(400);
        verify(screen, never()).onWaiting(anyBoolean());
        passes(300);
        verify(screen).onWaiting(true);
        seek = null;
        passes(200);
        verify(screen).onWaiting(false);
        written("playback_buffering_start", 0);
    }

    @Test
    public void aFilmThatRanOutIsShownAndCountedOnce()
    {
        service.onPlay(PlayerController.STATE_NORMAL);
        plays(6);
        for (int i = 1; i <= 30; i++)
        {
            dryMs = 100L * i;
            passes(100);
        }
        verify(screen).onWaiting(true);
        written("playback_buffering_start", 1);
        written("playback_buffering_end", 0);
        assertFalse("its own stop isn't taken for a broken connection", reopening);
        dryMs = 0;
        plays(4);
        verify(screen).onWaiting(false);
        written("playback_buffering_start", 1);
        written("playback_buffering_end", 1);
    }

    @Test
    public void aBrokenConnectionCountsAsOneStopWithItsRing()
    {
        service.onPlay(PlayerController.STATE_NORMAL);
        plays(4);
        for (int i = 1; i <= 15; i++)
        {
            dryMs = 100L * i;
            passes(100);
        }
        // The read fails at last: the player opens the film again and says so itself.
        service.seekThumbnailBuffering(true);
        dryMs = 0;
        service.mPlayerState = PlayerService.PlayerState.PREPARING;
        passes(5_000);
        verify(screen).onWaiting(true);
        verify(screen, never()).onWaiting(false);
        service.mPlayerState = PlayerService.PlayerState.PLAYING;
        service.seekThumbnailBuffering(false);
        service.onPlay(PlayerController.STATE_OTHER);
        plays(4);
        verify(screen).onWaiting(false);
        written("playback_buffering_start", 1);
        written("playback_buffering_end", 1);
    }

    @Test
    public void aPausedFilmIsLeftAlone()
    {
        service.onPlay(PlayerController.STATE_NORMAL);
        plays(4);
        service.mPlayerState = PlayerService.PlayerState.PAUSED;
        dryMs = 5_000;
        passes(1_000);
        clearInvocations(player);
        passes(60_000);
        verifyNoInteractions(player);
        verify(screen, never()).onWaiting(anyBoolean());
    }

    @Test
    public void theRingGoesWithTheFilm()
    {
        seek = new Object();
        service.onSeekStart(5_000);
        passes(1_000);
        verify(screen).onWaiting(true);
        // The film ended, or could not go on.
        ReflectionHelpers.callInstanceMethod(service, "closeSeekThumbnails",
                                             ReflectionHelpers.ClassParameter.from(boolean.class, false));
        verify(screen).onWaiting(false);
        clearInvocations(player);
        passes(5_000);
        verifyNoInteractions(player);
    }

    // ---- what the player says about itself ----

    private static Player real(IMediaPlayer media)
    {
        Player player = mock(Player.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(player, "seekLoading", new SeekLoadingSignal());
        ReflectionHelpers.setField(player, "mMediaPlayer", media);
        ReflectionHelpers.setField(player, "mCurrentState", 5); // PLAYING
        ReflectionHelpers.setField(player, "mUri", Uri.parse("smb://server/film.mkv"));
        when(media.getCurrentPosition()).thenReturn(61_000);
        return player;
    }

    @Test
    public void thePlayerSaysHowLongItHasHadNothingToPlay()
    {
        IMediaPlayer media = mock(IMediaPlayer.class);
        Player real = real(media);
        doReturn(new long[] {1, 32 | 1, 0, 0, 0, 0, 0, 0, 1_700}).when(real).nativeFrameMetrics();
        PlaybackWait.Look look = real.look(true, false);
        assertEquals(1_700, look.dryMs());
        assertEquals(61_000, look.positionMs());
        assertTrue(look.playing());
        assertNull(look.seek());
        assertFalse(look.reopening());
        assertTrue(real.look(true, true).reopening());
    }

    @Test
    public void aSeekIsThereUntilItsPictureIs()
    {
        IMediaPlayer media = mock(IMediaPlayer.class);
        Player real = real(media);
        doReturn(null).when(real).nativeFrameMetrics();
        int token = real.seekLoading().begin(media, 90_000, List.of());
        Object seek = real.look(true, false).seek();
        assertSame(seek, real.look(true, false).seek());
        int next = real.seekLoading().begin(media, 100_000, List.of());
        Object second = real.look(true, false).seek();
        assertTrue("each seek is a wait of its own", second != null && second != seek);
        real.seekLoading().result(media, token, SeekLoadingSignal.State.READY);
        assertSame("the first one's picture is late", second, real.look(true, false).seek());
        real.seekLoading().result(media, next, SeekLoadingSignal.State.READY);
        assertNull(real.look(true, false).seek());
    }

    /** The engine may hold whoever asks it something until a network film has been moved: the screen would freeze. */
    @Test
    public void aFilmBeingMovedIsNotAskedAnything()
    {
        IMediaPlayer media = mock(IMediaPlayer.class);
        Player real = real(media);
        ReflectionHelpers.setField(real, "mIsBusy", true);
        ReflectionHelpers.setField(real, "mStopPosition", 77_000);
        PlaybackWait.Look look = real.look(true, false);
        assertEquals(77_000, look.positionMs());
        verify(real, never()).nativeFrameMetrics();
        verify(media, never()).getCurrentPosition();
    }

    @Test
    public void theEnginesFiguresAreReadOnlyWhenTheyAreThere()
    {
        assertEquals(0, NativeFrameMonitor.nothingLeftMs(null));
        assertEquals("not that engine", 0, NativeFrameMonitor.nothingLeftMs(new long[] {1, 32, 900}));
        assertEquals("no film", 0, NativeFrameMonitor.nothingLeftMs(new long[] {0, 32, 0, 0, 0, 0, 0, 0, 900}));
        assertEquals("not told", 0, NativeFrameMonitor.nothingLeftMs(new long[] {1, 31, 0, 0, 0, 0, 0, 0, 900}));
        assertEquals(900, NativeFrameMonitor.nothingLeftMs(new long[] {1, 63, 0, 0, 0, 0, 0, 0, 900}));
    }
}
