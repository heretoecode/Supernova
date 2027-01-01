package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.archos.medialib.IMediaPlayer;
import com.archos.medialib.PlaybackReadEvents;
import com.archos.medialib.PlaybackReadGuard;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Duration;
import java.util.concurrent.Executor;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InOrder;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, manifest = Config.NONE, sdk = 30)
@LooperMode(LooperMode.Mode.PAUSED)
public class NetworkStreamRecovery156Test
{
    private Player player;
    private IMediaPlayer old;
    private NetworkRecoveryPolicy policy;
    private PlaybackReadGuard guard, replacementGuard;
    private IMediaPlayer replacement;

    @Before public void setup() throws Exception
    {
        player = mock(Player.class, CALLS_REAL_METHODS);
        old = mock(IMediaPlayer.class);
        policy = new NetworkRecoveryPolicy();
        set(player, "networkRecovery", policy);
        set(player, "networkRelease", (Executor)Runnable::run);
        set(player, "mHandler", new Handler(Looper.getMainLooper()));
        set(player, "mPreparedAsync", mock(Runnable.class));
        set(player, "mRefreshRateCheckerAsync", mock(Runnable.class));
        set(player, "mMediaPlayer", old);
        set(player, "mUri", Uri.parse("webdavs://host/video.mkv"));
        set(player, "mCurrentState", 5);
        set(player, "mTargetState", 5);
        set(player, "mMetadataReady", true);
        set(player, "mSessionPrepared", true);
        set(player, "mDuration", 100000);
        set(player, "lastShownPosition", -1L);
        Class<?> resume = Class.forName(Player.class.getName() + "$ResumeCtx");
        Constructor<?> constructor = resume.getDeclaredConstructor(Player.class);
        constructor.setAccessible(true);
        Object resumeContext = constructor.newInstance(player);
        java.lang.reflect.Method reset = resume.getDeclaredMethod("reset");
        reset.setAccessible(true);
        reset.invoke(resumeContext);
        set(player, "mResumeCtx", resumeContext);
        when(old.getCurrentPosition()).thenReturn(42000);
        when(old.getDuration()).thenReturn(100000);
        doNothing().when(player).openVideo();
        guard = new PlaybackReadGuard(failure -> {});
        PlaybackReadEvents.register(old, guard);
    }

    @After public void cleanup()
    {
        player.beginPlaybackExit();
        guard.close();
        PlaybackReadEvents.unregister(old, guard);
        if (replacementGuard != null)
        {
            replacementGuard.close();
            PlaybackReadEvents.unregister(replacement, replacementGuard);
        }
    }

