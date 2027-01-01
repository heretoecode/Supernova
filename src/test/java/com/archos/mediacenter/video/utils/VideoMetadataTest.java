package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;

import com.archos.medialib.IMediaPlayer;
import com.archos.medialib.MediaMetadata;
import com.archos.mediaprovider.video.VideoStore;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.HashMap;
import java.util.Map;

/** #388 (R459): what the player says about a file is read whole, and nothing is made up where it says nothing. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class VideoMetadataTest
{
    private static final int VIDEO = IMediaPlayer.METADATA_KEY_VIDEO_TRACK;
    private static final int AUDIO = IMediaPlayer.METADATA_KEY_AUDIO_TRACK;
    private static final int SUBTITLE = IMediaPlayer.METADATA_KEY_SUBTITLE_TRACK;

    private final Map<Integer, Object> said = new HashMap<>();

    private VideoMetadata read()
    {
        MediaMetadata data = Mockito.mock(MediaMetadata.class);
        Mockito.when(data.has(Mockito.anyInt())).thenAnswer(call -> said.containsKey(call.getArgument(0)));
        Mockito.when(data.getInt(Mockito.anyInt())).thenAnswer(call -> said.get(call.getArgument(0)));
        Mockito.when(data.getLong(Mockito.anyInt())).thenAnswer(call -> said.get(call.getArgument(0)));
        Mockito.when(data.getBoolean(Mockito.anyInt())).thenAnswer(call -> said.get(call.getArgument(0)));
        Mockito.when(data.getString(Mockito.anyInt())).thenAnswer(call -> said.get(call.getArgument(0)));
        VideoMetadata metadata = new VideoMetadata();
        metadata.setData(data);
        return metadata;
    }

    private void aFilm()
    {
        said.put(IMediaPlayer.METADATA_KEY_FILE_SIZE, 9_000_000_000L);
        said.put(IMediaPlayer.METADATA_KEY_DURATION, 7_200_000);
        said.put(IMediaPlayer.METADATA_KEY_VIDEO_WIDTH, 3840);
        said.put(IMediaPlayer.METADATA_KEY_VIDEO_HEIGHT, 1600);
        said.put(IMediaPlayer.METADATA_KEY_NB_VIDEO_TRACK, 1);
        said.put(VIDEO + IMediaPlayer.METADATA_KEY_VIDEO_TRACK_FORMAT, "HEVC");
        said.put(VIDEO + IMediaPlayer.METADATA_KEY_VIDEO_TRACK_BIT_RATE, 24_000);
        said.put(VIDEO + IMediaPlayer.METADATA_KEY_VIDEO_TRACK_FPS_RATE, 24);
        said.put(IMediaPlayer.METADATA_KEY_NB_AUDIO_TRACK, 2);
        int second = AUDIO + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_MAX;
        said.put(AUDIO + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_FORMAT, "TrueHD");
        said.put(AUDIO + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_CHANNELS, "7.1");
        said.put(AUDIO + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_SUPPORTED, true);
        said.put(second + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_FORMAT, "AAC");
        said.put(second + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_CHANNELS, "Stereo");
        said.put(second + IMediaPlayer.METADATA_KEY_AUDIO_TRACK_LANGUAGE, "fr");
        said.put(IMediaPlayer.METADATA_KEY_NB_SUBTITLE_TRACK, 3);
        int next = IMediaPlayer.METADATA_KEY_SUBTITLE_TRACK_MAX;
        said.put(SUBTITLE + IMediaPlayer.METADATA_KEY_SUBTITLE_TRACK_LANGUAGE, "en");
        said.put(SUBTITLE + next + IMediaPlayer.METADATA_KEY_SUBTITLE_TRACK_PATH, "");
        said.put(SUBTITLE + 2 * next + IMediaPlayer.METADATA_KEY_SUBTITLE_TRACK_PATH, "/fixture/film.en.srt");
    }

    @Test
    public void everyTrackIsReadInItsPlace()
    {
        aFilm();
        VideoMetadata film = read();
        assertEquals(9_000_000_000L, film.getFileSize());
        assertEquals(7_200_000, film.getDuration());
        assertEquals(3840, film.getVideoWidth());
        assertEquals(1600, film.getVideoHeight());
        assertEquals("HEVC", film.getVideoTrack().format);
        assertEquals(24_000, film.getVideoTrack().bitRate);
        assertEquals(2, film.getAudioTrackNb());
        assertEquals("7.1", film.getAudioTrack(0).channels);
        assertTrue(film.getAudioTrack(0).supported);
        assertFalse(film.getAudioTrack(1).supported);
        assertEquals("fr", film.getAudioTrack(1).language);
        assertEquals(3, film.getSubtitleTrackNb());
        assertFalse("inside the file", film.getSubtitleTrack(0).isExternal);
        assertFalse("inside the file", film.getSubtitleTrack(1).isExternal);
        assertTrue("beside the file", film.getSubtitleTrack(2).isExternal);
    }

    @Test
    public void pastTheLastTrackThereIsNothing()
    {
        aFilm();
        VideoMetadata film = read();
        assertNull(film.getAudioTrack(2));
        assertNull(film.getSubtitleTrack(3));
        assertNull("no subtitles chosen", film.getSubtitleTrack(-1));
        VideoMetadata nothing = new VideoMetadata();
        assertNull(nothing.getAudioTrack(0));
        assertNull(nothing.getSubtitleTrack(0));
        assertEquals(0, nothing.getAudioTrackNb());
        assertEquals(0, nothing.getSubtitleTrackNb());
    }

    @Test
    public void aFileThatSaysNothingHasNoTracks()
    {
        said.put(IMediaPlayer.METADATA_KEY_NB_VIDEO_TRACK, 0);
        said.put(IMediaPlayer.METADATA_KEY_NB_AUDIO_TRACK, 0);
        said.put(IMediaPlayer.METADATA_KEY_NB_SUBTITLE_TRACK, 0);
        VideoMetadata silent = read();
        assertNull(silent.getVideoTrack());
        assertEquals(0, silent.getAudioTrackNb());
        assertEquals(0, silent.getSubtitleTrackNb());
        assertEquals(0, silent.getDuration());
        assertEquals(0, silent.getFileSize());
    }

    @Test
    public void aCopyKeepsItAll()
    {
        aFilm();
        VideoMetadata copy = new VideoMetadata(read());
        assertEquals(9_000_000_000L, copy.getFileSize());
        assertEquals(7_200_000, copy.getDuration());
        assertEquals("HEVC", copy.getVideoTrack().format);
        assertEquals(2, copy.getAudioTrackNb());
        assertEquals(3, copy.getSubtitleTrackNb());
        assertEquals(0, new VideoMetadata(new VideoMetadata()).getAudioTrackNb());
    }

    @Test
    public void theLibraryKeepsWhatWasRead() throws Exception
    {
        aFilm();
        ContentValues kept = read().toContentValues();
        assertEquals("3840", kept.getAsString("width"));
        assertEquals("1600", kept.getAsString("height"));
        assertEquals("HEVC", kept.getAsString(VideoStore.Video.VideoColumns.ARCHOS_CALCULATED_VIDEO_FORMAT));
        assertEquals("2400",
                     kept.getAsString(VideoStore.Video.VideoColumns.ARCHOS_FRAMES_PER_THOUSAND_SECONDS));
        JSONArray sound = new JSONObject(
            kept.getAsString(VideoStore.Video.VideoColumns.ARCHOS_CALCULATED_BEST_AUDIOTRACK_FORMAT))
                              .getJSONArray("audiotracks");
        assertEquals(2, sound.length());
        assertEquals("TrueHD", sound.getJSONObject(0).getString("format"));
        assertEquals("Stereo", sound.getJSONObject(1).getString("channels"));
    }

    @Test
    public void aProfileHasItsName()
    {
        assertEquals("Baseline Profile", VideoMetadata.getH264ProfileName(66));
        assertEquals("Main Profile", VideoMetadata.getH264ProfileName(77));
        assertEquals("Extended Profile", VideoMetadata.getH264ProfileName(88));
        assertEquals("High Profile", VideoMetadata.getH264ProfileName(100));
        assertEquals("High Profile", VideoMetadata.getH264ProfileName(144));
        assertNull(VideoMetadata.getH264ProfileName(99));
    }
}
