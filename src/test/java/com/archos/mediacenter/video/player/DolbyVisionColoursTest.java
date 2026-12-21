package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import android.content.Context;

import com.archos.medialib.IMediaPlayer;
import com.archos.medialib.MediaMetadata;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** 0.159.6 (NOVA 4b0c390): Dolby Vision colours the TV can't be given exactly are said once, not every update. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 33)
public class DolbyVisionColoursTest
{
    private static final int KEY = IMediaPlayer.METADATA_KEY_VIDEO_TRACK +
        IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DOVI_COLOR_UNSUPPORTED;
    private Player player;
    private MediaMetadata metadata;

    @Before
    public void setUp()
    {
        player = mock(Player.class, CALLS_REAL_METHODS);
        Context context = RuntimeEnvironment.getApplication();
        ReflectionHelpers.setField(player, "mContext", context);
        metadata = mock(MediaMetadata.class);
        ShadowToast.reset();
    }

    private void update()
    {
        ReflectionHelpers.callInstanceMethod(Player.class, player, "noteDecoder",
                                             ClassParameter.from(MediaMetadata.class, metadata));
    }

    @Test
    public void unsupportedColoursAreSaidOnce()
    {
        when(metadata.has(KEY)).thenReturn(true);
        when(metadata.getBoolean(KEY)).thenReturn(true);
        update();
        update();
        assertEquals(1, ShadowToast.shownToastCount());
    }

    @Test
    public void supportedColoursAndOtherVideosSayNothing()
    {
        update();
        when(metadata.has(KEY)).thenReturn(true);
        update();
        assertEquals(0, ShadowToast.shownToastCount());
    }

    /** These numbers are the engine's own (public/avos_mp_metadata.h): a mismatch reads another fact. */
    @Test
    public void theNumbersAreTheEngines()
    {
        assertEquals(15, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DOVI_COLOR_UNSUPPORTED);
        assertEquals(16, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_CONSTANT_FPS);
        assertEquals(17, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DOVI_PROFILE);
        assertEquals(18, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_HDR10_PLUS);
        assertEquals(19, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_DOVI_COMPAT);
        assertEquals(20, IMediaPlayer.METADATA_KEY_VIDEO_TRACK_MAX);
    }
}