    @Test
    public void longPauseRetiresOldDecoderBeforeReopenAndCannotPlayBeforeReplacementSeekCompletes() throws Exception
    {
        player.pause(PlayerController.STATE_NORMAL);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(61));
        player.start(PlayerController.STATE_NORMAL);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        InOrder ordered = inOrder(old, player);
        ordered.verify(old).release();
        ordered.verify(player).openVideo();
        assertEquals(42000, get(player, "mStopPosition"));
        replacement = mock(IMediaPlayer.class);
        replacementGuard = new PlaybackReadGuard(failure -> {});
        PlaybackReadEvents.register(replacement, replacementGuard);
        set(player, "mMediaPlayer", replacement);
        set(player, "mCurrentState", 4);
        set(player, "mMetadataReady", true);
        Object recovery = get(player, "networkReconnect");
        assertTrue(recovery != null);
        set(recovery, "surfaceReady", true);
        set(player, "mIsBusy", true);
        player.pause(PlayerController.STATE_NORMAL);
        player.start(PlayerController.STATE_NORMAL);
        verify(replacement, never()).start();
        // R485: a stop to fill up that the report must not hold against the connection, and the time it took.
        assertTrue(player.reopensAfterPause());
        assertEquals(-1L, get(recovery, "took"));
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        player.onAllSeekComplete(replacement);
        assertEquals("until it was ready, not until its next picture was named", 2_000L, get(recovery, "took"));
        assertFalse(player.reopensAfterPause());
        verify(replacement).start();
        verify(old, never()).start();
        assertEquals(42000, get(player, "mStopPosition"));
    }

    @Test
    public void knownReadFailureReopensAtPresentationCheckpointAndRejectsObsoleteBackendCallbacks() throws Exception
    {
        set(player, "lastShownPosition", 41000L);
        set(player, "lastShownAt", android.os.SystemClock.elapsedRealtime());
        assertTrue(player.onError(old, 1001, 1000, "Idle connection dropped"));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(41000, get(player, "mStopPosition"));
        verify(old).release();
        verify(player).openVideo();
        // Released backend errors cannot fail the replacement or initiate another reopen.
        assertTrue(player.onError(old, 1001, 1000, "late"));
        verify(player).openVideo();
    }

    /** R421: one failed opening ended the film, though its server was back seconds later. */
    @Test public void aServerThatIsAwayForAMomentIsTriedAgainAtTheSamePlace() throws Exception
    {
        assertTrue(player.onError(old, 1001, 1000, "read failed"));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        Object recovery = get(player, "networkReconnect");
        for (int failed = 1; failed <= 3; failed++)
        {
            verify(player, times(failed)).openVideo();
            IMediaPlayer another = mock(IMediaPlayer.class);
            set(player, "mMediaPlayer", another);
            assertTrue(player.onError(another, 1001, 1000, "still away"));
            assertSame("the film is still awaited", recovery, get(player, "networkReconnect"));
            assertEquals(42000, get(player, "mStopPosition"));
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            verify(another).release();
            verify(player, times(failed)).openVideo();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(3_000));
        }
        verify(player, times(4)).openVideo();
        // Leaving while it is awaited ends it
        player.beginPlaybackExit();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(60));
        verify(player, times(4)).openVideo();
    }

    /** A server that says nothing at all: the opening is let go after half a minute, and the film after a minute. */
    @Test public void theFilmIsGivenUpAfterAMinute() throws Exception
    {
        Player.Listener told = mock(Player.Listener.class);
        player.setListener(told);
        doNothing().when(player).stopPlayback();
        assertTrue(player.onError(old, 1001, 1000, "read failed"));
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(59));
        verify(player, times(2)).openVideo();
        verify(told, never()).onError(anyInt(), anyInt(), any());
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        verify(told).onError(1, 0, "Network reopen/seek timed out");
        assertNull(get(player, "networkReconnect"));
    }

    @Test public void stopBeforeQueuedReopenInvalidatesRecoveryAndDoesNotRevivePlayback() throws Exception
    {
        player.onError(old, 1001, 1000, "read failed");
        player.beginPlaybackExit();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        verify(player, never()).openVideo();
        assertEquals(true, get(player, "mPlaybackEnding"));
    }

    @Test public void interruptedSeekRetainsTheLatestUserTargetInsteadOfAnOlderRenderedFrame() throws Exception
    {
        set(player, "mStopPosition", 806892);
        set(player, "mDuration", 1000000);
        when(old.getDuration()).thenReturn(1000000);
        set(player, "mIsBusy", true);
        set(player, "lastShownPosition", 730000L);
        set(player, "lastShownAt", android.os.SystemClock.elapsedRealtime());
        assertTrue(player.onError(old, 1001, 1000, "Seek read failed"));
        assertEquals(806892, get(player, "mStopPosition"));
        player.beginPlaybackExit();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    /**
     * R487 (#416): the remote's jump pauses the film, and a paused network film was held to a few kilobytes, so the
     * jump waited for data it was never given.
     */
    @Test public void aJumpIsGivenItsDataThoughTheFilmIsPausedForIt() throws Exception
    {
        set(player, "pendingJump", new PendingJump());
        player.pause(PlayerController.STATE_SEEK);
        assertEquals(false, get(guard, "paused"));
        player.pause(PlayerController.STATE_NORMAL);
        assertEquals("a pause of the owner's own holds the line", true, get(guard, "paused"));
        player.seekTo(70_000);
        assertEquals("until they jump", false, get(guard, "paused"));
        player.onAllSeekComplete(old);
        assertEquals("and it is held again once that has come", true, get(guard, "paused"));
    }

    /** R487: the engine says that the jump is done before its picture is there, and its clock names the old place. */
    @Test public void aLineOpenedAgainDuringAJumpGoesWhereTheFilmWasSent() throws Exception
    {
        set(player, "pendingJump", new PendingJump());
        player.pause(PlayerController.STATE_SEEK);
        player.seekTo(70_000);
        set(player, "mIsBusy", false);
        assertTrue(player.onError(old, 1001, 1000, "read failed"));
        assertEquals(70_000, get(player, "mStopPosition"));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        verify(player).openVideo();
        assertEquals("it is still to play on", true, get(player, "pausedForJump"));
        player.beginPlaybackExit();
    }

    /** R487: once the picture is there, or a minute after the engine gave the jump up, the film's own place counts. */
    @Test public void aJumpIsForgottenOnceItIsMade()
    {
        PendingJump jump = new PendingJump();
        assertEquals(-1, jump.target(0));
        jump.asked(70_000);
        assertEquals(70_000, jump.target(500_000));
        jump.failed(500_000);
        assertEquals(70_000, jump.target(560_000));
        assertEquals(-1, jump.target(560_001));
        jump.asked(80_000);
        jump.made();
        assertEquals(-1, jump.target(0));
    }

    @Test public void proxyFailureNotificationMustBelongToTheCurrentBackend() throws Exception
    {
        java.lang.reflect.Method callback =
            Player.class.getDeclaredMethod("playbackReadFailed", Object.class, java.io.IOException.class);
        callback.setAccessible(true);
        callback.invoke(player, new Object(), new java.io.IOException("Metadata failure"));
        verify(player, never()).openVideo();
        callback.invoke(player, old, new java.io.IOException("Playback socket closed"));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        verify(old).release();
        verify(player).openVideo();
        assertEquals(42000, get(player, "mStopPosition"));
        player.beginPlaybackExit();
    }

    private static Object get(Object owner, String name) throws Exception
    {
        Field field = owner.getClass() == Player.class ? Player.class.getDeclaredField(name) : field(owner, name);
        field.setAccessible(true);
        return field.get(owner);
    }
    private static void set(Object owner, String name, Object value) throws Exception
    {
        Field field = field(owner, name);
        field.setAccessible(true);
        field.set(owner, value);
    }
    private static Field field(Object owner, String name) throws Exception
    {
        Class<?> type = owner instanceof Player ? Player.class : owner.getClass();
        return type.getDeclaredField(name);
    }
}
