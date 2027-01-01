// Copyright 2026 Courville Software
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.player;

import org.robolectric.util.ReflectionHelpers;

import android.app.Application;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.media.AudioDeviceCallback;
import android.view.WindowManager;
import org.mockito.ArgumentCaptor;
import android.net.Uri;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceHolder;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

import org.robolectric.RuntimeEnvironment;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.medialib.IMediaPlayer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.time.Duration;
/** Checks audio-route recovery preserves playback intent and position while rejecting stale work. */

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, manifest = Config.NONE, sdk = 30)
@LooperMode(LooperMode.Mode.PAUSED)
public class PlaybackRouteRecoveryTest {
    private Player player;
    private IMediaPlayer media;
    private Handler handler;
    private Runnable prepared;
    private Runnable refresh;
    private MockedStatic<CustomApplication> application;

    @Before
    public void setUp() throws Exception {
        // Run the real recovery methods without constructing the native renderer.
        player = mock(Player.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(player, "seekLoading", new SeekLoadingSignal());
        media = mock(IMediaPlayer.class);
        handler = new Handler(Looper.getMainLooper());
        prepared = mock(Runnable.class);
        refresh = mock(Runnable.class);
        set("mHandler", handler);
        set("mPreparedAsync", prepared);
        set("mRefreshRateCheckerAsync", refresh);
        set("mMediaPlayer", media);
        set("mUri", Uri.parse("file:///video.mkv"));
        set("mSurfaceHolder", mock(SurfaceHolder.class));
        set("mCurrentState", 5); // PLAYING
        // Supernova: the network-recovery policy a mocked Player never builds (start() asks it).
        set("networkRecovery", new NetworkRecoveryPolicy());
        set("mTargetState", 5);
        set("mMetadataReady", true);
        set("mHasAudio", true);
        set("mSessionPrepared", true);
        set("mAudioOutputSignature", "HDMI-A");
        application = mockStatic(CustomApplication.class);
        application.when(CustomApplication::getAudioOutputSignature).thenReturn("HDMI-A");
    }

    @After
    public void tearDown() {
        application.close();
    }

    /** NOVA 5057d146 (0.159.4): the surface going while the source is set leaves the release to the worker. */
    @Test
    public void surfaceLossDuringSourceSetupDefersReleaseAndRejectsLateCompletion() throws Exception {
        Uri uri = Uri.parse("content://provider/movie");
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch resume = new CountDownLatch(1);
        doAnswer(call -> {
            started.countDown();
            assertTrue(resume.await(60, TimeUnit.SECONDS));
            return null;
        }).when(media).setDataSource(null, uri);
        set("mCurrentState", 1); // PREPARING
        FutureTask<Boolean> source = new FutureTask<>(() -> player.setSourceIfCurrent(media, 0, uri, null));
        new Thread(source).start();
        try {
            assertTrue(started.await(60, TimeUnit.SECONDS));
            player.surfaceDestroyed((SurfaceHolder) get("mSurfaceHolder"));
            assertNull(get("mMediaPlayer"));
            verify(media, never()).release();
            assertFalse(player.setSourceIfCurrent(media, 0, uri, null));
        } finally {
            resume.countDown();
        }
        assertFalse(source.get(60, TimeUnit.SECONDS));
        verify(media).release();
        verify(media, never()).prepareAsync();
    }

    /** NOVA 5057d146 (0.159.4): a source already set is released at once when the surface goes. */
    @Test
    public void completedSourceIsReleasedSynchronouslyOnSurfaceLoss() throws Exception {
        set("mCurrentState", 1); // PREPARING
        assertTrue(player.setSourceIfCurrent(media, 0, Uri.parse("content://provider/movie"), null));
        player.surfaceDestroyed((SurfaceHolder) get("mSurfaceHolder"));
        verify(media).release();
    }

    /** R484 (#413): an engine that takes its time to go froze the page behind the player for a second. */
    @Test
    public void leavingThePlayerWaitsForNoEngine() throws Exception {
        CountDownLatch slow = new CountDownLatch(1);
        Thread[] released = new Thread[1];
        doAnswer(call -> {
            released[0] = Thread.currentThread();
            assertTrue(slow.await(60, TimeUnit.SECONDS));
            return null;
        }).when(media).release();
        player.beginPlaybackExit();
        try {
            player.surfaceDestroyed((SurfaceHolder) get("mSurfaceHolder"));
            assertFalse("the page goes on while the engine still goes", LastRelease.gone(0));
        } finally {
            slow.countDown();
        }
        assertTrue("and the next film waits for it", LastRelease.gone(60_000));
        assertNotSame(Looper.getMainLooper().getThread(), released[0]);
        verify(media).release();
    }

    @Test
    public void exitCancelsPendingWorkAndRejectsRecoveryWithoutReleasingSurface() throws Exception {
        set("mOpenGeneration", 7);
        handler.postDelayed(prepared, 100);
        handler.postDelayed(refresh, 100);

        player.beginPlaybackExit();
        player.beginPlaybackExit();
        player.onAudioOutputChanged();
        player.onAudioBecomingNoisy();
        player.onPrepared(media);
        player.start(PlayerController.STATE_NORMAL);
        player.openVideo();
        player.setVideoURI(Uri.parse("file:///late-source.mkv"), null);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));

