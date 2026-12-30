package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R55 + R56 (owner, 11 Dec): after OK the screen was empty for about 1.8 s, then Preparing playback drew a stand-in
 * title that the logo replaced, and a backdrop that a later bind took away. Now a curtain shows Preparing playback on
 * OK over the pressed page and hands its finished parts to the player's, which draws them at once; once shown,
 * nothing is replaced or removed. Before the fix none of these pieces existed and bind() blanked the backdrop.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R55PreparingFirstFrameTest
{
    @Test
    public void theCurtainsPartsGoToThatVideoOnlyAndOnce()
    {
        Bitmap picture = Bitmap.createBitmap(64, 36, Bitmap.Config.ARGB_8888);
        PlaybackHandOff.give(12, picture, null, "15");
        assertNull("another video gets nothing", PlaybackHandOff.take(13));
        PlaybackHandOff.give(12, picture, null, "15");
        PlaybackHandOff.Parts parts = PlaybackHandOff.take(12);
        assertNotNull(parts);
        assertSame(picture, parts.backdrop);
        assertNull("taken once", PlaybackHandOff.take(12));
    }

    @Test
    public void preparingPlaybackIsRaisedOnOkAndNeverReplacesWhatItShowed() throws Exception
    {
        String launch = read("src/main/java/com/archos/mediacenter/video/utils/PlayUtils.java");
        int raise = launch.indexOf("PreparingCurtain.raise((Activity) context, intent);");
        int start = launch.indexOf("context.startActivity(intent);", raise);
        assertTrue("the curtain goes up before the player starts", raise > 0 && start > raise);
        String loading = read("src/main/java/com/archos/mediacenter/video/player/PreviewPlaybackLoading.java");
        assertTrue("the player takes the curtain's parts", loading.contains("PlaybackHandOff.take(videoId)"));
        assertTrue("a late logo finds its place empty, never the name (#294)",
                   loading.contains("OfficialTitleArtwork.quietWhileLoading(title);"));
        int bind = loading.indexOf("void bind(VideoDbInfo info, String fallback)");
        int guard = loading.indexOf("if (shownAlready()", bind);
        int blank = loading.indexOf("artwork.setImageDrawable(null);", bind);
        assertTrue("the same video bound again once shown changes nothing", guard > bind && guard < blank);
        assertTrue("begin keeps a shown backdrop", loading.contains("if (cachedArtwork == null && !shownAlready())"));
    }

    private static String read(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
