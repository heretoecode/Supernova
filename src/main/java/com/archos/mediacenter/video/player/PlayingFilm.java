package com.archos.mediacenter.video.player;

import android.net.Uri;
import android.view.View;
import android.widget.SeekBar;

import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.ConnectionFigures;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoMetadata.SubtitleTrack;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import com.archos.mediacenter.video.utils.VideoUtils;

import java.util.Locale;

/**
 * The film that is playing, as the player's two helpers need it (#371): "What did they say?", which goes back a little
 * with subtitles and never changes what was chosen, and "Playing at its best?", which asks how it plays.
 */
final class PlayingFilm implements WhatDidTheySay.Film
{
    private final PlayerActivity activity;

    PlayingFilm(PlayerActivity activity)
    {
        this.activity = activity;
    }

    private Player player()
    {
        return activity.mPlayer;
    }

    private PlayerController bar()
    {
        return activity.mPlayerController;
    }

    private VideoDbInfo info()
    {
        return activity.mVideoInfo;
    }

    /** Only the film, or the bar under it: no button, card or menu has the remote. */
    boolean nothingWaitsForOk()
    {
        View focused = activity.getCurrentFocus();
        return player() != null && player().isInPlaybackState() && bar() != null &&
            !bar().panelOpen() && !bar().isTVMenuDisplayed() &&
            (focused == null || focused == activity.mPlayerControllerPlaceholder || focused instanceof SeekBar ||
             !focused.isClickable() || !focused.isShown());
    }

    @Override public int position()
    {
        return player() == null ? 0 : player().getCurrentPosition();
    }

    @Override public void playFrom(int ms)
    {
        if (player() == null)
            return;
        if (bar() != null)
            bar().hide();
        player().seekTo(ms);
        if (!player().isPlaying())
            player().start(PlayerController.STATE_NORMAL);
    }

    private int tracks()
    {
        VideoMetadata metadata = player() == null ? null : player().getVideoMetadata();
        return metadata == null ? 0 : metadata.getSubtitleTrackNb();
    }

    @Override public boolean reading()
    {
        return info() != null && info().subtitleTrack >= 0 && info().subtitleTrack < tracks();
    }

    @Override public int track()
    {
        SubtitleTrack[] tracks = new SubtitleTrack[tracks()];
        if (tracks.length == 0)
            return -1;
        VideoMetadata metadata = player().getVideoMetadata();
        String[] languages = new String[tracks.length];
        for (int i = 0; i < tracks.length; i++)
        {
            tracks[i] = metadata.getSubtitleTrack(i);
            languages[i] = tracks[i] == null ? "" : PlayerActivity.subtitleLanguage(tracks[i], metadata);
        }
        VideoMetadata.AudioTrack spoken =
            info() != null && info().audioTrack >= 0 && info().audioTrack < metadata.getAudioTrackNb()
                ? metadata.getAudioTrack(info().audioTrack) : null;
        return WhatDidTheySay.choose(tracks, languages,
                                     activity.mPreferences.getString("favSubLang", Locale.getDefault().getLanguage()),
                                     spoken == null ? "" : spoken.language);
    }

    @Override public void show(int track)
    {
        if (player() == null)
            return;
        // The foreign parts are in these subtitles too: never both.
        if (track >= 0)
            activity.foreignParts.stop();
        player().setSubtitleTrack(track);
        if (track < 0 && info() != null && !activity.isFinishing())
            activity.foreignParts.restart();
    }

    boolean canCheck()
    {
        return player() != null && player().isInPlaybackState() && player().getVideoMetadata() != null;
    }

    /** "Playing at its best?" (#371). */
    void check(Runnable closed)
    {
        PlayingAtItsBestPanel.show(activity, this::asItPlays, this::matchFrameRate, closed);
    }

