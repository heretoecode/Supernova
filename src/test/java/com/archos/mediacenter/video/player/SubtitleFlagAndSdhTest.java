package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import android.app.Application;

import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;

import java.util.Arrays;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** #302 (owner, 25 Dec): a downloaded subtitle keeps its language's flag, and says SDH when it is one. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, application = Application.class)
public class SubtitleFlagAndSdhTest
{
    private static final String FILM = "/storage/Films/The Long Tide.mkv";

    private static String code(String file)
    {
        return SubtitleManager.externalLanguageCode(track(file), FILM);
    }

    private static VideoMetadata.SubtitleTrack track(String file)
    {
        VideoMetadata.SubtitleTrack track = org.mockito.Mockito.mock(VideoMetadata.SubtitleTrack.class);
        ReflectionHelpers.setField(track, "isExternal", true);
        ReflectionHelpers.setField(track, "path", "/storage/Films/" + file);
        return track;
    }

    @Test
    public void theFilesNameSaysItsLanguage()
    {
        assertEquals("English", LanguageNames.name(code("The Long Tide.en.srt")));
        assertEquals("English", LanguageNames.name(code("The Long Tide.en.sdh.srt")));
        assertEquals("English", LanguageNames.name(code("The Long Tide.eng.HI.srt")));
        assertEquals("French", LanguageNames.name(code("The Long Tide.fr.srt")));
        assertEquals("pt-br", code("The Long Tide.pt-br.srt"));
        assertEquals("nothing to go by", "", code("The Long Tide.srt"));
    }

    @Test
    public void oneWithSoundsAndSpeakersSaysSdh()
    {
        TrackDetails sdh = TrackDetails.subtitle(track("The Long Tide.en.sdh.srt"), "en");
        assertEquals(Arrays.asList("SDH"), PlaybackSubtitlePanel.pills(sdh));
        TrackDetails plain = TrackDetails.subtitle(track("The Long Tide.en.srt"), "en");
        assertEquals(Arrays.asList(), PlaybackSubtitlePanel.pills(plain));
    }
}
