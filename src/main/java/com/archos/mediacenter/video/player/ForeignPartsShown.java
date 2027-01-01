package com.archos.mediacenter.video.player;

import android.view.ViewGroup;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoMetadata.SubtitleTrack;

import java.util.Locale;

/** The subtitles for a film's foreign parts alone, started and stopped with the film that is playing. */
final class ForeignPartsShown
{
    private final PlayerActivity activity;
    private ForeignPartsOverlay shown;
    private int asked;

    ForeignPartsShown(PlayerActivity activity)
    {
        this.activity = activity;
    }

    void restart()
    {
        stop();
        ForeignParts.Chosen chosen = chosenSubtitle();
        int now = asked;
        ForeignPartsOverlay.start((ViewGroup)activity.mRootView, activity.mUri, chosen,
                                  () -> activity.mPlayer == null ? 0 : activity.mPlayer.getCurrentPosition(),
                                  () -> now == asked, overlay -> shown = overlay);
    }

    /** Null while no subtitle is shown. */
    private ForeignParts.Chosen chosenSubtitle()
    {
        try
        {
            VideoMetadata metadata = activity.mPlayer.getVideoMetadata();
            SubtitleTrack track = metadata.getSubtitleTrack(activity.mVideoInfo.subtitleTrack);
            if (track == null)
                return null;
            String reading = PreferenceManager.getDefaultSharedPreferences(activity).getString(
                "favSubLang", Locale.getDefault().getLanguage());
            if (track.isExternal)
                return new ForeignParts.Chosen(track.path, -1, reading);
            int inside = 0;
            for (int i = 0; i < activity.mVideoInfo.subtitleTrack; i++)
                if (!metadata.getSubtitleTrack(i).isExternal)
                    inside++;
            return new ForeignParts.Chosen(null, inside, track.language);
        }
        catch (RuntimeException noTrack)
        {
            return null;
        }
    }

    void stop()
    {
        asked++;
        if (shown != null)
        {
            shown.stop();
            shown = null;
        }
    }
}
