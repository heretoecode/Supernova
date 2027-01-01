package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.PreviewVariantsAccess;
import com.archos.medialib.IMediaPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * Brief G items 16 and 18: NOVA 6.6.10's player fixes brought in. Before 0.158.25 a copy that couldn't be opened
 * ended playback, the refresh rate picked depended on the order the TV listed its modes, and a late video-info call
 * after the player closed crashed.
 */
public class NovaPlaybackFixesTest
{
    private static final int[] IDS = {1, 2, 3, 4, 5};
    private static final int[] WIDTHS = {3840, 3840, 3840, 3840, 1920};
    private static final int[] HEIGHTS = {2160, 2160, 2160, 2160, 1080};

    @Test
    public void filmAt23976PicksTheMatching23976Mode()
    {
        float[] rates = {60f, 59.94f, 23.976f, 24f, 23.976f};
        assertEquals(3, Player.selectRefreshModeId(23.976f, 3840, 2160, IDS, WIDTHS, HEIGHTS, rates));
    }

    @Test
    public void theOrderOfTheModesMakesNoDifference()
    {
        int[] ids = {4, 3, 2, 1};
        int[] widths = {3840, 3840, 3840, 3840};
        int[] heights = {2160, 2160, 2160, 2160};
        float[] rates = {24f, 23.976f, 59.94f, 60f};
        assertEquals(2, Player.selectRefreshModeId(29.97f, 3840, 2160, ids, widths, heights, rates));
        float[] reversed = {60f, 59.94f, 23.976f, 24f};
        int[] reversedIds = {1, 2, 3, 4};
        assertEquals(2, Player.selectRefreshModeId(29.97f, 3840, 2160, reversedIds, widths, heights, reversed));
    }

    @Test
    public void withNoMultipleTheHighestRateAtThisResolutionIsUsed()
    {
        float[] rates = {50f, 30f, 24f, 25f, 120f};
        assertEquals(1, Player.selectRefreshModeId(60f, 3840, 2160, IDS, WIDTHS, HEIGHTS, rates));
        assertEquals(0, Player.selectRefreshModeId(0f, 3840, 2160, IDS, WIDTHS, HEIGHTS, rates));
    }

    /** #388: a mode of another width or another height is never chosen, however well its rate fits. */
    @Test
    public void aModeOfAnotherSizeIsNeverChosen()
    {
        int[] ids = {1, 2, 3};
        int[] widths = {1920, 3840, 3840};
        int[] heights = {2160, 1080, 2160};
        assertEquals(3, Player.selectRefreshModeId(24f, 3840, 2160, ids, widths, heights, new float[] {24f, 24f, 60f}));
        assertEquals("none of them slower either", 3,
                     Player.selectRefreshModeId(120f, 3840, 2160, ids, widths, heights, new float[] {120f, 120f, 50f}));
        assertEquals(0, Player.selectRefreshModeId(24f, 1280, 720, ids, widths, heights, new float[] {24f, 24f, 24f}));
    }

    @Test
    public void onlySourceAndEncodingFailuresTryAnotherCopy()
    {
        assertTrue(PlayerService.canTryAnotherCopy(IMediaPlayer.MEDIA_ERROR_VE_FILE_ERROR, 0));
        assertTrue(PlayerService.canTryAnotherCopy(IMediaPlayer.MEDIA_ERROR_VE_CONNECTION_ERROR, 0));
        assertTrue(PlayerService.canTryAnotherCopy(IMediaPlayer.MEDIA_ERROR_VE_VIDEO_NOT_SUPPORTED, 0));
        assertFalse(PlayerService.canTryAnotherCopy(IMediaPlayer.MEDIA_ERROR_SERVER_DIED, 0));
    }

    @Test
    public void theNoticeNamesBothCopies()
    {
        assertEquals("Playing the copy on Media Box: the copy on Seedbox couldn't be played. "
            + "Your place and history carry on.", PlayWhichCopy.failedCopyNotice("Media Box", "Seedbox"));
    }

    @Test
    public void theNextEpisodePrefersTheSameFolder()
    {
        assertEquals("/shows/Brightwater", PreviewVariantsAccess.folderOf("/shows/Brightwater/s01e02.mkv"));
        assertEquals(null, PreviewVariantsAccess.folderOf("s01e02.mkv"));
        assertEquals(null, PreviewVariantsAccess.folderOf(null));
    }

    @Test
    public void theServiceErrorIsReturnedAndLateVideoInfoIsSafe() throws Exception
    {
        String service = read("PlayerService.java");
        assertTrue(service.contains("return mPlayerFrontend.onError("));
        assertTrue(service.contains("tryAnotherCopy()"));
        String activity = read("PlayerActivity.java");
        int info = activity.indexOf("void setVideoInfo(");
        assertTrue(info > 0);
        assertTrue(activity.substring(info, info + 400).contains("mPlayer == null"));
    }

    private static String read(String name) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/archos/mediacenter/video/player/" + name)),
            StandardCharsets.UTF_8);
    }
}
