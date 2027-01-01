package com.archos.mediacenter.video.player;

import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoUtils;

import java.util.regex.Pattern;

/**
 * Settings › Audio › Never pick commentary or audio description (#367, F11; on): a track of the film-makers talking,
 * or one that describes the picture, is only ever chosen by hand, as long as the video has another.
 */
public final class MainAudio
{
    public static final String KEY = "supernova_main_audio_only";

    private static final int MARKS = VideoUtils.AV_DISPOSITION_COMMENT | VideoUtils.AV_DISPOSITION_VISUAL_IMPAIRED |
                                     VideoUtils.AV_DISPOSITION_DESCRIPTIONS;
    /** What such a track is called where its file doesn't mark it, in the languages discs come in. */
    private static final Pattern NAMED = Pattern.compile(
        "(?i)comment(ary|aire)|kommentar|coment[aá]rio|audio[- ]?descri|descriptive|described video|\\bDVS\\b");

    private MainAudio()
    {
    }

    static boolean extra(VideoMetadata.AudioTrack track)
    {
        return track != null &&
               ((track.disposition & MARKS) != 0 || track.name != null && NAMED.matcher(track.name).find());
    }

    /** Which tracks may not be picked; none of them when the setting is off or the video has nothing else. */
    static boolean[] leftOut(Context context, VideoMetadata video)
    {
        int tracks = video.getAudioTrackNb();
        boolean[] left = new boolean[tracks];
        if (!PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY, true))
        {
            return left;
        }
        boolean another = false;
        for (int i = 0; i < tracks; i++)
        {
            VideoMetadata.AudioTrack track = video.getAudioTrack(i);
            left[i] = extra(track);
            another |= !left[i] && track.supported;
        }
        return another ? left : new boolean[tracks];
    }
}
