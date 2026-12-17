package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * Brief H step 5, item 41b (NOVA 90b915e, 214efe1): the first play's record leaves no resume file beside a network
 * video unless network bookmarks are on, and a UPnP stream that can't be found ends in the player's failed-open
 * message instead of a player that waits for ever. Source checks: both need a live service.
 */
public class Nova41bPlayerTest
{
    private static String service() throws Exception
    {
        return new String(Files.readAllBytes(
                              Paths.get("src/main/java/com/archos/mediacenter/video/player/PlayerService.java")),
                          StandardCharsets.UTF_8);
    }

    @Test
    public void theFirstPlayRespectsTheNetworkBookmarksSetting() throws Exception
    {
        String source = service();
        assertFalse("never forced on", source.contains("mIndexHelper.writeVideoInfo(mVideoInfo, true);"));
        int first = source.indexOf("mVideoInfo.lastTimePlayed = Long.valueOf(System.currentTimeMillis() / 1000L);");
        assertTrue(first > 0);
        assertTrue(source.indexOf("mIndexHelper.writeVideoInfo(mVideoInfo, mNetworkBookmarksEnabled);", first) > first);
    }

    @Test
    public void aFailedUpnpLookupReachesTheFailedOpenMessage() throws Exception
    {
        String source = service();
        int finder = source.indexOf("new StreamUriFinder(mStreamingUri, this)");
        int error = source.indexOf("@Override public void onError()", finder);
        int reported = source.indexOf("MEDIA_ERROR_VE_CONNECTION_ERROR", error);
        assertTrue(finder > 0 && error > finder && reported > error && reported - error < 400);
        assertFalse(source.contains("//mHandler.sendEmptyMessage(MSG_ERROR_UPNP);"));
    }
}
