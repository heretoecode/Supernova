// Copyright 2017 Archos SA
// Copyright 2020 Courville Software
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

import android.annotation.SuppressLint;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.diagnostics.ScreenRate;
import com.archos.mediacenter.video.diagnostics.PlaybackDiagnosticState;
import static com.archos.mediacenter.video.utils.CodecDiscovery.displaySupportsDoVi;
import static com.archos.mediacenter.video.utils.CodecDiscovery.displaySupportsHdr10;
import static com.archos.mediacenter.video.utils.CodecDiscovery.displaySupportsHdr10Plus;
import static com.archos.mediacenter.video.utils.CodecDiscovery.displaySupportsHdrHLG;
import static com.archos.mediacenter.video.utils.CodecDiscovery.getHdrScreenCapabilities;
import static com.archos.mediacenter.video.utils.CodecDiscovery.resetHdrCapabilities;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.preference.PreferenceManager;

import android.view.Display;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.TextureView;
import android.view.View;
import android.content.pm.ActivityInfo;
import android.view.Window;
import android.view.WindowManager;
import android.view.WindowManager.LayoutParams;

import com.archos.filecorelibrary.NetworkInitialization;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.utils.CodecDiscovery;
import com.archos.mediacenter.video.utils.SubtitleFontsFolderSync;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import com.archos.medialib.IMediaPlayer;
import com.archos.medialib.LibAvos;
import com.archos.medialib.MediaFactory;
import com.archos.medialib.MediaMetadata;
import com.archos.medialib.AvosMediaPlayer;

import java.io.IOException;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.TreeSet;

import android.view.Display.Mode;
import android.widget.Toast;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Displays a video file.  The PlayerView class
 * can load images from various sources (such as resources or content
 * providers), takes care of computing its measurement from the video so that
 * it can be used in any layout manager, and provides various display options
 * such as scaling and tinting.
 */
