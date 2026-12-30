package com.archos.mediacenter.video.player;

import android.net.Uri;

import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Feeds the Chapters · Episodes strip from the running player, using the engine hooks from Codex's Part B. */
final class PlayerStripSource implements PlayerPartsStrip.Source
{
    private final PlayerActivity activity;

    PlayerStripSource(PlayerActivity activity)
    {
        this.activity = activity;
    }

    @Override
    public PlaybackParts parts()
    {
        Player player = Player.sPlayer;
        if (player == null || player.getDuration() <= 0)
            return null;
        VideoMetadata metadata = player.getVideoMetadata();
        List<PlaybackChapters.Chapter> embedded =
            metadata == null ? Collections.emptyList() : metadata.getChapters();
        return activity.previewParts(embedded, player.getDuration()).numbered();
    }

    @Override
    public List<PlaybackEpisodes.Item> episodes()
    {
        PlayerService service = PlayerService.sPlayerService;
        return service == null ? Collections.emptyList() : service.previewSeasonEpisodes();
    }

    @Override
    public long positionMs()
    {
        Player player = Player.sPlayer;
        return player == null ? 0 : player.getCurrentPosition();
    }

    @Override
    public long currentEpisodeId()
    {
        PlayerService service = PlayerService.sPlayerService;
        if (service == null || service.getVideoInfo() == null)
            return -1;
        return service.getVideoInfo().id;
    }

    @Override
    public PartPictures.FrameSource frames()
    {
        PlayerService service = PlayerService.sPlayerService;
        return service == null ? null : service.partFrameSource();
    }

    @Override
    public Uri backdrop()
    {
        PlayerService service = PlayerService.sPlayerService;
        VideoDbInfo plays = service == null ? null : service.getVideoInfo();
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (plays == null || library == null)
        {
            return null;
        }
        for (PreviewLibraryLoader.Entry entry : plays.isShow ? library.episodes : library.movies)
        {
            if (entry.media instanceof Video && ((Video) entry.media).getId() == plays.id)
            {
                return ((Video) entry.media).getPreviewBackdrop();
            }
        }
        return null;
    }

    /** One file, whichever way its address is written (#292). */
    static boolean samePlace(Uri one, Uri other)
    {
        return one != null && other != null
            && Objects.equals(FileUtils.getMediaDbPath(one), FileUtils.getMediaDbPath(other));
    }

    @Override
    public void seekTo(long positionMs)
    {
        Player player = Player.sPlayer;
        if (player != null)
            player.seekTo((int)Math.min(Integer.MAX_VALUE, positionMs));
    }

    @Override
    public void playEpisode(PlaybackEpisodes.Item item)
    {
        PlayerService service = PlayerService.sPlayerService;
        if (service != null && item != null)
            service.previewPlayEpisode(item.id, item.uri);
    }
}