        assertEquals(8, get("mOpenGeneration"));
        assertEquals(5, get("mTargetState"));
        assertSame(media, get("mMediaPlayer"));
        verifyNoInteractions(media, prepared, refresh);
        application.verifyNoInteractions();
    }

    @Test
    public void unchangedCapabilitiesDoNotReopenActivePlayer() {
        player.onAudioOutputChanged();
        verifyNoInteractions(media);
        verify(player, never()).openVideo();
    }

    @Test
    public void noisyEventStillPausesAnActiveSession() throws Exception {
        player.onAudioBecomingNoisy();
        verify(media).pause();
        assertEquals(6, get("mTargetState")); // PAUSED
    }

    @Test
    public void changedCapabilitiesPreservePlayingIntentAndPosition() throws Exception {
        assertRouteRecoveryPreservesTransport(5);
    }

    @Test
    public void changedCapabilitiesPreserveUserPauseAndPosition() throws Exception {
        assertRouteRecoveryPreservesTransport(6); // PAUSED
    }

    @Test
    public void lateHdmiDisconnectAfterRefreshTimeoutPreservesPlayback() throws Exception {
        AudioManager audio = hdmiOutputs();
        player.beginHdmiSwitch();
        configureRefreshCheck(24, 0);
        // Reproduce #2035: startup wait expires, then HDMI switches after start().
        player.checkRefreshRate();
        set("mFocusGranted", true);
        player.start(PlayerController.STATE_NORMAL);
        when(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)).thenReturn(new AudioDeviceInfo[0]);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1300));
        verify(media, never()).pause();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        verify(media, never()).pause();
        assertEquals(5, get("mTargetState"));
    }

    @Test
    public void actualHdmiUnplugDuringSwitchPausesAfterBoundedWait() throws Exception {
        AudioManager audio = hdmiOutputs();
        player.beginHdmiSwitch();
        when(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)).thenReturn(new AudioDeviceInfo[0]);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media, never()).pause();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3));
        verify(media).pause();
        assertEquals(6, get("mTargetState"));
    }

    @Test
    public void explicitPauseCancelsDeferredNoisyCheck() throws Exception {
        hdmiOutputs();
        player.beginHdmiSwitch();
        player.onAudioBecomingNoisy();
        player.pause(PlayerController.STATE_NORMAL);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        verify(media).pause();
        verify(media, never()).start();
        assertEquals(6, get("mTargetState"));
    }

    @Test
    public void exitingCancelsDeferredNoisyCheck() throws Exception {
        AudioManager audio = hdmiOutputs();
        player.beginHdmiSwitch();
        player.onAudioBecomingNoisy();
        player.beginPlaybackExit();
        when(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)).thenReturn(new AudioDeviceInfo[0]);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        verifyNoInteractions(media);
    }

    @Test
    public void repeatedModeRequestsAndNoisyEventsCannotExtendWindow() throws Exception {
        AudioManager audio = hdmiOutputs();
        player.beginHdmiSwitch();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(4));
        player.beginHdmiSwitch();
        when(audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)).thenReturn(new AudioDeviceInfo[0]);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));
        verify(media).pause();
    }

    @Test
    public void expiredSwitchCannotExcuseANewNoisyEvent() throws Exception {
        hdmiOutputs();
        player.beginHdmiSwitch();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5));
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media).pause();
    }

    @Test
    public void headphonesKeepNormalUnplugHandlingEvenWithHdmiConnected() throws Exception {
        AudioManager audio = hdmiOutputs();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_WIRED_HEADPHONES))
                .when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.beginHdmiSwitch();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.onAudioBecomingNoisy();
        verify(media).pause();
    }

    @Test
    public void finalRefreshCheckAcceptsCompletedModeSwitch() throws Exception {
        configureRefreshCheck(19, 0);
        try (MockedStatic<Toast> toasts = mockStatic(Toast.class)) {
            player.checkRefreshRate();
            assertEquals(3, get("mCurrentState")); // REFRESH_PREPARED
            toasts.verifyNoInteractions();
        }
    }

    @Test
    public void externalDisplayChangeBeforeNoisyPreservesPlayback() throws Exception {
        AudioManager audio = hdmiOutputs();
        Display display = observeDisplay();
        changeMode(display, 2, 24f);
        player.observePlaybackDisplay();
        doReturn(outputs()).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media, never()).pause();
        verify(media, never()).start();
        assertEquals(5, get("mTargetState"));
    }

    @Test
    public void noisyBeforeExternalDisplayChangeWaitsForSlowHdmiReturn() throws Exception {
        AudioManager audio = hdmiOutputs();
        Display display = observeDisplay();
        doReturn(outputs()).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.updateHdmiOutputs(); // Device callback can precede the broadcast too.
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        changeMode(display, 2, 24f);
        player.observePlaybackDisplay();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media, never()).pause();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250));
        verify(media, never()).pause();
        assertEquals(5, get("mTargetState"));
    }

    @Test
    public void hdmiReturnWithoutDisplayChangeStillPauses() throws Exception {
        AudioManager audio = hdmiOutputs();
        observeDisplay();
        doReturn(outputs()).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.onAudioBecomingNoisy();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media).pause();
    }

    @Test
    public void unrelatedDisplayNotificationDoesNotConfirmSwitch() throws Exception {
        hdmiOutputs();
        observeDisplay();
        player.onAudioBecomingNoisy();
        player.observePlaybackDisplay(); // Brightness/state changed, mode did not.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media).pause();
    }

    @Test
    public void repeatedExternalChangesCannotExtendPendingDeadline() throws Exception {
        AudioManager audio = hdmiOutputs();
        Display display = observeDisplay();
        player.onAudioBecomingNoisy();
        long started = android.os.SystemClock.uptimeMillis();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        changeMode(display, 2, 24f);
        player.observePlaybackDisplay();
        doReturn(outputs()).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.updateHdmiOutputs();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        changeMode(display, 3, 25f);
        player.observePlaybackDisplay();
        player.onAudioBecomingNoisy();
        assertEquals(started + 5000, get("mHdmiSwitchDeadline"));
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3));
        verify(media).pause();
    }

    @Test
    public void privateOutputDisconnectDuringProtectedSwitchPausesImmediately() throws Exception {
        AudioManager audio = hdmiOutputs();
        player.beginHdmiSwitch();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
                .when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.updateHdmiOutputs();
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        player.updateHdmiOutputs();
        player.onAudioBecomingNoisy();
        verify(media).pause();
    }

    @Test
    public void delayedModeChangeAfterExplicitPauseCannotResumeOrArmRecovery() throws Exception {
        hdmiOutputs();
        Display display = observeDisplay();
        player.onAudioBecomingNoisy();
        player.pause(PlayerController.STATE_NORMAL);
        changeMode(display, 2, 24f);
        player.observePlaybackDisplay();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        verify(media).pause();
        verify(media, never()).start();
        assertEquals(0L, get("mHdmiSwitchDeadline"));
    }

    @Test
    public void queueTransitionKeepsFocusUntilSessionEnds() throws Exception {
        AudioManager audio = mock(AudioManager.class);
        android.media.AudioFocusRequest request = mock(android.media.AudioFocusRequest.class);
        set("mAudioManager", audio);
        set("mAudioFocusRequest", request);
        set("mFocusGranted", true);
        set("mResumeCtx", mock(Player.class.getDeclaredField("mResumeCtx").getType()));

        player.stopPlayback(true);
        verify(media).release();
        verifyNoInteractions(audio);
        assertEquals(true, get("mFocusGranted"));

        player.stopPlayback();
        verify(audio).abandonAudioFocusRequest(request);
        assertEquals(false, get("mFocusGranted"));
    }

    @Test
    public void transientFocusLossBetweenEpisodesWaitsForGain() throws Exception {
        set("mUri", null);
        set("mHasAudio", false);
        set("mSessionPrepared", false);
        set("mTargetState", 0);
        set("mFocusListener", mock(AudioManager.OnAudioFocusChangeListener.class));
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);

        set("mHasAudio", true);
        set("mSessionPrepared", true);
        player.startAfterPrepare();
        verify(media, never()).start();
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        verify(media).start();
    }

    @Test
    public void permanentLossBetweenEpisodesRequiresExplicitPlay() throws Exception {
        set("mUri", null);
        set("mHasAudio", false);
        set("mSessionPrepared", false);
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        set("mSessionPrepared", true);
        set("mHasAudio", true);
        player.startAfterPrepare();
        verify(media, never()).start();
        assertTrue(player.isPauseRequested());
    }

    @Test
    public void focusSuspensionIsNotUndoneByHdmiRecovery() throws Exception {
        hdmiOutputs();
        player.beginHdmiSwitch();
        player.onAudioBecomingNoisy();
        set("mFocusSuspended", true);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        verifyNoInteractions(media);
        assertEquals(0L, get("mHdmiSwitchDeadline"));
    }

    @Test
    public void silentVideoIgnoresNoisyEvent() throws Exception {
        hdmiOutputs();
        set("mHasAudio", false);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        verifyNoInteractions(media);
    }

    @Test
    @Config(sdk = 23)
    public void externalSwitchWorksOnApi23() throws Exception {
        externalDisplayChangeBeforeNoisyPreservesPlayback();
    }

    @Test
    public void windowDisplayIsObservedBeforeDecorAttachment() throws Exception {
        hdmiOutputs();
        Window window = mock(Window.class);
        WindowManager manager = mock(WindowManager.class);
        View decor = mock(View.class);
        Display display = mock(Display.class);
        when(window.getDecorView()).thenReturn(decor);
        when(window.getWindowManager()).thenReturn(manager);
        when(manager.getDefaultDisplay()).thenReturn(display);
        changeMode(display, 1, 60f);
        player.setWindow(window);
        changeMode(display, 2, 24f);
        player.onAudioBecomingNoisy();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        verify(media, never()).pause();
        assertEquals(true, get("mHdmiSwitchConfirmed"));
    }

    @Test
    public void callbacksFollowOnlyPlaybackDisplayAndAreUnregisteredOnRelease() throws Exception {
        AudioManager audio = hdmiOutputs();
        Display display = observeDisplay();
        Context context = mock(Context.class);
        DisplayManager manager = mock(DisplayManager.class);
        when(context.getSystemService(Context.DISPLAY_SERVICE)).thenReturn(manager);
        set("mContext", context);
        java.lang.reflect.Method start = Player.class.getDeclaredMethod("startHdmiObservation");
        start.setAccessible(true);
        start.invoke(player);
        ArgumentCaptor<DisplayManager.DisplayListener> displayListener =
                ArgumentCaptor.forClass(DisplayManager.DisplayListener.class);
        ArgumentCaptor<AudioDeviceCallback> audioListener = ArgumentCaptor.forClass(AudioDeviceCallback.class);
        verify(manager).registerDisplayListener(displayListener.capture(), same(handler));
        verify(audio).registerAudioDeviceCallback(audioListener.capture(), same(handler));
        changeMode(display, 2, 24f);
        displayListener.getValue().onDisplayChanged(99);
        assertEquals(0L, get("mHdmiSwitchDeadline"));
        displayListener.getValue().onDisplayChanged(0);
        assertEquals(true, get("mHdmiSwitchConfirmed"));
        doReturn(outputs()).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        audioListener.getValue().onAudioDevicesRemoved(outputs(AudioDeviceInfo.TYPE_HDMI));
        assertEquals(false, get("mHdmiOnlyOutput"));
        doNothing().when(player).stopPlayback(); // Avoid unrelated native teardown in this harness.
        player.releasePlayer();
        player.releasePlayer();
        verify(manager).unregisterDisplayListener(displayListener.getValue());
        verify(audio).unregisterAudioDeviceCallback(audioListener.getValue());
    }

    private Display observeDisplay() throws Exception {
        Window window = mock(Window.class);
        View decor = mock(View.class);
        Display display = mock(Display.class);
        when(window.getDecorView()).thenReturn(decor);
        when(decor.getDisplay()).thenReturn(display);
        when(display.getDisplayId()).thenReturn(0);
        changeMode(display, 1, 60f);
        set("mWindow", window);
        player.observePlaybackDisplay();
        return display;
    }

    private void playing(AudioManager audio) throws Exception {
        set("mAudioManager", audio);
        set("mFocusGranted", true);
        set("mFocusListener", mock(AudioManager.OnAudioFocusChangeListener.class));
    }

    /** #388: another sound for a moment pauses the film and gives it back; one that stays does not. */
    @Test
    public void anotherSoundPausesAndOnlyAPassingOneGivesTheFilmBack() throws Exception {
        playing(mock(AudioManager.class));
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        verify(media).pause();
        assertEquals("the film still means to play", 5, get("mTargetState"));
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        verify(media).start();

        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS);
        verify(media, times(2)).pause();
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        verify(media, times(1)).start();
        assertTrue(player.isPauseRequested());
    }

    @Test
    public void aFilmTheOwnerPausedIsNotStartedByAnotherSoundEnding() throws Exception {
        playing(mock(AudioManager.class));
        set("mTargetState", 6); // PAUSED
        set("mCurrentState", 6);
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT);
        player.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN);
        verify(media, never()).start();
        verify(media, never()).pause();
    }

    /** #388: the page is told when the film starts, and a film that may not sound does not start. */
    @Test
    public void startingAndPausingTellThePage() throws Exception {
        playing(mock(AudioManager.class));
        Player.Listener page = mock(Player.Listener.class);
        set("mPlayerListener", page);
        set("mCurrentState", 6);
        player.start(PlayerController.STATE_OTHER);
        verify(page).onPlay(PlayerController.STATE_OTHER);
        player.pause(PlayerController.STATE_NORMAL);
        verify(page).onPause(PlayerController.STATE_NORMAL);

        set("mFocusGranted", false);
        set("mFocusSuspended", true);
        player.start(PlayerController.STATE_OTHER);
        verify(media, times(1)).start();
        verify(page, times(1)).onPlay(anyInt());
    }

    /** #388: the TV's new rate is waited for as often as it was told to, and then the film starts anyway. */
    @Test
    public void aRateTheTvNeverReachesIsWaitedForAndThenGivenUp() throws Exception {
        configureRefreshCheck(4, 2);
        try (MockedStatic<Toast> toasts = mockStatic(Toast.class)) {
            toasts.when(() -> Toast.makeText(any(), anyInt(), anyInt())).thenReturn(mock(Toast.class));
            player.checkRefreshRate();
            player.checkRefreshRate();
            assertEquals("still waiting", 2, get("mCurrentState"));
            assertEquals(0, get("numberRetries"));
            toasts.verifyNoInteractions();
            player.checkRefreshRate();
            assertEquals("the film starts", 3, get("mCurrentState"));
            toasts.verify(() -> Toast.makeText(any(), anyInt(), anyInt()));
        }
    }

    private void changeMode(Display display, int modeId, float rate) throws Exception {
        Display.Mode mode = Display.Mode.class.getDeclaredConstructor(int.class, int.class, int.class, float.class)
                .newInstance(modeId, 1920, 1080, rate);
        when(display.getMode()).thenReturn(mode);
        when(display.getRefreshRate()).thenReturn(rate);
    }

    private void configureRefreshCheck(int modeId, int retries) throws Exception {
        Window window = mock(Window.class);
        View decor = mock(View.class);
        Display display = mock(Display.class);
        Display.Mode mode = Display.Mode.class.getDeclaredConstructor(int.class, int.class, int.class, float.class)
                .newInstance(modeId, 1920, 1080, 24f);
        when(window.getDecorView()).thenReturn(decor);
        when(decor.getDisplay()).thenReturn(display);
        when(display.getMode()).thenReturn(mode);
        when(display.getRefreshRate()).thenReturn(24f);
        set("mContext", RuntimeEnvironment.getApplication());
        set("mWindow", window);
        set("mWaitForNewRate", true);
        set("wantedModeId", 19);
        set("numberRetries", retries);
        set("mCurrentState", 2); // PREPARED
        set("mVideoWidth", 1280);
        set("mVideoHeight", 544);
        set("mSurfaceController", mock(SurfaceController.class));
    }

    private AudioManager hdmiOutputs() throws Exception {
        AudioManager audio = mock(AudioManager.class);
        doReturn(outputs(AudioDeviceInfo.TYPE_HDMI)).when(audio).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        set("mAudioManager", audio);
        player.updateHdmiOutputs();
        return audio;
    }

    private AudioDeviceInfo[] outputs(int... types) {
        AudioDeviceInfo[] outputs = new AudioDeviceInfo[types.length];
        for (int i = 0; i < types.length; i++) {
            outputs[i] = mock(AudioDeviceInfo.class);
            when(outputs[i].getType()).thenReturn(types[i]);
        }
        return outputs;
    }

    private void assertRouteRecoveryPreservesTransport(int target) throws Exception {
        set("mTargetState", target);
        set("mCurrentState", target);
        when(media.getCurrentPosition()).thenReturn(12_345);
        doNothing().when(player).openVideo();
        application.when(CustomApplication::getAudioOutputSignature).thenReturn("HDMI-B");

        player.onAudioOutputChanged();

        verify(media).release();
        verify(player).openVideo();
        assertEquals(target, get("mTargetState"));
        assertEquals(12_345, get("mStopPosition"));
        assertEquals(true, get("mRestoringSession"));
        assertEquals(false, get("mMetadataReady"));

        // A second route notification during replacement preparation must wait for metadata.
        IMediaPlayer replacement = mock(IMediaPlayer.class);
        set("mMediaPlayer", replacement);
        set("mCurrentState", 1); // PREPARING
        application.when(CustomApplication::getAudioOutputSignature).thenReturn("HDMI-C");
        player.onAudioOutputChanged();
        verifyNoInteractions(replacement);
        verify(player, times(1)).openVideo();
    }

    private void set(String name, Object value) throws Exception {
        field(name).set(player, value);
    }

    private Object get(String name) throws Exception {
        return field(name).get(player);
    }

    private Field field(String name) throws Exception {
        Field field = Player.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