public class Player implements IPlayerControl, IMediaPlayer.OnPreparedListener, IMediaPlayer.OnCompletionListener,
                               IMediaPlayer.OnInfoListener, IMediaPlayer.OnErrorListener,
                               IMediaPlayer.OnBufferingUpdateListener, IMediaPlayer.OnRelativePositionUpdateListener,
                               IMediaPlayer.OnSeekCompleteListener, IMediaPlayer.OnVideoSizeChangedListener,
                               SurfaceHolder.Callback, TextureView.SurfaceTextureListener
{

    private static final Logger log = LoggerFactory.getLogger(Player.class);

    @SuppressLint("StaticFieldLeak") public static Player sPlayer;
    // settable by the client
    private Uri mUri;
    private Uri mSaveUri;
    private Map<String, String> mExtraMap;
    private int mDuration;
    // Created on first use: test doubles of Player skip field initialisers.
    private SeekLoadingSignal seekLoading;
    private java.util.List<PlaybackChapters.Chapter> seekChapters = java.util.List.of();

    /** R67: the file's own chapters (for its credits chapter). */
    java.util.List<PlaybackChapters.Chapter> fileChapters()
    {
        return seekChapters;
    }

    public synchronized SeekLoadingSignal seekLoading()
    {
        if (seekLoading == null)
        {
            seekLoading = new SeekLoadingSignal();
        }
        return seekLoading;
    }


    // all possible internal states
    private static final int STATE_ERROR = -1;
    private static final int STATE_IDLE = 0;
    private static final int STATE_PREPARING = 1;
    private static final int STATE_PREPARED = 2;
    private static final int STATE_REFRESH_PREPARED = 3;
    private static final int STATE_SURFACE_PREPARED = 4;
    private static final int STATE_PLAYING = 5;
    private static final int STATE_PAUSED = 6;
    private static final int STATE_PLAYBACK_COMPLETED = 7;

    // mCurrentState is a PlayerView object's current state.
    // mTargetState is the state that a method caller intends to reach.
    // For instance, regardless the PlayerView object's current state,
    // calling pause() intends to bring the object to a target state
    // of STATE_PAUSED.
    private int mCurrentState = STATE_IDLE;
    private int mTargetState = STATE_IDLE;
    private final PlaybackDiagnosticState playbackDiagnostics = new PlaybackDiagnosticState();

    private static final int SCREEN_ON_FLAGS = (WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                                                //| WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
                                                //| WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
    );

    // All the stuff we need for playing and showing a video
    private Context mContext = null;
    private SurfaceController mSurfaceController;
    private SurfaceHolder mSurfaceHolder;
    private SurfaceTexture mVideoTexture;
    private Surface mUISurface;
    private int mSurfaceWidth;
    private int mSurfaceHeight;
    private IMediaPlayer mMediaPlayer;

    /** Main-thread snapshot. JNI takes a nonblocking lifecycle lease; null means unknown. */
    public long[] nativeFrameMetrics()
    {
        return mMediaPlayer instanceof AvosMediaPlayer ? ((AvosMediaPlayer)mMediaPlayer).frameMetrics() : null;
    }

    public String initializedNativeDecoder()
    {
        return mMediaPlayer instanceof AvosMediaPlayer ? ((AvosMediaPlayer)mMediaPlayer).initializedDecoder() : null;
    }

    private volatile int mOpenGeneration;
    /** NOVA 5057d146: the player whose source is being set; guarded by this, only before a surface is attached. */
    private IMediaPlayer mSettingSource;
    private boolean mSessionPrepared;
    private boolean mRestoringSession;
    private boolean mMetadataReady;
    private boolean mHasAudio;
    private boolean mPlaybackEnding;
    private SurfaceTexture mDisplayTexture;
    private int mFocusEpoch;
    private AudioManager.OnAudioFocusChangeListener mFocusListener;
    private boolean mFocusGranted;
    private boolean mFocusSuspended;
    private boolean mResumeAfterFocusLoss;
    private String mAudioOutputSignature;

    private int mVideoWidth;
    private int mVideoHeight;
    private double mVideoAspect;
    private boolean mCanPause;
    private boolean mCanSeekBack;
    private boolean mCanSeekForward;
    private volatile boolean mIsLocalVideo;

    private boolean mWaitForNewRate;
    private final int NUMBER_RETRIES = 5;
    private int numberRetries = NUMBER_RETRIES;
    private static final float REFRESH_RATE_EPSILON = 0.01f;
    // NOVA 567d53bb (N7): a refresh-rate request can finish after the start-up wait and briefly remove HDMI audio.
    private static final long HDMI_SWITCH_WINDOW_MS = 5000;
    private static final long HDMI_AUDIO_SETTLE_MS = 2000;
    private long mHdmiSwitchDeadline;
    // Step 5 (NOVA a9a5e04): the TV changing refresh rate by itself is recognised too.
    private long mHdmiSwitchStartedAt;
    private boolean mHdmiSwitchConfirmed;
    private boolean mHdmiNoisyPending;
    private boolean mHdmiOnlyOutput;
    private boolean mPrivateAudioOutput;
    private long mHdmiDisconnectedUntil;
    private long mPrivateDisconnectedUntil;
    private android.hardware.display.DisplayManager mDisplayManager;
    private android.hardware.display.DisplayManager.DisplayListener mPlaybackDisplayListener;
    private android.media.AudioDeviceCallback mPlaybackAudioDeviceCallback;
    private int mObservedDisplayId = -1;
    private int mObservedModeId;
    private float mObservedRefreshRate;
    private Runnable mDeferredNoisyCheck;
    private int wantedModeId;
    private Window mWindow;
    private AudioManager mAudioManager;
    private AudioFocusRequest mAudioFocusRequest = null;
    private static float mCurrentRefreshRate = 0.0f;
    private static float mCurrentFps = 0.0f;

    private VideoEffectRenderer mEffectRenderer;
    private SubtitleEngine mSubtitleEngine; // NEW: The native subtitle engine

    /*
     * Archos
     */
    private Listener mPlayerListener;
    private VideoMetadata mVideoMetadata;
    private boolean mIsBusy;
    private int mBufferPosition;
    private int mRelativePosition;
    private int mStopPosition;
    private int mSaveStopPosition;
    private final PendingJump pendingJump = new PendingJump();
    /** Paused by the remote's own jump, which plays on by itself once the jump is made (R487). */
    private boolean pausedForJump;
    private final NetworkRecoveryPolicy networkRecovery = new NetworkRecoveryPolicy();
    private Recovery networkReconnect, reconnectAwaitingFrame;
    private boolean networkDisconnected;
    private long lastShownPosition = -1, lastShownAt;
    private static final java.util.concurrent.Executor NETWORK_RELEASE =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> new Thread(r, "SupernovaNetworkRelease"));

    private java.util.concurrent.Executor networkRelease = NETWORK_RELEASE;

    private static final class Recovery
    {
        final String id = java.util.UUID.randomUUID().toString();
        final String cause, positionQuality;
        final long started, idle;
        long took = -1;
        int target;
        int playState = PlayerController.STATE_OTHER;
        boolean positioned, surfaceReady;
        Runnable timeout;
        Recovery(String cause, String quality, int target, long idle)
        {
            this.cause = cause;
            this.positionQuality = quality;
            this.target = target;
            this.idle = idle;
            started = SystemClock.elapsedRealtime();
        }
    }

    private boolean networkSource()
    {
        if (mUri == null)
            return false;
        String scheme = mUri.getScheme();
        return scheme != null && !"file".equalsIgnoreCase(scheme) && !"content".equalsIgnoreCase(scheme);
    }

    private void reconnectEvent(Recovery request, String result)
    {
        Diagnostics.event("stream_reconnect", "operation_id", request.id, "source_kind", Diagnostics.sourceType(mUri),
                          "idle_ms", request.idle, "cause", request.cause, "recovery_ms",
                          request.took < 0 ? SystemClock.elapsedRealtime() - request.started : request.took, "result", result, "checkpoint_ms",
                          request.target, "position_quality", request.positionQuality);
    }

    private void cancelReconnect(String result)
    {
        Recovery request = networkReconnect;
        networkReconnect = null;
        reconnectAwaitingFrame = null;
        if (networkRecovery != null)
            networkRecovery.finished();
        if (request != null)
        {
            mHandler.removeCallbacks(request.timeout);
            reconnectEvent(request, result);
            if (Player.sPlayer == this && PlayerService.sPlayerService != null)
                PlayerService.sPlayerService.seekThumbnailBuffering(false);
        }
    }

    private void reconnectReady()
    {
        Recovery request = networkReconnect;
        if (request == null || !request.positioned || !request.surfaceReady || mIsBusy)
            return;
        mHandler.removeCallbacks(request.timeout);
        // R485: the engine may name its first picture much later, so this is where the time ends.
        request.took = SystemClock.elapsedRealtime() - request.started;
        reconnectEvent(request, mTargetState == STATE_PAUSED ? "ready_paused" : "ready");
        networkReconnect = null;
        reconnectAwaitingFrame = request;
        networkRecovery.finished();
        if (PlayerService.sPlayerService != null)
            PlayerService.sPlayerService.seekThumbnailBuffering(false);
    }

    /**
     * What the film waits for at this moment (R352, R353). A network film that is being moved isn't asked anything:
     * the engine may hold the caller until the move is done.
     */
    PlaybackWait.Look look(boolean playing, boolean reopening)
    {
        SeekLoadingSignal.Snapshot seek = seekLoading().current();
        boolean asked = !isBusy() && isInPlaybackState();
        return new PlaybackWait.Look(playing, seek.loading() ? seek : null, reopening || networkReconnect != null,
                                     asked ? NativeFrameMonitor.nothingLeftMs(nativeFrameMetrics()) : 0,
                                     asked ? getCurrentPosition() : mStopPosition);
    }

    /** R485: the connection is opened again because the owner had paused, not because it fell behind. */
    boolean reopensAfterPause()
    {
        Recovery request = networkReconnect;
        return request != null && request.cause.startsWith("pause");
    }

    private int reconnectPlayState()
    {
        Recovery request = networkReconnect != null ? networkReconnect : reconnectAwaitingFrame;
        return request == null ? PlayerController.STATE_OTHER : request.playState;
    }

    private boolean reconnectNetwork(String cause)
    {
        return reconnectNetwork(cause, PlayerController.STATE_OTHER);
    }

    /** Test doubles skip field initialisers. */
    private PendingJump pendingJump()
    {
        return pendingJump == null ? new PendingJump() : pendingJump;
    }

    /** Where the film belongs: where it was sent, until that picture is there; else where it is. */
    private int placeToKeep()
    {
        int jump = pendingJump().target(SystemClock.elapsedRealtime());
        return jump >= 0 ? jump : getCurrentPosition();
    }

    private int retainedNetworkPosition()
    {
        PlayerService service = PlayerService.sPlayerService;
        int saved = service == null ? 0 : service.lastPlaybackCheckpoint(this);
        return saved > 0 ? saved : Math.max(0, mStopPosition);
    }

    private boolean reconnectNetwork(String cause, int playState)
    {
        if (mPlaybackEnding || !networkSource() || (!mSessionPrepared && !cause.startsWith("pause")) ||
            networkReconnect != null)
            return false;
        long now = SystemClock.elapsedRealtime();
        long idle = networkRecovery.idleMs(now);
        if (!networkRecovery.begin(now, cause.equals("read_failure") || cause.equals("backend_read_error")))
        {
            Diagnostics.event("stream_reconnect_failed", "cause", cause, "result", "retry_budget_exhausted",
                              "reason", "gave_up_after_retries: " + cause, "step", "reconnecting");
            return false;
        }
        int position;
        String quality;
        int jump = pendingJump().target(now);
        if (jump >= 0)
        {
            position = jump;
            quality = "pending_seek_target";
        }
        else if (mIsBusy || mResumeCtx.getSeek() >= 0)
        {
            position = Math.max(0, mStopPosition);
            quality = "pending_seek_target";
        }
        else if (lastShownPosition >= 0 && now - lastShownAt <= 2000)
        {
            position = (int)Math.min(Integer.MAX_VALUE, lastShownPosition);
            quality = "render_callback_playback_clock";
        }
        else
        {
            position = retainedNetworkPosition();
            quality = "retained_checkpoint";
            try
            {
                int live = Math.max(0, getCurrentPosition());
                if (live > 0 || position == 0)
                {
                    position = live;
                    quality = "playback_position_proxy";
                }
            }
            catch (RuntimeException unavailable)
            {
                Diagnostics.error("stream_reconnect_clock_unavailable", unavailable);
            }
        }
        int duration = mDuration;
        try
        {
            duration = getDuration();
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("stream_reconnect_duration_unavailable", unavailable);
        }
        if (duration > 0)
            position = Math.min(position, duration - 1);
        Recovery request = new Recovery(cause, quality, position, idle);
        request.playState = playState;
        networkReconnect = request;
        reconnectAwaitingFrame = null;
        networkRecovery.resumed();
        mStopPosition = position;
        mResumeCtx.setSeek(position);
        mRestoringSession = mSessionPrepared;
        mDuration = duration;
        networkDisconnected = false;
        reconnectEvent(request, "started");
        if (PlayerService.sPlayerService != null)
            PlayerService.sPlayerService.seekThumbnailBuffering(true);
        reopen(request, networkRecovery.delayMs());
        return true;
    }

    /**
     * The server didn't have the film when it was opened again: it may be away for a moment, so the film is opened
     * once more a little later, for a minute in all (R421). Before, one failed try ended the film.
     */
    private boolean reopenLater(int errorCode)
    {
        Recovery request = networkReconnect;
        if (request == null || mPlaybackEnding || !NetworkRecoveryPolicy.mayComeBack(errorCode))
            return false;
        if (!NetworkRecoveryPolicy.keepTrying(SystemClock.elapsedRealtime() - request.started))
            return false;
        mHandler.removeCallbacks(request.timeout);
        reconnectEvent(request, "try_failed");
        request.positioned = request.surfaceReady = false;
        mStopPosition = request.target;
        mResumeCtx.setSeek(request.target);
        mRestoringSession = mSessionPrepared;
        reopen(request, NetworkRecoveryPolicy.BETWEEN_TRIES_MS);
        return true;
    }

    /** Lets the player there is go, then opens the film anew after {@code delayMs}. */
    private void reopen(Recovery request, long delayMs)
    {
        IMediaPlayer old = detachCurrentPlayer();
        final int generation = mOpenGeneration;
        request.timeout = () ->
        {
            if (networkReconnect == request && !mPlaybackEnding)
                onError(mMediaPlayer, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, "Network reopen/seek timed out");
        };
        long away = SystemClock.elapsedRealtime() - request.started + delayMs;
        mHandler.postDelayed(request.timeout, delayMs + NetworkRecoveryPolicy.nextTryMs(away));
        networkRelease.execute(() -> {
            try
            {
                if (old != null)
                    old.release();
                mHandler.postDelayed(() -> {
                    if (networkReconnect == request && generation == mOpenGeneration && !mPlaybackEnding)
                        openVideo();
                }, delayMs);
            }
            catch (RuntimeException failure)
            {
                mHandler.post(() -> {
                    if (networkReconnect == request && generation == mOpenGeneration)
                        onError(mMediaPlayer, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, failure.getMessage());
                });
            }
        });
    }

    private void playbackReadFailed(Object backend, java.io.IOException failure)
    {
        if (mPlaybackEnding || backend != mMediaPlayer)
            return;
        Diagnostics.error("stream_read_failed", failure, "source_kind", Diagnostics.sourceType(mUri));
        if (networkReconnect != null || !reconnectNetwork("read_failure"))
            onError(mMediaPlayer, 1001, 1000, failure.getMessage());
    }

    /** A direct native source has no Java read gate. Retire it on pause to cap further read-ahead. */
    private void pauseNetworkReads()
    {
        if (!networkSource())
            return;
        networkRecovery.paused(SystemClock.elapsedRealtime());
        if (mMediaPlayer == null && networkReconnect != null)
        {
            cancelReconnect("paused_before_reopen");
            networkDisconnected = true;
            return;
        }
        if (!com.archos.medialib.PlaybackReadEvents.paused(mMediaPlayer, true))
            disconnectUngatedPause();
    }

    private void disconnectUngatedPause()
    {
        if (!networkSource() || mMediaPlayer == null)
            return;
        int saved = networkReconnect == null ? retainedNetworkPosition() : networkReconnect.target;
        try
        {
            mStopPosition = isInPlaybackState() ? placeToKeep() : saved;
            if (isInPlaybackState())
                mDuration = getDuration();
        }
        catch (RuntimeException unavailable)
        {
            mStopPosition = saved;
            Diagnostics.error("stream_pause_clock_unavailable", unavailable);
        }
        mResumeCtx.setSeek(mStopPosition);
        mRestoringSession = mSessionPrepared;
        cancelReconnect("paused_native_source");
        networkDisconnected = true;
        IMediaPlayer old = detachCurrentPlayer();
        final int generation = mOpenGeneration;
        networkRelease.execute(() -> {
            try
            {
                if (old != null)
                    old.release();
            }
            catch (RuntimeException failure)
            {
                mHandler.post(() -> {
                    if (generation == mOpenGeneration && networkDisconnected)
                        onError(mMediaPlayer, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, failure.getMessage());
                });
            }
        });
    }

    private boolean mUpdateMetadata;

    private Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mPreparedAsync = new Runnable() {
        @Override public void run()
        {
            if (mPlaybackEnding)
                return;
            if (mCurrentState == STATE_REFRESH_PREPARED)
            {
                mCurrentState = STATE_SURFACE_PREPARED;
                if (networkReconnect != null)
                    networkReconnect.surfaceReady = true;
                reconnectReady();
                if (mRestoringSession)
                {
                    mRestoringSession = false;
                    boolean forJump = pausedForJump;
                    if (mTargetState == STATE_PLAYING)
                        start(reconnectPlayState());
                    else
                        pause(forJump ? PlayerController.STATE_SEEK : PlayerController.STATE_OTHER);
                    // R487: the player that was to say so is gone; the controls play on once the jump is made.
                    if (forJump && mPlayerListener != null)
                        mPlayerListener.onAllSeekComplete();
                    if (mPlayerListener != null)
                        mPlayerListener.onOSDUpdate();
                }
                else
                {
                    mSessionPrepared = true;
                    if (mPlayerListener != null)
                        mPlayerListener.onPrepared();
                }
            }
        }
    };

    private Runnable mRefreshRateCheckerAsync = this::checkRefreshRate;

    /**
     * Waits for the display mode asked for, then starts. NOVA 567d53bb (N7): a mode reached on the last retry counts
     * as reached (it used to show "failed" and keep the old rate).
     */
    void checkRefreshRate()
    {
        if (mPlaybackEnding)
            return;
        if (log.isDebugEnabled())
            log.debug("mRefreshRateCheckerAsync");
        if (mCurrentState != STATE_PREPARED)
            return;
        if (mWaitForNewRate && mWindow != null)
        {
            View v = mWindow.getDecorView();
            Display d = v != null ? v.getDisplay() : null;
            if (d == null)
                return;
            Display.Mode currentMode = d.getMode();
            if (currentMode == null)
                return;
            int currentModeId = currentMode.getModeId();
            if (currentModeId == wantedModeId)
            {
                if (log.isDebugEnabled())
                    log.debug("CONFIG modeId before video start is {}", currentModeId);
                mCurrentRefreshRate = d.getRefreshRate();
                ScreenRate.is(mCurrentRefreshRate);
                // P121: every switch attempt and how it ended.
                Diagnostics.event("refresh_rate_switch_result", "outcome", "switched", "refresh_hz",
                                  d.getRefreshRate(), "retries_left", numberRetries);
                long pause = PlayerChoices.ratePauseMs(mContext);
                if (pause > 0)
                {
                    // #367, F4: the TV has the rate but may still be dark; asked again, there is nothing to wait for.
                    mWaitForNewRate = false;
                    mHandler.postDelayed(mRefreshRateCheckerAsync, pause);
                    return;
                }
            }
            else
            {
                if (numberRetries > 0)
                {
                    if (log.isDebugEnabled())
                        log.debug("CONFIG current modeId rate is {} trying to switch to {}, number of retries={}",
                                  currentModeId, wantedModeId, numberRetries);
                    numberRetries--;
                    mHandler.postDelayed(mRefreshRateCheckerAsync, 200);
                    return;
                }
                log.warn("CONFIG failed to set modeId to {} it is still {}", wantedModeId, currentModeId);
                Diagnostics.event("refresh_rate_switch_result", "outcome", "failed", "refresh_hz",
                                  d.getRefreshRate(), "wanted_mode", wantedModeId, "mode", currentModeId);
                Toast.makeText(mContext, R.string.refreshrate_failed, Toast.LENGTH_SHORT).show();
            }
        }

        mCurrentState = STATE_REFRESH_PREPARED;

        if (mVideoWidth != 0 && mVideoHeight != 0)
        {
            mSurfaceController.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
            if (mEffectRenderer != null)
                mEffectRenderer.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
            mHandler.removeCallbacks(mPreparedAsync);
            mHandler.post(mPreparedAsync);
        }
        else
        {
            // We don't know the video size yet, but should start anyway.
            // The video size might be reported to us later, or not at all.
            // Wait 1 second, and play a video with no surface (sound only).
            mHandler.postDelayed(mPreparedAsync, 1000);
        }
    }

    private boolean mForceSoftwareDecoding;
    private boolean mHardwareVideoDecoderSeen;
    private boolean mSoftwareFallbackNotified;
    private boolean mDolbyVisionColoursNotified;
    private int mLastExistState = -1;
    private boolean mIsReleased = false;

    // --- NEW: Expose the Subtitle Engine for the UI ---
    public SubtitleEngine getSubtitleEngine()
    {
        return mSubtitleEngine;
    }

    // Mirrors getSubtitleEngine() above: lets SubtitleEngine reach back into the effect
    // renderer to wake its draw loop after a paused-3D style change (see
    // VideoEffectRenderer.wakeDrawLoop()'s doc comment for why that hop is needed).
    public VideoEffectRenderer getEffectRenderer()
    {
        return mEffectRenderer;
    }

    /**
     * Explicit, one-time teardown for this Player instance. Call this (and ONLY this) when
     * whoever holds this Player -- currently always via the Player.sPlayer static, see
     * PlayerService.removePlayerFrontend() -- is truly done with it and about to drop its last
     * reference (i.e. isFinishing()/not resuming, never on a plain background/minimize).
     *
     * Player is the sole owner of the SubtitleEngine it constructs (mSubtitleEngine = new
     * SubtitleEngine() in the constructor below) -- nothing else in the app should call
     * SubtitleEngine.release() directly. Routing all teardown through here is what guarantees
     * at most one live SubtitleEngine (and therefore native SUB_ENGINE) exists at a time: as
     * long as every discard of a Player goes through releasePlayer() before the next Player is
     * constructed, there is no window for two to be alive simultaneously.
     *
     * Idempotent: safe to call more than once, subsequent calls are a no-op.
     */
    public void releasePlayer()
    {
        if (mIsReleased)
            return;
        mIsReleased = true;
        stopHdmiObservation();
        stopPlayback();

        // stopPlayback() above only pauses mEffectRenderer -- its SurfaceTexture frame
        // callback (onFrameAvailable(), which drives SubtitleEngine.draw3DSubtitles() in 3D
        // mode) keeps running until the renderer is actually stopped. stop() (as opposed to
        // pause()) is what tears that callback down; assumed to block until any in-flight
        // callback invocation has returned, i.e. join semantics. Doing this BEFORE
        // mSubtitleEngine.release() below is what closes the onFrameAvailable() side of the
        // native-engine-freed-while-in-use race: once stop() returns, no new
        // draw3DSubtitles() call can start from that thread, so release() (which still
        // separately synchronizes with SubtitleEngine's own m3DDrawLock, covering the
        // remaining UI-thread redraw3DIfNeeded() path) has nothing left to race against.
        if (mEffectRenderer != null)
        {
            mEffectRenderer.stop();
            mEffectRenderer = null;
        }

        if (mSubtitleEngine != null)
        {
            mSubtitleEngine.release();
            mSubtitleEngine = null;
        }
    }

    private class ResumeCtx
    {
        private boolean mSubtitleTrackSet;
        private int mSeek;
        private int mSubtitleTrack;
        private int mSubtitleDelay;
        private int mSubtitleRatioN;
        private int mSubtitleRatioD;
        private int mAudioTrack;
        private int mAudioFilter;
        private int mNightModeOn;
        private int mAvDelay;
        private float mAvSpeed;

        public ResumeCtx()
        {
        }

        public void reset()
        {
            mSeek = -1;
            mSubtitleTrack = -1;
            mSubtitleTrackSet = false;
            mSubtitleDelay = 0;
            mSubtitleRatioN = -1;
            mSubtitleRatioD = -1;
            mAudioTrack = -1;
            mAudioFilter = 0;
            mNightModeOn = 0;
            mAvDelay = 0;
            mAvSpeed = 1.0f;
        }
        public void onPrepared()
        {
            if (mSeek != -1)
                seekTo(mSeek);
            if (log.isDebugEnabled())
                log.debug("onPrepared: subtitleTrack={}", mSubtitleTrack);
            if (mSubtitleTrackSet)
                mMediaPlayer.setSubtitleTrack(presentedSubtitleTrack(mSubtitleTrack));
            if (mSubtitleDelay != 0)
                mMediaPlayer.setSubtitleDelay(mSubtitleDelay);
            if (mSubtitleRatioN != -1 && mSubtitleRatioD != -1)
                mMediaPlayer.setSubtitleRatio(mSubtitleRatioN, mSubtitleRatioD);
            if ((mAudioFilter != 0) || (mNightModeOn != 0))
                mMediaPlayer.setAudioFilter(mAudioFilter, mNightModeOn);
            if (mAvDelay != 0)
                mMediaPlayer.setAvDelay(audioOutput().forEngine(mAvDelay, passthroughWanted()));
            if (mAvSpeed != 1.0f)
                mMediaPlayer.setAvSpeed(mAvSpeed);
            if (log.isTraceEnabled())
                log.trace("onPrepared: audioTrack={}", mAudioTrack);
            if (mAudioTrack != -1)
                mMediaPlayer.setAudioTrack(mAudioTrack);
            mSeek = -1;
        }
        public void setSeek(int seek)
        {
            mSeek = seek;
        }
        public int getSeek()
        {
            return mSeek;
        }
        public void setSubtitleTrack(int subtitleTrack)
        {
            if (log.isDebugEnabled())
                log.debug("setSubtitleTrack: {}", subtitleTrack);
            mSubtitleTrack = subtitleTrack;
            mSubtitleTrackSet = true;
        }
        public void setSubtitleDelay(int subtitleDelay)
        {
            mSubtitleDelay = subtitleDelay;
        }
        public void setAudioTrack(int audioTrack)
        {
            if (log.isDebugEnabled())
                log.debug("setAudioTrack: {}", audioTrack);
            mAudioTrack = audioTrack;
        }
        public void setSubtitleRatio(int n, int d)
        {
            mSubtitleRatioN = n;
            mSubtitleRatioD = d;
        }
        public void setAudioFilter(int n, int enable)
        {
            mAudioFilter = n;
            mNightModeOn = enable;
        }
        public void setAvDelay(int delay)
        {
            mAvDelay = delay;
        }
        public void setAvSpeed(float speed)
        {
            mAvSpeed = speed;
        }
    }

    public ResumeCtx mResumeCtx = new ResumeCtx();

    private void reset()
    {
        seekLoading().reset();
        seekChapters = java.util.List.of();
        mVideoWidth = 0;
        mVideoHeight = 0;
        mVideoAspect = 1.0f;
        mRelativePosition = -1;
        mBufferPosition = -1;
        mStopPosition = -1;
        mUpdateMetadata = false;
        mCurrentState = STATE_IDLE;
        mTargetState = STATE_IDLE;
        mIsBusy = false;
        mVideoMetadata = new VideoMetadata();
        mDuration = -1;
    }

    public Player(Context context, Window window, SurfaceController surfaceController, boolean forceSoftwareDecoding)
    { //force software decoding is specific for floating player
        sPlayer = this;
        com.archos.medialib.PlaybackReadEvents.install((backend, failure) -> {
            Player current = sPlayer;
            if (current != null)
                current.mHandler.post(() -> {
                    if (current == sPlayer)
                        current.playbackReadFailed(backend, failure);
                });
        });
        if (log.isDebugEnabled())
            log.debug("Player");
        reset();
        mSurfaceHolder = null;
        mVideoTexture = null;
        mForceSoftwareDecoding = forceSoftwareDecoding;
        seekLoading().reset();
        mMediaPlayer = null;
        mUri = null;

        mExtraMap = null;
        mResumeCtx.reset();
        mContext = context;
        mWindow = window;
        mAudioManager = (AudioManager)mContext.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
        startHdmiObservation();
        mEffectRenderer = new VideoEffectRenderer(mContext, VideoEffect.getDefaultType());
        LibAvos.init(mContext); // Join asynchronous library startup before JNI.
        if (LibAvos.isAvailable())
            mSubtitleEngine = new SubtitleEngine(); // NEW: Create the JNI wrapper
        setSurfaceController(surfaceController);
    }
    public void setWindow(Window window)
    {
        mWindow = window;
        observePlaybackDisplay();
    }
    public void setSurfaceController(SurfaceController surfaceController)
    {
        if (surfaceController == mSurfaceController)
            return;
        if (mDisplayTexture != null)
            onSurfaceTextureDestroyed(mDisplayTexture);
        else
            suspendForSurface();
        if (mSurfaceController != null)
            mSurfaceController.clearCallbacks(this, this);
        mSurfaceHolder = null;
        mDisplayTexture = null;
        mVideoTexture = null;
        mSurfaceController = surfaceController;
        if (mSurfaceController != null)
        {
            mSurfaceController.setTextureCallback(this);
            mSurfaceController.setSurfaceCallback(this);
            mSurfaceController.setSubtitleTextureCallback(mSubtitleEngine);
            mSurfaceController.setVideoBoxListener(mSubtitleEngine);
        }
    }
    private void setGLSupportEnabled(boolean enable)
    {
        if (log.isDebugEnabled())
            log.debug("setGLSupportEnabled {}", enable);
        int target = mTargetState;
        saveUri();
        suspendForSurface();
        mSurfaceController.setGLSupportEnabled(enable);
        restoreUri(false); // the new surface callback performs the reopen
        mTargetState = target;
    }

    public int getEffectType()
    {
        if (mEffectRenderer != null)
            return mEffectRenderer.getEffectType();
        else
            return VideoEffect.getDefaultType();
    }

    public int getEffectMode()
    {
        if (mEffectRenderer != null)
            return mEffectRenderer.getEffectMode();
        else
            return VideoEffect.getDefaultMode();
    }

    public void setEffect(int type, int mode)
    {
        boolean needToSupportGLEffect = VideoEffect.openGLRequested(type);
        if (needToSupportGLEffect ^ mSurfaceController.supportOpenGLVideoEffect())
            setGLSupportEnabled(needToSupportGLEffect);
        if (mEffectRenderer != null)
        {
            mEffectRenderer.setEffectType(type);
            mEffectRenderer.setEffectMode(mode);
        }
        mSurfaceController.setEffectType(type);
        mSurfaceController.setEffectMode(mode);
    }

    public int getUIMode()
    {
        if (mEffectRenderer != null)
            return mEffectRenderer.getUIMode();
        else
            return VideoEffect.NORMAL_2D_MODE;
    }

    public void setVideoURI(Uri uri, Map<String, String> extraMap)
    {
        if (mPlaybackEnding)
            return; // a delayed service/source callback must not revive this player
        // Step 5, 41b (NOVA b3ea8d1): a queue advance already closed the previous source and kept its focus.
        if (mUri != null || mMediaPlayer != null)
            stopPlayback();
        reset();
        mMetadataReady = false;
        mHasAudio = false;
        mUri = uri;
        mExtraMap = extraMap;

        // Custom subtitle fonts folder (MX Player / mpv-android style): re-read and re-push
        // on every new video rather than only once in the Player constructor, because
        // mSubtitleEngine is created once and reused across every video played within this
        // same Player/activity instance (see constructor above) -- if the user changes this
        // setting in the Settings menu and comes back to play another video WITHOUT the
        // activity being recreated, the old value would otherwise stick around. Cheap no-op
        // reads if the user never touched the setting (both come back null and the
        // SubtitleEngine setters below are skipped).
        applySubtitleFontSettings();

        mIsLocalVideo = PlaybackSourceKind.localBeforeResolution(mUri);

        if (uri.getPath() != null)
        {
            // FIXME: "smb://hello/world" .getPath() will return something like "hello/world".
            // fixing this the quick way will break all sort of things
            mVideoMetadata.setFile(uri.getPath());
        }
        if (log.isDebugEnabled())
            log.debug("setVideoURI protocol={} outcome=received", Diagnostics.sourceType(uri));
        openVideo();
    }

    // Reads the custom-fonts-folder settings and pushes them into the native engine.
    // fontsFolder goes through SubtitleFontsFolderSync.getFontsStorePath() rather than
    // reading KEY_SUBTITLE_FONTS_FOLDER directly, since that pref is only refreshed when
    // Settings is opened or the folder is (re)picked.
    //
    // Both calls are synchronous, with no background thread and no SAF query: read-only
    // disk access is all getFontsStorePath() ever does (see its Javadoc). This has to be
    // synchronous because sub_engine_open_track() snapshots fontsFolder fresh per video
    // and doesn't carry over what a previous video set, so it must be current before
    // openVideo() below, every time. SAF freshness is a Settings-screen-only concern --
    // see VideoPreferencesCommon's syncFromTree()/syncIfNeeded().
    //
    // Deliberately does NOT also push defaultFont through setFontFamily(): an earlier revision
    // did, via a stripFontExtension() filename guess (mirroring a since-removed native-side
    // guess) -- that's not just redundant now that font_name_resolve_family() in
    // font_name_parser.c reads the font's REAL name table instead of guessing, it's actively
    // counterproductive. sync_styles() in sub_format_ssa.c's force-mode block only substitutes
    // the correctly-resolved ctx->resolved_default_family in when u.font_family is STILL
    // exactly sub_style_create()'s untouched factory value ("roboto medium") -- calling
    // setFontFamily() here every video open overwrites that sentinel with the (wrong, guessed)
    // stripped filename, permanently defeating the resolved-family fallback for every video
    // from then on. Leaving font_family alone and passing only setDefaultFontName() is what
    // lets the native side's correct resolution actually take effect.
    private void applySubtitleFontSettings()
    {
        if (mSubtitleEngine == null)
            return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(mContext);
        String defaultFont = prefs.getString(VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT, null);
        mSubtitleEngine.setDefaultFontName(defaultFont);

        // Unconditional, same as setDefaultFontName() above: mSubtitleEngine is reused
        // across every video played within this Player instance (see setVideoURI()'s
        // comment), so a null here still needs to reach the engine to clear out whatever
        // a previous video may have left set -- guarding this on non-null would let a
        // stale folder from an earlier video silently keep applying to this one.
        String fontsFolder = SubtitleFontsFolderSync.getFontsStorePath(mContext);
        mSubtitleEngine.setFontsFolder(fontsFolder);
    }

    @SuppressWarnings("deprecation") private void abandonFocus()
    {
        ++mFocusEpoch;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        {
            if (mAudioFocusRequest != null)
                mAudioManager.abandonAudioFocusRequest(mAudioFocusRequest);
            mAudioFocusRequest = null;
        }
        else
        {
            if (mFocusListener != null)
                mAudioManager.abandonAudioFocus(mFocusListener);
        }
        mFocusListener = null;
        mFocusGranted = false;
    }

    /** Mark a deliberate frontend exit without releasing a surface still owned by Android. */
    public void beginPlaybackExit()
    {
        if (mPlaybackEnding)
            return;
        cancelReconnect("cancelled");
        mPlaybackEnding = true;
        clearHdmiSwitch();
        ++mOpenGeneration; // reject source setup already in flight
        mHandler.removeCallbacks(mPreparedAsync);
        mHandler.removeCallbacks(mRefreshRateCheckerAsync);
        outputEstablished = false;
        previewFrameRendered = false;
        stayAwake(false);
    }

    private void closeCurrentPlayer()
    {
        IMediaPlayer old = detachCurrentPlayer();
        if (old != null && mPlaybackEnding)
            LastRelease.begin(old); // R484: the page behind the player waits for nothing
        else if (old != null)
            old.release();
    }

    /**
     * NOVA 5057d146: sets the source unless this open was cancelled. If the surface goes while the source is being
     * set, the close leaves the player to this worker, which releases it once setDataSource returns (or fails), so
     * the surface's teardown never waits on the source.
     */
    boolean setSourceIfCurrent(IMediaPlayer player, int generation, Uri uri, Map<String, String> headers)
            throws IOException
    {
        synchronized (this)
        {
            if (generation != mOpenGeneration)
                return false;
            mSettingSource = player;
        }
        boolean cancelled;
        try
        {
            if (headers != null)
                player.setDataSource(mContext, uri, headers);
            else
                player.setDataSource(mContext, uri);
        }
        finally
        {
            synchronized (this)
            {
                cancelled = mSettingSource != player;
                if (!cancelled)
                    mSettingSource = null;
            }
            if (cancelled)
                player.release();
        }
        return !cancelled;
    }

    private IMediaPlayer detachCurrentPlayer()
    {
        if (playbackDiagnostics != null)
            playbackDiagnostics.close(Diagnostics.PlaybackOutcome.CANCELLED);
        outputEstablished = false;
        previewFrameRendered = false;
        IMediaPlayer old = mMediaPlayer;
        synchronized (this)
        {
            ++mOpenGeneration;
            if (old != null && old == mSettingSource)
            {
                // NOVA 5057d146: the source worker owns release until setDataSource returns.
                mSettingSource = null;
                old = null;
            }
        }
        mHandler.removeCallbacks(mPreparedAsync);
        mHandler.removeCallbacks(mRefreshRateCheckerAsync);
        seekLoading().reset();
        mMediaPlayer = null; // callbacks from this instance are now obsolete
        audioOutput().reset();
        mCurrentState = STATE_IDLE;
        mMetadataReady = false;
        mIsBusy = false;
        pendingJump().made(); // whoever opens the film again has read it by now
        mUpdateMetadata = false;
        mHardwareVideoDecoderSeen = false;
        if (mSurfaceController != null)
            mSurfaceController.setMediaPlayer(null);
        if (mEffectRenderer != null)
            mEffectRenderer.pause();
        return old;
    }

    private void suspendForSurface()
    {
        suspendForSurface(false);
    }

    private void suspendForSurface(boolean preserveReconnect)
    {
        Recovery pending = preserveReconnect ? networkReconnect : null;
        if (!preserveReconnect)
            cancelReconnect("surface_lost");
        if (pending != null)
        {
            mStopPosition = pending.target;
            mResumeCtx.setSeek(pending.target);
            pending.positioned = pending.surfaceReady = false;
        }
        else if (isInPlaybackState())
        {
            mStopPosition = placeToKeep();
            mDuration = getDuration();
            if (mCanSeekBack || mCanSeekForward)
                mResumeCtx.setSeek(mStopPosition);
        }
        mRestoringSession = mSessionPrepared;
        closeCurrentPlayer();
        stayAwake(false);
    }

    public void stopPlayback()
    {
        stopPlayback(false);
    }

    /** Step 5, 41b (NOVA b3ea8d1): the next episode keeps the audio focus the last one had. */
    void stopPlayback(boolean continuingQueue)
    {
        clearHdmiSwitch();
        cancelReconnect("cancelled");
        networkRecovery.reset();
        networkDisconnected = false;
        lastShownPosition = -1;
        pausedForJump = false;
        if (isInPlaybackState())
        {
            mStopPosition = getCurrentPosition();
            mDuration = getDuration();
        }
        closeCurrentPlayer();
        mUri = null;
        mSoftwareFallbackNotified = false;
        mDolbyVisionColoursNotified = false;
        mTargetState = STATE_IDLE;
        mSessionPrepared = mRestoringSession = false;
        mResumeAfterFocusLoss = false;
        if (!continuingQueue)
        {
            mFocusSuspended = false;
            abandonFocus();
        }
        stayAwake(false);
        mResumeCtx.reset();
    }

    void onAudioFocusChange(int focusChange)
    {
        // A kept request can lose focus between sources, before the next player is ready.
        if (mPlaybackEnding)
            return;
        if (focusChange == AudioManager.AUDIOFOCUS_GAIN)
        {
            mFocusGranted = true;
            mFocusSuspended = false;
            boolean resume = mResumeAfterFocusLoss && mTargetState == STATE_PLAYING;
            mResumeAfterFocusLoss = false;
            if (resume)
                start(PlayerController.STATE_OTHER);
        }
        else if (focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        {
            mFocusGranted = false;
            mFocusSuspended = true;
            mResumeAfterFocusLoss = mTargetState == STATE_PLAYING;
            if (mResumeAfterFocusLoss && mSessionPrepared && isInPlaybackState())
                pauseForFocus();
        }
        else if (focusChange == AudioManager.AUDIOFOCUS_LOSS)
        {
            mFocusGranted = false;
            mFocusSuspended = true;
            mResumeAfterFocusLoss = false;
            if (mTargetState == STATE_PLAYING && mSessionPrepared && isInPlaybackState())
                pause(PlayerController.STATE_OTHER);
            abandonFocus();
        }
    }

    /** Step 5, 41b (NOVA b3ea8d1): autoplay after prepare honours a focus loss that came between sources. */
    void startAfterPrepare()
    {
        if (mFocusSuspended)
        {
            if (mFocusListener == null)
            {
                // Permanent loss: wait for an explicit play command.
                pause(PlayerController.STATE_OTHER);
            }
            else
            {
                mTargetState = STATE_PLAYING;
                mResumeAfterFocusLoss = true;
                pauseForFocus();
            }
            return;
        }
        start(PlayerController.STATE_NORMAL);
    }

    private void pauseForFocus()
    {
        pausePlayback(PlayerController.STATE_OTHER);
    }

    public void onAudioBecomingNoisy()
    {
        if (mPlaybackEnding || (mMetadataReady && !mHasAudio) || mTargetState != STATE_PLAYING)
            return;
        updateHdmiOutputs();
        // Step 5 (NOVA a9a5e04): also catches a mode change the TV made before its queued callback.
        observePlaybackDisplay();
        if (!privateOutputMayHaveDisconnected())
        {
            if (mHdmiSwitchDeadline <= SystemClock.uptimeMillis() && hasRecentHdmiOutput())
                armHdmiSwitch(false);
            long remaining = mHdmiSwitchDeadline - SystemClock.uptimeMillis();
            if (remaining > 0)
            {
                // A refresh-rate change (ours or the TV's) briefly drops HDMI audio: that is not an unplug, so
                // don't pause. Check the outputs again shortly; a real unplug still pauses within the window.
                if (!mHdmiNoisyPending)
                {
                    mHdmiNoisyPending = true;
                    if (mDeferredNoisyCheck == null)
                        mDeferredNoisyCheck = this::checkHdmiAudioAfterSwitch;
                    mHandler.postDelayed(mDeferredNoisyCheck, Math.min(HDMI_AUDIO_SETTLE_MS, remaining));
                }
                return;
            }
        }
        pause(PlayerController.STATE_NORMAL);
    }

    /** Opens the window in which an HDMI audio drop counts as our own display-mode change (N7). */
    void beginHdmiSwitch()
    {
        updateHdmiOutputs();
        if (mHdmiOnlyOutput && !privateOutputMayHaveDisconnected())
            armHdmiSwitch(true);
    }

    /**
     * Step 5 (NOVA a9a5e04): a confirmed switch (ours, or a mode change seen on the display) gets the full window; an
     * unconfirmed HDMI drop gets only the settle time. Repeats never move the window's start.
     */
    private void armHdmiSwitch(boolean confirmed)
    {
        long now = SystemClock.uptimeMillis();
        if (mHdmiSwitchDeadline <= now)
        {
            if (mHdmiNoisyPending)
                return;
            mHdmiSwitchStartedAt = now;
            mHdmiSwitchConfirmed = confirmed;
            mHdmiSwitchDeadline = now + (confirmed ? HDMI_SWITCH_WINDOW_MS : HDMI_AUDIO_SETTLE_MS);
        }
        else if (confirmed && !mHdmiSwitchConfirmed)
        {
            mHdmiSwitchConfirmed = true;
            mHdmiSwitchDeadline = mHdmiSwitchStartedAt + HDMI_SWITCH_WINDOW_MS;
        }
    }

    private void startHdmiObservation()
    {
        updateHdmiOutputs();
        observePlaybackDisplay();
        mDisplayManager = (android.hardware.display.DisplayManager)mContext.getSystemService(Context.DISPLAY_SERVICE);
        if (mDisplayManager != null)
        {
            mPlaybackDisplayListener = new android.hardware.display.DisplayManager.DisplayListener() {
                @Override public void onDisplayAdded(int id)
                {
                }

                @Override public void onDisplayRemoved(int id)
                {
                }

                @Override public void onDisplayChanged(int id)
                {
                    if (id == mObservedDisplayId)
                        observePlaybackDisplay();
                }
            };
            mDisplayManager.registerDisplayListener(mPlaybackDisplayListener, mHandler);
        }
        if (mAudioManager != null)
        {
            mPlaybackAudioDeviceCallback = new android.media.AudioDeviceCallback() {
                @Override public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] devices)
                {
                    updateHdmiOutputs();
                }

                @Override public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] devices)
                {
                    updateHdmiOutputs();
                }
            };
            mAudioManager.registerAudioDeviceCallback(mPlaybackAudioDeviceCallback, mHandler);
        }
    }

    private void stopHdmiObservation()
    {
        if (mPlaybackDisplayListener != null)
        {
            mDisplayManager.unregisterDisplayListener(mPlaybackDisplayListener);
            mPlaybackDisplayListener = null;
        }
        if (mPlaybackAudioDeviceCallback != null)
        {
            mAudioManager.unregisterAudioDeviceCallback(mPlaybackAudioDeviceCallback);
            mPlaybackAudioDeviceCallback = null;
        }
    }

    /**
     * Remembers the output before the current one: HDMI may already be gone when the noisy broadcast or the display
     * change arrives. Headphones, Bluetooth, USB and unknown outputs keep ordinary unplug handling.
     */
    void updateHdmiOutputs()
    {
        boolean hdmi = false;
        boolean privateOutput = false;
        if (mAudioManager != null)
        {
            for (android.media.AudioDeviceInfo device : mAudioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            {
                int type = device.getType();
                if (type == android.media.AudioDeviceInfo.TYPE_HDMI
                    || type == android.media.AudioDeviceInfo.TYPE_HDMI_ARC
                    || (Build.VERSION.SDK_INT >= 31 && type == android.media.AudioDeviceInfo.TYPE_HDMI_EARC))
                    hdmi = true;
                else if (type != android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                         && type != android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                         && type != android.media.AudioDeviceInfo.TYPE_BUS
                         && type != android.media.AudioDeviceInfo.TYPE_LINE_DIGITAL)
                    privateOutput = true;
            }
        }
        long now = SystemClock.uptimeMillis();
        if (mPrivateAudioOutput && !privateOutput)
            mPrivateDisconnectedUntil = now + HDMI_AUDIO_SETTLE_MS;
        if (mHdmiOnlyOutput && !hdmi && !privateOutput)
            mHdmiDisconnectedUntil = now + HDMI_AUDIO_SETTLE_MS;
        if (hdmi || privateOutput)
            mHdmiDisconnectedUntil = 0;
        mHdmiOnlyOutput = hdmi && !privateOutput;
        mPrivateAudioOutput = privateOutput;
    }

    private boolean privateOutputMayHaveDisconnected()
    {
        return mPrivateAudioOutput || SystemClock.uptimeMillis() < mPrivateDisconnectedUntil;
    }

    private boolean hasRecentHdmiOutput()
    {
        return !privateOutputMayHaveDisconnected()
            && (mHdmiOnlyOutput || SystemClock.uptimeMillis() < mHdmiDisconnectedUntil);
    }

    /** Step 5 (NOVA a9a5e04): a display-mode change during playback, with HDMI audio, counts as a switch. */
    @SuppressWarnings("deprecation") // the window manager's default display, before the decor is attached
    void observePlaybackDisplay()
    {
        Display display = mWindow == null ? null : mWindow.getDecorView().getDisplay();
        if (display == null && mWindow != null && mWindow.getWindowManager() != null)
            display = mWindow.getWindowManager().getDefaultDisplay();
        if (display == null)
            return;
        int id = display.getDisplayId();
        int modeId = display.getMode().getModeId();
        float refreshRate = display.getRefreshRate();
        boolean changed = id == mObservedDisplayId && mObservedModeId != 0
                          && (modeId != mObservedModeId
                              || Math.abs(refreshRate - mObservedRefreshRate) > REFRESH_RATE_EPSILON);
        mObservedDisplayId = id;
        mObservedModeId = modeId;
        mObservedRefreshRate = refreshRate;
        if (!changed || mPlaybackEnding || mIsReleased || mTargetState != STATE_PLAYING || mFocusSuspended)
            return;
        updateHdmiOutputs();
        if (hasRecentHdmiOutput())
        {
            armHdmiSwitch(true);
            Diagnostics.event("display_mode_changed", "mode", modeId, "refresh_rate", refreshRate,
                              "protected", true);
        }
    }

    private void checkHdmiAudioAfterSwitch()
    {
        if (mPlaybackEnding || mTargetState != STATE_PLAYING || (mMetadataReady && !mHasAudio) || mFocusSuspended)
        {
            clearHdmiSwitch();
            return;
        }
        observePlaybackDisplay();
        updateHdmiOutputs();
        if (privateOutputMayHaveDisconnected())
            pause(PlayerController.STATE_NORMAL);
        else if (mHdmiSwitchConfirmed && mHdmiOnlyOutput)
            mHdmiNoisyPending = false;
        else if (mHdmiSwitchConfirmed && mHdmiSwitchDeadline > SystemClock.uptimeMillis())
            mHandler.postDelayed(mDeferredNoisyCheck, Math.min(250, mHdmiSwitchDeadline - SystemClock.uptimeMillis()));
        else
            pause(PlayerController.STATE_NORMAL);
    }

    private void clearHdmiSwitch()
    {
        mHdmiSwitchDeadline = 0;
        mHdmiSwitchConfirmed = false;
        mHdmiNoisyPending = false;
        if (mDeferredNoisyCheck != null)
            mHandler.removeCallbacks(mDeferredNoisyCheck);
    }

    /** G4: the steps of the open in progress. */
    private volatile OpenSteps openSteps;

    public void openVideo()
    {
        if (mPlaybackEnding || mUri == null || (networkDisconnected && networkReconnect == null) ||
            (mSurfaceHolder == null && mVideoTexture == null))
        {
            // not ready for playback just yet, will try again later
            return;
        }

        int doViMode = CodecDiscovery.DOVI_MODE_AUTO;
        try
        {
            String doViModeValue = PreferenceManager.getDefaultSharedPreferences(mContext).getString(
                VideoPreferencesCommon.KEY_DOLBY_VISION_MODE, null);
            if ("off".equals(doViModeValue))
            {
                doViMode = CodecDiscovery.DOVI_MODE_OFF;
            }
            else if ("force".equals(doViModeValue))
            {
                doViMode = CodecDiscovery.DOVI_MODE_FORCE;
            }
            else if (doViModeValue == null)
            {
                boolean isDoViDisabled = PreferenceManager.getDefaultSharedPreferences(mContext).getBoolean(
                    VideoPreferencesCommon.KEY_DISABLE_DOLBY_VISION, false);
                doViMode = isDoViDisabled ? CodecDiscovery.DOVI_MODE_OFF : CodecDiscovery.DOVI_MODE_AUTO;
            }
        }
        catch (ClassCastException e)
        {
            boolean isDoViDisabled = PreferenceManager.getDefaultSharedPreferences(mContext).getBoolean(
                VideoPreferencesCommon.KEY_DISABLE_DOLBY_VISION, false);
            doViMode = isDoViDisabled ? CodecDiscovery.DOVI_MODE_OFF : CodecDiscovery.DOVI_MODE_AUTO;
        }
        CodecDiscovery.setDoViMode(doViMode);
        View playbackView = mWindow != null ? mWindow.getDecorView() : null;
        CodecDiscovery.setPlaybackDisplay(playbackView != null ? playbackView.getDisplay() : null);

        // we shouldn't clear the target state, because somebody might have
        // called start() previously
        log.info("openVideo protocol={} outcome=attempt", Diagnostics.sourceType(mUri));
        closeCurrentPlayer();
        final Diagnostics.PlaybackAttempt diagnosticOpen =
            playbackDiagnostics == null ? null : playbackDiagnostics.opening();
        if (mStopPosition != -1)
        {
            mResumeCtx.setSeek(mStopPosition);
        }
        final int generation = mOpenGeneration;
        final Uri uri = mUri;
        final Map<String, String> headers = mExtraMap == null ? null : new HashMap<>(mExtraMap);
        // G4 (owner, 4 Dec 2026): each open records its steps; a failure names the one it stopped at.
        final OpenSteps steps = OpenSteps.begin(mContext, uri);
        openSteps = steps;
        final IMediaPlayer player;
        try
        {
            player = MediaFactory.createPlayer(mContext, mForceSoftwareDecoding);
        }
        catch (RuntimeException ex)
        {
            onError(mMediaPlayer, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, ex.getMessage());
            return;
        }
        mMediaPlayer = player;
        if (playbackDiagnostics != null)
            playbackDiagnostics.bind(player, diagnosticOpen, getType());
        mDuration = -1;
        mCurrentState = STATE_PREPARING;
        player.setOnPreparedListener(this);
        player.setOnCompletionListener(this);
        player.setOnInfoListener(this);
        player.setOnErrorListener(this);
        player.setOnBufferingUpdateListener(this);
        player.setOnRelativePositionUpdateListener(this);
        player.setOnSeekCompleteListener(this);
        player.setOnVideoSizeChangedListener(this);
        mAudioOutputSignature = CustomApplication.getAudioOutputSignature();
        CustomApplication.applyAudioOutputToNative(mContext);
        new Thread(() -> {
            try
            {
                LastRelease.await();
                NetworkInitialization.awaitReadyForSmb(uri, mContext);
                // Back/Stop or opening another video invalidates this request, not shared startup.
                if (generation != mOpenGeneration)
                    return;
                final boolean localSource = PlaybackSourceKind.isLocal(mContext, uri);
                if (generation != mOpenGeneration)
                    return;
                if (!setSourceIfCurrent(player, generation, uri, headers))
                    return;
                steps.reached(OpenSteps.Step.CONNECTION_OPENED);
                mHandler.post(() -> {
                    if (generation != mOpenGeneration || player != mMediaPlayer)
                        return;
                    mIsLocalVideo = localSource;
                    try
                    {
                        if (mSurfaceHolder != null && mSurfaceHolder.getSurface().isValid())
                        {
                            player.setDisplay(mSurfaceHolder);
                        }
                        else if (mVideoTexture != null)
                        {
                            Surface surface = new Surface(mVideoTexture);
                            try
                            {
                                player.setSurface(surface);
                            }
                            finally
                            {
                                surface.release();
                            }
                        }
                        else
                        {
                            suspendForSurface();
                            return;
                        }
                        player.setAudioStreamType(AudioManager.STREAM_MUSIC);
                        player.setScreenOnWhilePlaying(true);
                        if (mResumeCtx.getSeek() != -1 && !mSurfaceController.supportOpenGLVideoEffect() &&
                            player.setStartTime(mResumeCtx.getSeek()))
                        {
                            mResumeCtx.setSeek(-1);
                            if (networkReconnect != null)
                                networkReconnect.positioned = true;
                        }
                        if (playbackDiagnostics != null)
                            playbackDiagnostics.submitted(diagnosticOpen, getType());
                        player.prepareAsync();
                    }
                    catch (IllegalArgumentException | IllegalStateException ex)
                    {
                        onError(player, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, ex.getMessage());
                    }
                });
            }
            catch (IOException | RuntimeException ex)
            {
                if (playbackDiagnostics != null)
                    playbackDiagnostics.failed(diagnosticOpen);
                mHandler.post(() -> {
                    if (generation == mOpenGeneration && player == mMediaPlayer)
                        onError(player, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, ex.getMessage());
                });
            }
        }, "Player-source-" + generation).start();
    }

    /*
     * The behaviour of mMediaPlayer.setWakeMode is weird, use stayAwake instead
     * stay awake during video opening and video playback, don't stay awake when local video is paused
     */
    public void stayAwake(boolean awake)
    {
        if (mWindow == null)
            return;
        mWindow.getDecorView().post(new Runnable() {
            @Override public void run()
            {
                if (mWindow == null)
                    return;
                LayoutParams lp = mWindow.getAttributes();
                if (awake)
                {
                    lp.flags |= SCREEN_ON_FLAGS;
                }
                else
                {
                    lp.flags &= ~SCREEN_ON_FLAGS;
                }
                mWindow.setAttributes(lp);
            }
        });
    }
    private volatile boolean previewFrameRendered;
    private boolean outputEstablished;
    private void playbackOutput()
    {
        if (mMediaPlayer != null && mCurrentState == STATE_PLAYING)
        {
            lastShownPosition = getCurrentPosition();
            lastShownAt = SystemClock.elapsedRealtime();
            Recovery request = reconnectAwaitingFrame;
            reconnectAwaitingFrame = null;
            if (request != null)
                reconnectEvent(request, "resumed_first_frame");
        }
        if (playbackDiagnostics != null && mMediaPlayer != null)
            playbackDiagnostics.frame(mMediaPlayer, getType());
        if (mCurrentState != STATE_PLAYING || mMediaPlayer == null || outputEstablished)
            return;
        outputEstablished = true;
        previewFrameRendered = true;
        if (playbackDiagnostics != null)
            playbackDiagnostics.output(mMediaPlayer, getType());
        if (mPlayerListener != null)
            mPlayerListener.onPlaybackEstablished();
    }
    public boolean hasRenderedPreviewFrame()
    {
        return previewFrameRendered;
    }
    /* TextureView.SurfaceTextureListener */
    public void onSurfaceTextureUpdated(SurfaceTexture surface)
    {
        playbackOutput();
        if (log.isDebugEnabled())
            log.debug("CONFIG onSurfaceTextureUpdated");
    }

    public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height)
    {
        if (log.isDebugEnabled())
            log.debug("CONFIG onSurfaceTextureSizeChanged: {}x{}", width, height);
        mSurfaceWidth = width;
        mSurfaceHeight = height;
        if (mEffectRenderer != null)
            mEffectRenderer.setSurfaceSize(width, height);
    }

    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface)
    {
        if (surface != mDisplayTexture)
            return true;
        suspendForSurface();
        mDisplayTexture = null;
        mVideoTexture = null;
        mUISurface = null;
        if (mContext instanceof PlayerActivity)
            ((PlayerActivity)mContext).setUIExternalSurface(null);
        if (mContext instanceof FloatingPlayerService)
            ((FloatingPlayerService)mContext).setUIExternalSurface(null);
        if (mEffectRenderer != null)
        {
            mEffectRenderer.stop();
            mEffectRenderer = null;
        }
        return true;
    }

    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height)
    {
        if (log.isDebugEnabled())
            log.debug("CONFIG onSurfaceTextureAvailable: {}x{}", width, height);
        if (surface == mDisplayTexture && mVideoTexture != null)
            return;
        if (mSurfaceHolder != null)
        {
            suspendForSurface();
            mSurfaceHolder = null;
        }
        if (mDisplayTexture != null && mDisplayTexture != surface)
            onSurfaceTextureDestroyed(mDisplayTexture);
        mDisplayTexture = surface;
        if (mEffectRenderer == null)
            mEffectRenderer = new VideoEffectRenderer(mContext, VideoEffect.getDefaultType());

        try
        {
            mEffectRenderer.setTexture(surface, width, height);
        }
        catch (RuntimeException ex)
        {
            onError(mMediaPlayer, IMediaPlayer.MEDIA_ERROR_UNKNOWN, 0, ex.getMessage());
            return;
        }
        mVideoTexture = mEffectRenderer.getVideoTexture();
        mUISurface = mEffectRenderer.getUISurface();
        if (mContext instanceof PlayerActivity)
            ((PlayerActivity)mContext).setUIExternalSurface(mUISurface);
        if (mContext instanceof FloatingPlayerService)
            ((FloatingPlayerService)mContext).setUIExternalSurface(mUISurface);
        mSurfaceWidth = width;
        mSurfaceHeight = height;
        openVideo();
    }

    /* SurfaceHolder.Callback */
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h)
    {
        if (log.isDebugEnabled())
            log.debug("CONFIG surfaceChanged: {}x{}", w, h);
        mSurfaceWidth = w;
        mSurfaceHeight = h;
        boolean isValidState = (mCurrentState == STATE_PREPARED);
        boolean hasValidSize = (mVideoWidth == w && mVideoHeight == h);
        if (mMediaPlayer != null && isValidState && hasValidSize)
        {
            mHandler.removeCallbacks(mPreparedAsync);
            mHandler.post(mPreparedAsync);
        }
    }

    public void surfaceCreated(SurfaceHolder holder)
    {
        if (log.isDebugEnabled())
            log.debug("CONFIG surfaceCreated");
        if (holder == mSurfaceHolder && mMediaPlayer != null)
            return;
        if (mDisplayTexture != null)
            onSurfaceTextureDestroyed(mDisplayTexture);
        mSurfaceHolder = holder;
        openVideo();
    }

    public void surfaceDestroyed(SurfaceHolder holder)
    {
        if (holder != mSurfaceHolder)
            return;
        suspendForSurface(); // joins native consumers before returning to Android, unless the player is being left
        mSurfaceHolder = null;
        mSurfaceWidth = 0;
        mSurfaceHeight = 0;
    }

    private void saveUri()
    {
        if (mMediaPlayer != null)
        {
            try
            {
                mStopPosition = placeToKeep();
                mDuration = mMediaPlayer.getDuration();
            }
            catch (IllegalStateException e)
            {
            }
        }
        mSaveUri = mUri;
        mSaveStopPosition = mStopPosition;
    }

    private void restoreUri(boolean restartVideo)
    {
        if (log.isDebugEnabled())
            log.debug("restoreUri");
        mUri = mSaveUri;
        mStopPosition = mSaveStopPosition;
        if (restartVideo)
            openVideo();
    }

    @SuppressWarnings("deprecation") private boolean acquireFocus()
    {
        if (!mHasAudio)
            return true;
        if (mFocusGranted)
            return true;
        if (mFocusSuspended)
            return false;
        if (mFocusListener == null)
        {
            final int epoch = ++mFocusEpoch;
            mFocusListener = change ->
            {
                if (epoch == mFocusEpoch)
                    onAudioFocusChange(change);
            };
        }
        int result;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        {
            if (mAudioFocusRequest == null)
            {
                mAudioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                                         .setAudioAttributes(new AudioAttributes.Builder()
                                                                 .setUsage(AudioAttributes.USAGE_MEDIA)
                                                                 .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                                 .build())
                                         .setAcceptsDelayedFocusGain(false)
                                         // N5 (NOVA 6056f957): Android ducks the sound for a notification
                                         // and the video keeps playing.
                                         .setOnAudioFocusChangeListener(mFocusListener, mHandler)
                                         .build();
            }
            result = mAudioManager.requestAudioFocus(mAudioFocusRequest);
        }
        else
        {
            result = mAudioManager.requestAudioFocus(mFocusListener, AudioManager.STREAM_MUSIC,
                                                     AudioManager.AUDIOFOCUS_GAIN);
        }
        return mFocusGranted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    @Override public void start(int state)
    {
        if (mPlaybackEnding)
            return;
        mTargetState = STATE_PLAYING;
        pausedForJump = false;
        if (state == PlayerController.STATE_NORMAL)
        {
            mFocusSuspended = false;
            mResumeAfterFocusLoss = false;
        }
        if (networkSource() && networkReconnect == null &&
            (networkDisconnected || networkRecovery.longPause(SystemClock.elapsedRealtime())))
        {
            if (reconnectNetwork(networkDisconnected ? "paused_native_source" : "pause_over_60s", state))
                return;
        }
        networkRecovery.resumed();
        com.archos.medialib.PlaybackReadEvents.paused(mMediaPlayer, false);
        if (networkReconnect != null)
        {
            if (state == PlayerController.STATE_NORMAL)
                networkReconnect.playState = state;
            reconnectReady();
            if (networkReconnect != null)
                return;
        }
        if (!isInPlaybackState() || !mMetadataReady)
            return;
        if (!acquireFocus())
        {
            pausePlayback(PlayerController.STATE_OTHER);
            stayAwake(false);
            return;
        }
        mMediaPlayer.start();
        mCurrentState = STATE_PLAYING;
        stayAwake(true);
        if (mPlayerListener != null)
            mPlayerListener.onPlay(state);
        if (mEffectRenderer != null)
            mEffectRenderer.onPlay();
    }

    @Override public void pause(int state)
    {
        clearHdmiSwitch();
        mResumeAfterFocusLoss = false;
        mTargetState = STATE_PAUSED;
        pausedForJump = state == PlayerController.STATE_SEEK;
        pausePlayback(state);
    }

    private void pausePlayback(int state)
    {
        // TODO used to have if (PlayerService.sPlayerService != null) PlayerService.sPlayerService.saveVideoStateIfReady();
        if (log.isDebugEnabled())
            log.debug("pause");
        RuntimeException pauseFailure = null;
        if (isInPlaybackState())
        {
            if (networkSource() && !mIsBusy)
            {
                try
                {
                    mStopPosition = placeToKeep();
                    mDuration = getDuration();
                }
                catch (RuntimeException unavailable)
                {
                    mStopPosition = retainedNetworkPosition();
                }
            }
            // Queue pause even if a preceding native start has not completed yet.
            try
            {
                mMediaPlayer.pause();
                mCurrentState = STATE_PAUSED;
            }
            catch (RuntimeException unavailable)
            {
                if (!networkSource())
                    throw unavailable;
                pauseFailure = unavailable;
                mCurrentState = STATE_IDLE;
            }
        }
        if (mPlayerListener != null)
        {
            mPlayerListener.onPause(state);
        }
        else
        {
            if (log.isDebugEnabled())
                log.debug("pause: no listener");
        }
        if (pauseFailure != null)
        {
            networkRecovery.paused(SystemClock.elapsedRealtime());
            playbackReadFailed(mMediaPlayer, new java.io.IOException("Network decoder pause failed", pauseFailure));
            return;
        }
        // R487: a jump needs its data, so the line isn't held while the remote's own jump is under way.
        if (state != PlayerController.STATE_SEEK)
            pauseNetworkReads();
        /* on pause, Don't suspend when video is non local or can't seek */
        if (canSeekBackward() && canSeekForward())
        {
            if (log.isDebugEnabled())
                log.debug("pause: allow to go to sleep");
            stayAwake(false);
        }
        else
        {
            if (log.isDebugEnabled())
                log.debug("pause: do not sleep");
        }
    }

    // cache duration as mDuration for faster access
    @Override public int getDuration()
    {
        if (isInPlaybackState())
        {
            mDuration = mMediaPlayer.getDuration();
        }
        return mDuration;
    }

    public boolean hasSuspendedPosition()
    {
        return mUri != null && mStopPosition >= 0;
    }

    @Override public int getCurrentPosition()
    {
        if (isInPlaybackState())
        {
            int currentPos = mMediaPlayer.getCurrentPosition();
            if (log.isDebugEnabled())
                log.debug("getCurrentPosition: {}", currentPos);
            return currentPos;
        }
        else if (mStopPosition != -1)
        {
            return mStopPosition;
        }
        return 0;
    }

    @Override public int getBufferPosition()
    {
        return mBufferPosition;
    }

    @Override public int getRelativePosition()
    {
        return mRelativePosition;
    }

    @Override public void seekTo(int msec)
    {
        if (networkReconnect != null)
        {
            networkReconnect.target = msec;
            networkReconnect.positioned = false;
        }
        mStopPosition = msec;
        Diagnostics.event("seek", "target_ms", msec, "state", mCurrentState);
        if (log.isDebugEnabled())
            log.debug("seekTo: {} ms", msec);
        if (isInPlaybackState())
        {
            pendingJump().asked(msec);
            if (networkSource())
                com.archos.medialib.PlaybackReadEvents.paused(mMediaPlayer, false);
            if (playbackDiagnostics != null)
                playbackDiagnostics.seeking(msec, getType());
            if (mPlayerListener != null)
            {
                mPlayerListener.onSeekStart(msec);
            }
            // Test doubles skip field initialisers, so an unset chapter list counts as none.
            java.util.List<PlaybackChapters.Chapter> chapters = seekChapters;
            if (chapters == null)
            {
                chapters = java.util.List.of();
            }
            int pictureToken = seekLoading().begin(mMediaPlayer, msec, chapters);
            try
            {
                boolean tracked = pictureToken > 0 && mMediaPlayer instanceof AvosMediaPlayer &&
                    ((AvosMediaPlayer)mMediaPlayer).seekToTracked(msec, pictureToken);
                if (!tracked)
                {
                    seekLoading().result(mMediaPlayer, pictureToken, SeekLoadingSignal.State.UNAVAILABLE);
                    mMediaPlayer.seekTo(msec);
                }
                mIsBusy = true;
            }
            catch (RuntimeException failed)
            {
                seekLoading().result(mMediaPlayer, pictureToken, SeekLoadingSignal.State.FAILED);
                throw failed;
            }
        }
        else
        {
            mResumeCtx.setSeek(msec);
        }
    }

    /*
     * return true if MediaPlayer is seeking on network videos,
     * in that case, avoid to call any MediaPlayer method in order to prevent freeze.
     */
    @Override public boolean isBusy()
    {
        return mIsBusy && !isLocalVideo();
    }

    @Override public boolean isPlaying()
    {
        return isInPlaybackState() && mMediaPlayer.isPlaying();
    }

    public boolean isPauseRequested()
    {
        return mTargetState == STATE_PAUSED;
    }

    public boolean isPaused()
    {
        return networkDisconnected || (isInPlaybackState() && !mMediaPlayer.isPlaying());
    }

    @Override public boolean isInPlaybackState()
    {
        return (mMediaPlayer != null && mCurrentState != STATE_ERROR && mCurrentState != STATE_IDLE &&
                mCurrentState != STATE_PREPARING);
    }

    @Override public void setLooping(boolean enable)
    {
        if (mMediaPlayer != null)
            mMediaPlayer.setLooping(enable);
    }

    @Override public boolean isLocalVideo()
    {
        return mIsLocalVideo;
    }

    @Override public boolean canPause()
    {
        return mCanPause;
    }

    @Override public boolean canSeekBackward()
    {
        return mCanSeekBack;
    }

    @Override public boolean canSeekForward()
    {
        return mCanSeekForward;
    }

    /* 
     * Archos Part
     */

    public int getType()
    {
        if (mMediaPlayer == null)
            return -1;
        else
            return mMediaPlayer.getType();
    }

    public VideoMetadata getVideoMetadata()
    {
        return mVideoMetadata;
    }

    public String getErrorDesc()
    {
        return null;
    }

    public void checkSubtitles()
    {
        if (isInPlaybackState())
            mMediaPlayer.checkSubtitles(); // note that player checks also cache directory with avos
    }

    private final SubtitlePresentationGate subtitlePresentation = new SubtitlePresentationGate();

    /** Presentation gates never alter the chosen track or its persisted resume context. */
    public synchronized void setSubtitlePresentationSuppressed(String owner, boolean suppressed)
    {
        subtitlePresentation.set(owner, suppressed);
        if (isInPlaybackState() && mVideoMetadata != null)
        {
            mMediaPlayer.setSubtitleTrack(subtitlePresentation.track(mResumeCtx.mSubtitleTrack, -1));
        }
    }

    private int presentedSubtitleTrack(int selected)
    {
        return mVideoMetadata == null ? selected : subtitlePresentation.track(selected, -1);
    }

    @Override public boolean setSubtitleTrack(int stream)
    {
        mResumeCtx.setSubtitleTrack(stream);
        Diagnostics.event("subtitle_selection", "track", stream, "state", mCurrentState);
        if (log.isDebugEnabled())
            log.debug("setSubtitleTrack: select stream {}", stream);
        if (isInPlaybackState())
        {
            return mMediaPlayer.setSubtitleTrack(presentedSubtitleTrack(stream));
        }
        return true;
    }

    public int checkCurrentFileExists()
    {
        return mMediaPlayer != null ? mMediaPlayer.doesCurrentFileExists() : mLastExistState;
    }

    @Override public void setSubtitleDelay(int delay)
    {
        mResumeCtx.setSubtitleDelay(delay);
        if (isInPlaybackState())
        {
            mMediaPlayer.setSubtitleDelay(delay);
        }
    }

    /**
     * @param ratio
     * <ul>
     * <li> 1 : ntsc2pal : n = 25025, d = 24000
     * <li> 2 : pal2ntsc : n = 24000, d = 25025
     * <li> otherwise n=d=24000
     * </ul>
     */
    @Override public void setSubtitleRatio(int ratio)
    {
        switch (ratio)
        {
        case 1:
            setSubtitleRatio(25025, 24000);
            break;
        case 2:
            setSubtitleRatio(24000, 25025);
            break;
        default:
            setSubtitleRatio(24000, 24000);
            break;
        }
    }

    private void setSubtitleRatio(int n, int d)
    {
        mResumeCtx.setSubtitleRatio(n, d);
        if (isInPlaybackState())
        {
            try
            {
                mMediaPlayer.setSubtitleRatio(n, d);
            }
            catch (IllegalStateException e)
            {
                log.error("setSubtitleRatio fail", e);
            }
        }
    }

    @Override public boolean setAudioFilter(int n, boolean nightOn, int dialogue)
    {
        int enable = NightSound.forEngine(nightOn, dialogue);
        mResumeCtx.setAudioFilter(n, enable);
        if (isInPlaybackState())
        {
            mMediaPlayer.setAudioFilter(n, enable);
            return true;
        }
        return true;
    }

    static int selectRefreshModeId(float wantedFps, Display.Mode currentMode, Display.Mode[] supportedModes)
    {
        if (currentMode == null || supportedModes == null)
            return 0;
        int count = supportedModes.length;
        int[] ids = new int[count];
        int[] widths = new int[count];
        int[] heights = new int[count];
        float[] rates = new float[count];
        for (int i = 0; i < count; i++)
        {
            ids[i] = supportedModes[i].getModeId();
            widths[i] = supportedModes[i].getPhysicalWidth();
            heights[i] = supportedModes[i].getPhysicalHeight();
            rates[i] = supportedModes[i].getRefreshRate();
        }
        return selectRefreshModeId(wantedFps, currentMode.getPhysicalWidth(), currentMode.getPhysicalHeight(), ids,
                                   widths, heights, rates);
    }

    /**
     * The display mode for a video's frame rate (NOVA 6.6.10, 9480a403), at the current resolution: 1) the highest
     * rate that is a whole multiple of it, within rounding; 2) else the highest rate above it with the most even
     * judder; 3) else the highest rate there is. The order of the modes makes no difference. 0 for none. Pure.
     */
    static int selectRefreshModeId(float wantedFps, int width, int height, int[] ids, int[] widths, int[] heights,
                                   float[] rates)
    {
        if (wantedFps <= 0f || ids == null || ids.length == 0)
            return 0;
        final int tolerance = 10; // roundings (FireStick) make an exact multiple miss zero by a little
        int fps = Math.round(1001 * wantedFps);
        if (fps <= 0)
            return 0;
        int wanted = 0;
        int maxRhz = 0;
        boolean found = false;
        for (int i = 0; i < ids.length; i++)
        {
            int rhz = Math.round(1001 * rates[i]);
            if (widths[i] != width || heights[i] != height || rhz < fps - tolerance)
                continue;
            int metric = rhz % fps;
            int distance = Math.min(metric, fps - metric);
            if (distance < tolerance && rhz >= maxRhz)
            {
                found = true;
                maxRhz = rhz;
                wanted = ids[i];
            }
        }
        if (!found)
        {
            maxRhz = 0;
            int maxG = 0;
            for (int i = 0; i < ids.length; i++)
            {
                int rhz = Math.round(1001 * rates[i]);
                if (widths[i] != width || heights[i] != height || rhz <= fps)
                    continue;
                int k = rhz % fps;
                int g = Math.min(k, fps - k); // uneven frame durations in 1001 s
                if (g > maxG || g == maxG && rhz > maxRhz)
                {
                    found = true;
                    maxRhz = rhz;
                    maxG = g;
                    wanted = ids[i];
                }
            }
        }
        if (!found)
        {
            maxRhz = 0;
            for (int i = 0; i < ids.length; i++)
            {
                int rhz = Math.round(1001 * rates[i]);
                if (widths[i] == width && heights[i] == height && rhz > maxRhz)
                {
                    maxRhz = rhz;
                    wanted = ids[i];
                }
            }
        }
        if (log.isDebugEnabled())
            log.debug("CONFIG min judder: {} fps video, mode {} at {} (1001ths of a Hz)", wantedFps, wanted, maxRhz);
        return wanted;
    }

    public void setAvDelay(int delay)
    {
        mResumeCtx.setAvDelay(delay);
        if (isInPlaybackState())
        {
            mMediaPlayer.setAvDelay(audioOutput().forEngine(delay, passthroughWanted()));
        }
    }

    private AudioOutputState audioOutput = new AudioOutputState();

    /** Tests build a Player without its constructor. */
    private AudioOutputState audioOutput()
    {
        if (audioOutput == null)
            audioOutput = new AudioOutputState();
        return audioOutput;
    }

    private boolean passthroughWanted()
    {
        return CustomApplication.isPassthroughSupported() &&
            Integer.parseInt(PreferenceManager.getDefaultSharedPreferences(mContext)
                                 .getString("force_audio_passthrough_multiple", "0")) > 0;
    }

    PlayingAtItsBest.Out soundOut()
    {
        return audioOutput().out();
    }

    /** The film's own frames a second; 0 when it doesn't say. */
    double framesASecond()
    {
        VideoMetadata.VideoTrack video = mVideoMetadata == null ? null : mVideoMetadata.getVideoTrack();
        return video == null || video.fpsRate <= 0 || video.fpsScale <= 0 ? 0
            : (double) video.fpsRate / video.fpsScale;
    }

    private Display tv()
    {
        return mWindow == null || mWindow.getDecorView() == null ? null : mWindow.getDecorView().getDisplay();
    }

    /** What the TV draws at now; 0 when it can't be read. */
    double tvRate()
    {
        Display tv = tv();
        return tv == null ? 0 : tv.getRefreshRate();
    }

    /** The TV's mode for this film's frame rate; 0 when it has none that fits evenly. */
    private int fittingMode()
    {
        Display tv = tv();
        double fps = framesASecond();
        if (tv == null || fps <= 0)
            return 0;
        int id = selectRefreshModeId((float) fps, tv.getMode(), tv.getSupportedModes());
        for (Display.Mode mode : tv.getSupportedModes())
            if (mode.getModeId() == id)
                return PlayingAtItsBest.fits(fps, mode.getRefreshRate()) ? id : 0;
        return 0;
    }

    boolean tvCanMatch()
    {
        return fittingMode() != 0;
    }

    /** Asks the TV for this film's rate in the middle of it (#371, "Turn it on"). */
    void matchFrameRateNow()
    {
        int mode = fittingMode();
        if (mode == 0 || mode == tv().getMode().getModeId())
            return;
        beginHdmiSwitch();
        ScreenRate.changeAskedForFilm();
        LayoutParams lp = mWindow.getAttributes();
        lp.preferredDisplayModeId = mode;
        mWindow.setAttributes(lp);
    }

    /** The longest the sound can be held back now, in ms. */
    int longestAudioDelay()
    {
        return audioOutput().longestDelay(passthroughWanted());
    }

    public void setAvSpeed(float speed)
    {
        mResumeCtx.setAvSpeed(speed);
        if (isInPlaybackState())
        {
            mMediaPlayer.setAvSpeed(speed);
        }
    };

    @Override public boolean setAudioTrack(int stream)
    {
        mResumeCtx.setAudioTrack(stream);
        Diagnostics.event("audio_selection", "track", stream, "state", mCurrentState);
        if (log.isDebugEnabled())
            log.debug("setAudioTrack: select stream {}", stream);
        if (isInPlaybackState())
        {
            return mMediaPlayer.setAudioTrack(stream);
        }
        return true;
    }

    public void refreshAudioOutput()
    {
        if (isInPlaybackState() && mHasAudio)
        {
            mMediaPlayer.refreshAudioOutput();
        }
    }

    public void onAudioOutputChanged()
    {
        if (mPlaybackEnding)
            return;
        String signature = CustomApplication.getAudioOutputSignature();
        if (signature.equals(mAudioOutputSignature))
            return;
        if (mMediaPlayer == null || !mMetadataReady)
            return; // prepare applies the newest snapshot
        mAudioOutputSignature = signature;
        if (!mHasAudio)
            return;
        // Close serializes with seek/track switching and preserves the pending seek target.
        suspendForSurface(true);
        openVideo();
    }

    private void handleMetadata(IMediaPlayer mp)
    {
        if (log.isDebugEnabled())
            log.debug("handleMetadata");
        MediaMetadata data = mp.getMediaMetadata(IMediaPlayer.METADATA_ALL, IMediaPlayer.BYPASS_METADATA_FILTER);
        if (data != null)
        {
            long chapterDuration = data.has(IMediaPlayer.METADATA_KEY_DURATION)
                ? data.getInt(IMediaPlayer.METADATA_KEY_DURATION) : mDuration;
            seekChapters = PlaybackChapters.read(data, chapterDuration);
            if (data.has(IMediaPlayer.METADATA_KEY_NB_AUDIO_TRACK))
            {
                mHasAudio = data.getInt(IMediaPlayer.METADATA_KEY_NB_AUDIO_TRACK) > 0;
                if (data.has(IMediaPlayer.METADATA_KEY_CURRENT_AUDIO_TRACK))
                    mHasAudio &= data.getInt(IMediaPlayer.METADATA_KEY_CURRENT_AUDIO_TRACK) >= 0;
                mMetadataReady = true;
                if (!mHasAudio)
                {
                    abandonFocus();
                    mFocusSuspended = mResumeAfterFocusLoss = false;
                }
            }
            boolean enabledUpdate = false;

            if (data.has(IMediaPlayer.METADATA_KEY_PAUSE_AVAILABLE))
            {
                mCanPause = data.getBoolean(IMediaPlayer.METADATA_KEY_PAUSE_AVAILABLE);
                enabledUpdate = true;
            }
            if (data.has(IMediaPlayer.METADATA_KEY_SEEK_BACKWARD_AVAILABLE))
            {
                mCanSeekBack = data.getBoolean(IMediaPlayer.METADATA_KEY_SEEK_BACKWARD_AVAILABLE);
                enabledUpdate = true;
            }
            if (data.has(IMediaPlayer.METADATA_KEY_SEEK_FORWARD_AVAILABLE))
            {
                mCanSeekForward = data.getBoolean(IMediaPlayer.METADATA_KEY_SEEK_FORWARD_AVAILABLE);
                enabledUpdate = true;
            }
            if (enabledUpdate && mPlayerListener != null)
            {
                mPlayerListener.onOSDUpdate();
            }
            mVideoMetadata.setData(data);
            noteDecoder(data);

            if (mPlayerListener != null)
            {
                if (data.has(IMediaPlayer.METADATA_KEY_NB_VIDEO_TRACK))
                    mPlayerListener.onVideoMetadataUpdated(mVideoMetadata);
                if (data.has(IMediaPlayer.METADATA_KEY_NB_AUDIO_TRACK))
                {
                    int currentAudio = -1;
                    if (data.has(IMediaPlayer.METADATA_KEY_CURRENT_AUDIO_TRACK))
                        currentAudio = data.getInt(IMediaPlayer.METADATA_KEY_CURRENT_AUDIO_TRACK);
                    if (log.isDebugEnabled())
                        log.debug("handleMetadata: currentAudioTrack -1 -> {}, calling onAudioMetadataUpdated",
                                  currentAudio);
                    mPlayerListener.onAudioMetadataUpdated(mVideoMetadata, currentAudio);
                }
                if (data.has(IMediaPlayer.METADATA_KEY_NB_SUBTITLE_TRACK))
                {
                    int currentSubtitle = -1;
                    if (data.has(IMediaPlayer.METADATA_KEY_CURRENT_SUBTITLE_TRACK))
                        currentSubtitle = data.getInt(IMediaPlayer.METADATA_KEY_CURRENT_SUBTITLE_TRACK);
                    if (log.isDebugEnabled())
                        log.debug("handleMetadata: currentSubtitleTrack -1 -> {}, calling onSubtitleMetadataUpdated",
                                  currentSubtitle);
                    mPlayerListener.onSubtitleMetadataUpdated(mVideoMetadata, currentSubtitle);
                }
            }
        }
    }

    /* IMediaPlayer.Listener */
    public void onPrepared(IMediaPlayer mp)
    {
        if (mPlaybackEnding || mp != mMediaPlayer)
            return;
        if (playbackDiagnostics != null)
            playbackDiagnostics.prepared(mp, getType());
        Diagnostics.event("player_prepared", "backend", getType());
        OpenSteps steps = openSteps;
        if (steps != null)
        {
            steps.reached(OpenSteps.Step.FIRST_BYTES);
            steps.ended(false, null, mUri == null ? null : mUri.getScheme());
        }
        previewFrameRendered = false;
        outputEstablished = false;
        mCurrentState = STATE_PREPARED;
        if (mSurfaceController != null)
            mSurfaceController.setMediaPlayer(mMediaPlayer);

        // Get the capabilities of the player for this stream
        mCanPause = mCanSeekForward = mCanSeekBack = true;
        if (log.isDebugEnabled())
            log.debug("onPrepared: mCanPause={}, mCanSeekForward={}, mCanSeekBack={} -> handleMetadata", mCanPause,
                      mCanSeekForward, mCanSeekBack);
        handleMetadata(mMediaPlayer);

        // No audio tracks is a valid video session, including failed/absent audio decode.
        mMetadataReady = true;
        if (mHasAudio && !CustomApplication.getAudioOutputSignature().equals(mAudioOutputSignature))
        {
            onAudioOutputChanged();
            return;
        }
        mResumeCtx.onPrepared();

        if (mWindow != null)
        {

            View v = mWindow.getDecorView();
            Display d = v.getDisplay();

            setHdrCapabilities();

            boolean matchFrameRate = PreferenceManager.getDefaultSharedPreferences(mContext)
                                         .getBoolean("supernova_match_frame_rate", false);

            CustomApplication.setSupportedRefreshRates(getSupportedRefreshRates());

            VideoMetadata.VideoTrack video = mVideoMetadata.getVideoTrack();
            if (video != null)
            {
                float wantedFps = (float)((double)video.fpsRate / (double)video.fpsScale);
                mCurrentFps = wantedFps;
                // P121: the film's frame rate, the refresh-rate setting and what the switch will try.
                Display shown = mWindow == null || mWindow.getDecorView() == null ? null
                                                                                   : mWindow.getDecorView().getDisplay();
                Diagnostics.event("refresh_rate_switch", "video_fps", wantedFps, "setting", matchFrameRate,
                                  "route", matchFrameRate ? "display_mode" : "off",
                                  "refresh_hz_before", shown == null ? -1 : shown.getRefreshRate());

                if (matchFrameRate)
                {
                    LayoutParams lp = mWindow.getAttributes();
                    mWaitForNewRate = false;
                    if (lp != null && video != null && video.fpsRate > 0 && video.fpsScale > 0)
                    {
                        if (log.isDebugEnabled())
                            log.debug("CONFIG video.fpsRate={}, video.fpsScale={} -> wantedFps={}", video.fpsRate,
                                      video.fpsScale, wantedFps);
                        // select display mode of highest refresh rate matching 0 modulo fps
                        Display.Mode[] supportedModes = d.getSupportedModes();
                        Display.Mode currentMode = d.getMode();
                        int currentModeId = currentMode.getModeId();
                        if (log.isDebugEnabled())
                        {
                            log.debug("CONFIG current display mode is {}", currentMode);
                            for (Mode mode : supportedModes)
                                if (log.isDebugEnabled())
                                    log.debug("CONFIG display supported mode {}", mode);
                        }

                        // NOVA 6.6.10 (9480a403): the choice no longer depends on the modes' order or
                        // rounding, and falls back to the highest rate rather than none.
                        wantedModeId = selectRefreshModeId(wantedFps, currentMode, supportedModes);

                        if (wantedModeId != 0 && wantedModeId != currentModeId)
                        {
                            // apply new display mode
                            mWaitForNewRate = true;
                            numberRetries = NUMBER_RETRIES;
                            beginHdmiSwitch();
                            ScreenRate.changeAskedForFilm();
                            lp.preferredDisplayModeId = wantedModeId;
                            mWindow.setAttributes(lp);
                        }
                    }
                }
            }
            else
            {
                log.warn("onPrepared: videoTrack is null!");
            }
        }
        mHandler.post(mRefreshRateCheckerAsync);

        if (log.isDebugEnabled())
            log.debug("CONFIG technicalInfo: {}", CodecDiscovery.getTechnicalInfo(mContext));
    }

    public void onCompletion(IMediaPlayer mp)
    {
        if (mp != mMediaPlayer)
            return;
        seekLoading().reset();
        Diagnostics.event("playback_completed", "state", mCurrentState, "position_ms", getCurrentPosition(),
                          "duration_ms", getDuration());
        mCurrentState = STATE_PLAYBACK_COMPLETED;
        mTargetState = STATE_PLAYBACK_COMPLETED;
        if (mPlayerListener != null)
        {
            mPlayerListener.onCompletion();
        }
    }
    public int getVideoWidth()
    {
        return mVideoWidth;
    }
    public int getVideoHeight()
    {
        return mVideoHeight;
    }
    public double getVideoAspect()
    {
        return mVideoAspect;
    }
    public void onVideoSizeChanged(IMediaPlayer mp, int width, int height)
    {
        if (mp != mMediaPlayer)
            return;
        mVideoWidth = width;
        mVideoHeight = height;
        if (log.isDebugEnabled())
            log.debug("CONFIG OnVideoSizeChanged: {}x{}", mVideoWidth, mVideoHeight);
        mSurfaceController.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
        if (mEffectRenderer != null)
            mEffectRenderer.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
    }

    public void onVideoAspectChanged(IMediaPlayer mp, double aspect)
    {
        if (mp != mMediaPlayer)
            return;
        mVideoAspect = aspect;
        if (log.isDebugEnabled())
            log.debug("CONFIG OnVideoAspectChanged: {}", mVideoAspect);
        mSurfaceController.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
        if (mEffectRenderer != null)
            mEffectRenderer.setVideoSize(mVideoWidth, mVideoHeight, mVideoAspect);
    }

    public void onSeekComplete(IMediaPlayer mp)
    {
        if (mp != mMediaPlayer)
            return;
        if (playbackDiagnostics != null)
            playbackDiagnostics.seekCallback(mp, getType());
        if (log.isDebugEnabled())
            log.debug("onSeekComplete");
        if (mPlayerListener != null)
        {
            mPlayerListener.onSeekComplete();
        }
    }

    public void onAllSeekComplete(IMediaPlayer mp)
    {
        if (mp != mMediaPlayer)
            return;
        if (playbackDiagnostics != null)
            playbackDiagnostics.allSeeksComplete(mp, getType());
        mIsBusy = false;
        if (seekLoading().current().state() == SeekLoadingSignal.State.UNAVAILABLE)
            pendingJump().made(); // no picture will be told of
        // A film that stands paused holds its line again once the jump's own data has come.
        if (networkSource() && mTargetState == STATE_PAUSED && !pausedForJump)
            com.archos.medialib.PlaybackReadEvents.paused(mMediaPlayer, true);
        if (networkReconnect != null)
        {
            networkReconnect.positioned = true;
            reconnectReady();
            if (networkReconnect == null && mTargetState == STATE_PLAYING &&
                (mCurrentState == STATE_SURFACE_PREPARED || mCurrentState == STATE_PAUSED))
                start(reconnectPlayState());
        }
        if (mUpdateMetadata)
        {
            if (log.isDebugEnabled())
                log.debug("onAllSeekComplete: mUpdateMetadata = true -> handleMetadata");
            handleMetadata(mp);
            mUpdateMetadata = false;
        }
        else
        {
            if (log.isDebugEnabled())
                log.debug("onAllSeekComplete: mUpdateMetadata = false");
        }
        if (mPlayerListener != null)
        {
            mPlayerListener.onAllSeekComplete();
        }
    }

    public void onRelativePositionUpdate(IMediaPlayer mp, int permil)
    {
        if (mp != mMediaPlayer)
            return;
        mRelativePosition = permil;
    }

    public boolean onInfo(IMediaPlayer mp, int what, int extra)
    {
        if (mp != mMediaPlayer)
            return true;
        if (log.isDebugEnabled())
            log.debug("onInfo: {} {}", what, extra);
        switch (what)
        {
        case AvosMediaPlayer.MEDIA_INFO_SEEK_PICTURE_READY:
            seekLoading().result(mp, extra, SeekLoadingSignal.State.READY);
            if (seekLoading().current().state() == SeekLoadingSignal.State.READY)
                pendingJump().made();
            playbackOutput();
            return true;
        case AvosMediaPlayer.MEDIA_INFO_SEEK_PICTURE_FAILED:
            seekLoading().result(mp, extra, SeekLoadingSignal.State.FAILED);
            pendingJump().failed(SystemClock.elapsedRealtime());
            return true;
        case IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED:
            if (audioOutput().reported(extra, passthroughWanted()) && mResumeCtx.mAvDelay < 0 && isInPlaybackState())
                mp.setAvDelay(audioOutput().forEngine(mResumeCtx.mAvDelay, passthroughWanted()));
            return true;
        case 3: // Android MEDIA_INFO_VIDEO_RENDERING_START, also forwarded by compatible backends.
            if (mp == mMediaPlayer)
                playbackOutput();
            return true;
        case IMediaPlayer.MEDIA_INFO_BUFFERING_START:
        case IMediaPlayer.MEDIA_INFO_BUFFERING_END:
            if (PlayerService.sPlayerService != null)
                PlayerService.sPlayerService.seekThumbnailBuffering(what == IMediaPlayer.MEDIA_INFO_BUFFERING_START);
            return true;
        case IMediaPlayer.MEDIA_INFO_VIDEO_TRACK_LAGGING:
            Diagnostics.event("playback_late_frame_notice", "backend_extra", extra, "dropped_frame_count_available",
                              false, "av_drift_available", false);
            return true;
        case IMediaPlayer.MEDIA_INFO_METADATA_UPDATE:
            if (mIsBusy)
            {
                if (log.isDebugEnabled())
                    log.debug("onInfo: mIsBusy set mUpdateMetadata = true");
                mUpdateMetadata = true;
            }
            else
            {
                if (log.isDebugEnabled())
                    log.debug("onInfo: handleMetadata");
                handleMetadata(mp);
            }
            return true;
        case IMediaPlayer.MEDIA_INFO_AUDIO_SPEED_APPLIED:
            float appliedSpeed = extra / 1000.0f;
            if (log.isDebugEnabled())
                log.debug("onInfo: audio speed applied {}", appliedSpeed);
            if (mPlayerListener != null)
            {
                mPlayerListener.onAudioSpeedApplied(appliedSpeed);
            }
            return true;
        case IMediaPlayer.MEDIA_INFO_AUDIO_TRACK_APPLIED:
        case IMediaPlayer.MEDIA_INFO_AUDIO_TRACK_FAILED:
            if (mPlayerListener != null)
            {
                mPlayerListener.onAudioTrackSelectionCompleted(extra,
                                                               what == IMediaPlayer.MEDIA_INFO_AUDIO_TRACK_APPLIED);
            }
            return true;
        case IMediaPlayer.MEDIA_INFO_SUBTITLE_TRACK_APPLIED:
        case IMediaPlayer.MEDIA_INFO_SUBTITLE_TRACK_FAILED:
            if (what == IMediaPlayer.MEDIA_INFO_SUBTITLE_TRACK_FAILED)
                Diagnostics.event("subtitle_failed", "reason", "the engine could not show it", "track", extra);
            if (mPlayerListener != null)
            {
                mPlayerListener.onSubtitleTrackSelectionCompleted(
                    extra, what == IMediaPlayer.MEDIA_INFO_SUBTITLE_TRACK_APPLIED);
            }
            return true;
        default:
            return false;
        }
    }

    public boolean onError(IMediaPlayer mp, int errorCode, int errorQualCode, String msg)
    {
        if (mp == mMediaPlayer)
            seekLoading().reset();
        if (mp != mMediaPlayer)
            return true;
        if (networkReconnect != null)
        {
            if (reopenLater(errorCode))
                return true;
            cancelReconnect("failed");
        }
        else if (NetworkRecoveryPolicy.readError(errorCode, errorQualCode) && networkSource())
        {
            Diagnostics.event("stream_backend_read_error", "code", errorCode, "qualifier", errorQualCode, "message",
                              msg, "source_kind", Diagnostics.sourceType(mUri), "step", "reading",
                              "reason", PlayerErrorReason.of(errorCode, errorQualCode));
            if (reconnectNetwork("backend_read_error"))
                return true;
        }
        if (playbackDiagnostics != null)
            playbackDiagnostics.failed(mp);
        // Diagnostic strings pass through credential and location redaction.
        // Item 9: the reason, the step and the kind of source, never only the code (0.158.9: "1001, no reason").
        Diagnostics.event("player_error", "code", errorCode, "qualifier", errorQualCode, "state", mCurrentState,
                          "message", msg, "reason", PlayerErrorReason.of(errorCode, errorQualCode),
                          "step", mCurrentState <= STATE_PREPARING ? "opening" : "playing",
                          "source_kind", mUri == null || mUri.getScheme() == null ? "unknown" : mUri.getScheme());
        log.warn("onError: Error: {},{}", errorCode, errorQualCode);
        OpenSteps steps = openSteps;
        if (steps != null)
            steps.ended(true, PlayerErrorReason.of(errorCode, errorQualCode), mUri == null ? null : mUri.getScheme());
        // M3: a file that can't be read may be gone; if its server says so, it shows in Missing files at once.
        if (errorCode == 1001 && mUri != null)
            com.archos.mediacenter.video.health.MissingNow.check(mContext, mUri);
        // The service's error callback runs after stopPlayback destroys native position.
        // Capture the live point first; the existing service error handler persists it.
        if (Player.sPlayer == this && PlayerService.sPlayerService != null)
        {
            PlayerService.sPlayerService.checkpointBeforePlayerError();
        }
        mCurrentState = STATE_ERROR;
        mTargetState = STATE_ERROR;

        if (mp != null)
        {
            if (log.isDebugEnabled())
                log.debug("onError: handleMetadata");
            handleMetadata(mp);
        }
        //save "exist" state, may be useful later
        mLastExistState = mMediaPlayer != null ? mMediaPlayer.doesCurrentFileExists() : -1;
        stopPlayback();
        /* If an error handler has been supplied, use it and finish. */
        if (mPlayerListener != null)
        {
            return mPlayerListener.onError(errorCode, errorQualCode, msg);
        }
        else
        {
            return false;
        }
    }

    public void onBufferingUpdate(IMediaPlayer mp, int percent)
    {
        if (mp != mMediaPlayer)
            return;
        if (percent / 10 != mBufferPosition / 100)
            Diagnostics.event("buffering", "percent", percent, "state", mCurrentState);
        mBufferPosition = percent * 10;
        if (mPlayerListener != null)
        {
            mPlayerListener.onBufferingUpdate(percent);
        }
    }

    public void setListener(Listener listener)
    {
        mPlayerListener = listener;
    }

    /**
     * Tells the viewer once when playback that began on the hardware decoder falls back to software (NOVA 8372160).
     * Software-only playback and a forced software setting are not failures.
     */
    private void noteDecoder(MediaMetadata data)
    {
        noteDolbyVisionColours(data);
        int decoderKey = IMediaPlayer.METADATA_KEY_VIDEO_TRACK + IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DECODER;
        if (!data.has(decoderKey))
            return;
        int decoder = data.getInt(decoderKey);
        if (decoder == LibAvos.MP_DECODER_SW)
        {
            if (!mHardwareVideoDecoderSeen || mForceSoftwareDecoding || mSoftwareFallbackNotified || mPlaybackEnding)
                return;
            mSoftwareFallbackNotified = true;
            Diagnostics.event("video_software_fallback", "source_kind", Diagnostics.sourceType(mUri));
            Toast.makeText(mContext, "Hardware decoding failed. Playing with software decoding; it may stutter.",
                           Toast.LENGTH_LONG).show();
            return;
        }
        if (decoder == LibAvos.MP_DECODER_HW_OMX || decoder == LibAvos.MP_DECODER_HW_OMXCODEC
            || decoder == LibAvos.MP_DECODER_HW_MEDIACODEC || decoder == LibAvos.MP_DECODER_HW_OMXPLUS)
            mHardwareVideoDecoderSeen = true;
    }

    /** Says once per video that this Dolby Vision's colours can't be shown exactly (NOVA 4b0c390). */
    private void noteDolbyVisionColours(MediaMetadata data)
    {
        int key = IMediaPlayer.METADATA_KEY_VIDEO_TRACK +
            IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DOVI_COLOR_UNSUPPORTED;
        if (mDolbyVisionColoursNotified || mPlaybackEnding || mCurrentState == STATE_ERROR || !data.has(key) ||
            !data.getBoolean(key))
            return;
        mDolbyVisionColoursNotified = true;
        Diagnostics.event("dolby_vision_colours", "supported", false);
        Toast.makeText(mContext, "This Dolby Vision video's colours may look wrong on this TV.", Toast.LENGTH_LONG)
            .show();
    }

    public interface Listener
    {
        void onPrepared();
        default void onPlaybackEstablished()
        {
        }
        void onCompletion();
        boolean onError(int errorCode, int errorQualCode, String msg);
        void onSeekStart(int pos);
        void onSeekComplete();
        void onAllSeekComplete();
        void onPlay(int state);
        void onPause(int state);
        void onOSDUpdate();
        void onVideoMetadataUpdated(VideoMetadata vMetadata);
        void onAudioMetadataUpdated(VideoMetadata vMetadata, int currentAudio);
        void onSubtitleMetadataUpdated(VideoMetadata vMetadata, int currentSubtitle);
        void onBufferingUpdate(int percent);
        default void onAudioSpeedApplied(float speed)
        {
        }
        default void onAudioTrackSelectionCompleted(int track, boolean success)
        {
        }
        default void onSubtitleTrackSelectionCompleted(int track, boolean success)
        {
        }
    }

    public void finishActivity()
    {
        if (mContext instanceof PlayerActivity)
            ((PlayerActivity)mContext).finish();
    }

    public String getSupportedRefreshRates()
    {
        if (mWindow == null)
            return "";
        View view = mWindow.getDecorView();
        if (view == null)
            return "";
        Display display = view.getDisplay();
        if (display == null)
            return "";
        StringBuilder refreshRates = new StringBuilder();

        Display.Mode currentMode = display.getMode();
        if (currentMode == null)
            return "";
        Display.Mode[] supportedModes = display.getSupportedModes();
        if (supportedModes == null)
            return "";
        if (mCurrentRefreshRate < 1)
            mCurrentRefreshRate = currentMode.getRefreshRate();
        int currentWidth = currentMode.getPhysicalWidth();
        int currentHeight = currentMode.getPhysicalHeight();
        // Use TreeSet to maintain sorted order
        Set<Float> uniqueRefreshRates = new TreeSet<>();
        for (Display.Mode mode : supportedModes)
        {
            if (mode.getPhysicalWidth() == currentWidth && mode.getPhysicalHeight() == currentHeight)
            {
                // round refreshRate to 2 decimal places
                float refreshRate = Math.round(mode.getRefreshRate() * 100.0f) / 100.0f;
                uniqueRefreshRates.add(refreshRate);
            }
        }
        // Build the refresh rates string
        for (Float rate : uniqueRefreshRates)
        {
            refreshRates.append(rate).append("Hz, ");
        }
        // Remove trailing ", " in refreshRates and put the result into parenthesis i.e. ( at start and ) at end
        if (refreshRates.length() > 0)
        {
            refreshRates.setLength(refreshRates.length() - 2);
            refreshRates.insert(0, "(");
            refreshRates.append(")");
        }
        return refreshRates.toString();
    }

    public static String getRefreshRate()
    {
        return Math.round(mCurrentRefreshRate * 100.0f) / 100.0f + "Hz";
    }

    public static String getFps()
    {
        return Math.round(mCurrentFps * 100.0f) / 100.0f + "fps";
    }

    @SuppressWarnings("deprecation")
    // HdrCapabilities.getSupportedHdrTypes() deprecated API 34; Display.Mode.getSupportedHdrTypes() (API 30) is the replacement but this path covers API 24-29
    private void setHdrCapabilities()
    {
        resetHdrCapabilities();
        if (mWindow != null)
        {

            View v = mWindow.getDecorView();
            Display d = v != null ? v.getDisplay() : null;

            if (Build.VERSION.SDK_INT >= 24 && d != null)
            { // HDR capability check

                if (Build.VERSION.SDK_INT >= 26 && d.isHdr())
                    if (log.isDebugEnabled())
                        log.debug("CONFIG HDR display detected");

                Display.HdrCapabilities hdrCapabilities = d.getHdrCapabilities();
                if (hdrCapabilities != null)
                {
                    int[] hdrSupportedTypes = hdrCapabilities.getSupportedHdrTypes();
                    if (hdrSupportedTypes != null)
                    {
                        for (int hdrSupportedType : hdrSupportedTypes)
                        {
                            switch (hdrSupportedType)
                            {
                            case Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION:
                                if (log.isDebugEnabled())
                                    log.debug("CONFIG HDR dolby vision supported");
                                displaySupportsDoVi(true);
                                break;
                            case Display.HdrCapabilities.HDR_TYPE_HDR10:
                                if (log.isDebugEnabled())
                                    log.debug("CONFIG HDR10 supported");
                                displaySupportsHdr10(true);
                                break;
                            case Display.HdrCapabilities.HDR_TYPE_HLG:
                                if (log.isDebugEnabled())
                                    log.debug("CONFIG HDR HLG supported");
                                displaySupportsHdrHLG(true);
                                break;
                            case Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS:
                                if (log.isDebugEnabled())
                                    log.debug("CONFIG HDR10+ supported");
                                displaySupportsHdr10Plus(true);
                                break;
                            }
                        }
                    }
                }
            }
            else
            {
                displaySupportsDoVi(false);
                displaySupportsHdr10(false);
                displaySupportsHdrHLG(false);
                displaySupportsHdr10Plus(false);
            }
            if (Build.VERSION.SDK_INT >= 26)
            {
                mWindow.setColorMode(ActivityInfo.COLOR_MODE_HDR);
                if (log.isDebugEnabled())
                    log.debug("CONFIG setColorMode COLOR_MODE_HDR requested");
            }
        }
        else
        {
            displaySupportsDoVi(false);
            displaySupportsHdr10(false);
            displaySupportsHdrHLG(false);
            displaySupportsHdr10Plus(false);
        }
    }

    public static String getHdr(Context context)
    { // only works with API34...
        Window window = sPlayer == null ? null : sPlayer.mWindow;
        if (window == null || Build.VERSION.SDK_INT < 34)
        {
            return "";
        }
        View v = window.getDecorView();
        if (v == null)
        {
            return "";
        }
        Display d = v.getDisplay();
        if (d == null)
        {
            return "";
        }
        Display.Mode currentMode = d.getMode();
        if (currentMode == null)
        {
            return "";
        }
        int[] hdrSupportedTypes = currentMode.getSupportedHdrTypes();
        if (hdrSupportedTypes == null)
        {
            return "";
        }
        int hdrBitMask = 0;
        for (int hdrSupportedType : hdrSupportedTypes)
        {
            switch (hdrSupportedType)
            {
            case Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION:
                hdrBitMask |= 8;
                break;
            case Display.HdrCapabilities.HDR_TYPE_HDR10:
                hdrBitMask |= 1;
                break;
            case Display.HdrCapabilities.HDR_TYPE_HLG:
                hdrBitMask |= 2;
                break;
            case Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS:
                hdrBitMask |= 4;
                break;
            }
        }
        return getHdrScreenCapabilities(context, hdrBitMask);
    }

    public int getSurfaceControllerHeight()
    {
        if (mSurfaceController == null)
            return 0;
        return mSurfaceController.getViewHeight();
    }
    public int getSurfaceControllerWidth()
    {
        if (mSurfaceController == null)
            return 0;
        return mSurfaceController.getViewWidth();
    }
    public boolean isFloatingPlayer()
    {
        return mContext instanceof FloatingPlayerService;
    }
}
