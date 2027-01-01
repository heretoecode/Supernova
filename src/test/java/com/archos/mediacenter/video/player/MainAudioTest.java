package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** #367, F11: a commentary or an audio description is never what a video starts with. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class MainAudioTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    private static VideoMetadata.AudioTrack track(String name, int disposition, boolean supported)
    {
        VideoMetadata.AudioTrack track = mock(VideoMetadata.AudioTrack.class);
        ReflectionHelpers.setField(track, "name", name);
        ReflectionHelpers.setField(track, "disposition", disposition);
        ReflectionHelpers.setField(track, "supported", supported);
        return track;
    }

    private static VideoMetadata video(VideoMetadata.AudioTrack... tracks)
    {
        VideoMetadata video = mock(VideoMetadata.class);
        when(video.getAudioTrackNb()).thenReturn(tracks.length);
        for (int i = 0; i < tracks.length; i++)
        {
            when(video.getAudioTrack(i)).thenReturn(tracks[i]);
        }
        return video;
    }

    @Test
    public void theyAreKnownByTheirMarkOrTheirName()
    {
        assertTrue(MainAudio.extra(track("English", VideoUtils.AV_DISPOSITION_COMMENT, true)));
        assertTrue(MainAudio.extra(track("English", VideoUtils.AV_DISPOSITION_VISUAL_IMPAIRED, true)));
        assertTrue(MainAudio.extra(track("Director's Commentary", 0, true)));
        assertTrue(MainAudio.extra(track("English (Audio Description)", 0, true)));
        assertTrue(MainAudio.extra(track("Commentaire audio", 0, true)));
        assertFalse(MainAudio.extra(track("English 5.1", VideoUtils.AV_DISPOSITION_DEFAULT, true)));
        assertFalse(MainAudio.extra(track(null, 0, true)));
    }

    @Test
    public void theyAreLeftOutWhileThereIsAnother()
    {
        VideoMetadata.AudioTrack commentary = track("Commentary", 0, true);
        VideoMetadata.AudioTrack film = track("Japanese", 0, true);
        assertArrayEquals(new boolean[] {true, false}, MainAudio.leftOut(context, video(commentary, film)));
        assertArrayEquals("nothing else to play", new boolean[] {false},
                          MainAudio.leftOut(context, video(commentary)));
        assertArrayEquals("the other can't be played here", new boolean[] {false, false},
                          MainAudio.leftOut(context, video(commentary, track("Japanese", 0, false))));
        PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean(MainAudio.KEY, false).commit();
        assertArrayEquals(new boolean[] {false, false}, MainAudio.leftOut(context, video(commentary, film)));
    }
}
