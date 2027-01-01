package com.archos.mediacenter.video.player;

import android.content.Intent;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What a phone, the voice assistant or another app asks of the film through Android's media session (#386). */
final class FromAPhone extends MediaSession.Callback
{
    private static final Logger log = LoggerFactory.getLogger(FromAPhone.class);

    private final PlayerService service;

    FromAPhone(PlayerService service)
    {
        this.service = service;
    }

    @Override public void onPlay()
    {
        super.onPlay();
        service.playbackInteraction();
        log.debug("onPlay");
        if (Player.sPlayer != null)
        {
            // An explicit Play may resume after a permanent focus loss.
            Player.sPlayer.start(PlayerController.STATE_NORMAL);
            service.updateNowPlayingState();
        }
    }

    @Override public void onPause()
    {
        super.onPause();
        service.playbackInteraction();
        log.debug("onPause");
        if (Player.sPlayer != null)
        {
            Player.sPlayer.pause(PlayerController.STATE_OTHER);
            service.updateNowPlayingState();
        }
    }

    @Override public void onRewind()
    {
        jump(-1);
    }

    @Override public void onFastForward()
    {
        jump(1);
    }

    @Override public void onSeekTo(long position)
    {
        service.playbackInteraction();
        seek(position);
    }

    @Override public boolean onMediaButtonEvent(Intent mediaButtonIntent)
    {
        service.playbackInteraction();
        return service.handleMediaButton(mediaButtonIntent) || super.onMediaButtonEvent(mediaButtonIntent);
    }

    /** The remote's own step. */
    private void jump(int way)
    {
        service.playbackInteraction();
        if (service.mPlayer != null)
        {
            seek((long) service.mPlayer.getCurrentPosition() + way * PlayerChoices.jumpMs(service, way));
        }
    }

    private void seek(long position)
    {
        Player player = service.mPlayer;
        if (player == null || !(player.canSeekBackward() && player.canSeekForward()))
        {
            return;
        }
        int end = player.getDuration();
        long within = Math.max(0, end > 0 ? Math.min(position, end - 1) : position);
        player.seekTo((int) within);
    }

    /** Where the film is, so a phone can show it; unknown until it plays. */
    long position()
    {
        Player player = service.mPlayer;
        return player != null && service.mPlayerState != PlayerService.PlayerState.PREPARING &&
            player.getDuration() > 0 ? player.getCurrentPosition() : PlaybackState.PLAYBACK_POSITION_UNKNOWN;
    }
}