    private void matchFrameRate()
    {
        activity.mPreferences.edit().putBoolean(VideoPreferencesCommon.KEY_ACTIVATE_REFRESHRATE_SWITCH, true).apply();
        if (player() != null)
            player().matchFrameRateNow();
    }

    private PlayingAtItsBest.Now asItPlays()
    {
        PlayingAtItsBest.Now now = new PlayingAtItsBest.Now();
        now.noun = activity.playingEpisode() ? "episode" : "film";
        VideoMetadata metadata = player() == null ? null : player().getVideoMetadata();
        if (metadata == null)
            return now;
        now.width = metadata.getVideoWidth();
        now.height = metadata.getVideoHeight();
        VideoMetadata.VideoTrack video = metadata.getVideoTrack();
        if (video != null)
        {
            now.codec = video.format;
            now.range = PlayWhichCopy.rangeName(video.dynamicRange());
            if (video.dolbyVisionProfile > 0)
                now.range += " " + video.dolbyVisionProfile +
                    (video.dolbyVisionCompatibility > 0 ? "." + video.dolbyVisionCompatibility : "");
            now.decoder = video.decoder;
        }
        now.fps = player().framesASecond();
        now.hz = player().tvRate();
        now.canMatch = player().tvCanMatch();
        now.matching = activity.mPreferences.getBoolean(VideoPreferencesCommon.KEY_ACTIVATE_REFRESHRATE_SWITCH, false);
        now.softwareChosen = activity.mPreferences.getBoolean("force_software_decoding", false) ||
            "1".equals(activity.mPreferences.getString("dec_choice", "0"));
        if (PlayerService.sPlayerService != null)
        {
            long[] dropped = PlayerService.sPlayerService.droppedFrames();
            now.dropped = dropped[0];
            now.watchedMs = dropped[1];
        }
        soundAsItPlays(now, metadata);
        connectionAsItPlays(now, metadata);
        return now;
    }

    private void soundAsItPlays(PlayingAtItsBest.Now now, VideoMetadata metadata)
    {
        int chosen = info() == null ? -1 : info().audioTrack;
        now.hasSound = metadata.getAudioTrackNb() > 0;
        VideoMetadata.AudioTrack audio =
            chosen >= 0 && chosen < metadata.getAudioTrackNb() ? metadata.getAudioTrack(chosen) : null;
        if (audio != null)
        {
            TrackDetails details = TrackDetails.audio(audio);
            now.sound = (details.format() + " " + details.channels()).trim();
        }
        now.out = player().soundOut();
    }

    private void connectionAsItPlays(PlayingAtItsBest.Now now, VideoMetadata metadata)
    {
        Uri file = activity.mUri;
        if (file != null && "content".equals(file.getScheme()))
        {
            String path = VideoUtils.getFileUriStringFromContentUri(activity, file.toString());
            file = path == null ? file : Uri.parse(path);
        }
        boolean here = file == null || FileUtils.isLocal(file);
        now.place = PlaceName.of(activity, file);
        now.placeIcon = PlaceName.onDrive(file) ? "usbdrive" : here ? "internal-storage" : "integration";
        int duration = player().getDuration();
        VideoMetadata.VideoTrack video = metadata.getVideoTrack();
        // A file's size over its length is what it needs; failing that, what the picture alone says it does.
        if (metadata.getFileSize() > 0 && duration > 0)
            now.needs = metadata.getFileSize() * 1000.0 / duration;
        else if (video != null && video.bitRate > 0)
            now.needs = video.bitRate * 1000.0 / 8;
        ConnectionFigures.Did week = Diagnostics.connectionWeek().get(Diagnostics.placeOf(file));
        if (week != null && week.speed() > 0)
            now.reads = week.speed() * 1024 * 1024;
        int buffered = player().getBufferPosition();
        if (!here && buffered >= 0 && duration > 0)
        {
            now.aheadStepMs = duration / 100;
            now.aheadMs = Math.max(0, (long) duration * buffered / 1000 - player().getCurrentPosition());
        }
    }
}
