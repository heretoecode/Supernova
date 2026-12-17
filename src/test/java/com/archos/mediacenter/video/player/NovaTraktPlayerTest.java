package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * Brief H step 5, item 40 (NOVA a39d055, cb2b5c1, 667d2a4): Trakt gets the resume point when Home backgrounds the
 * player, the sync on returning waits for Trakt's own foreground check, a stop in the credits counts as watched, and
 * a network bookmark keeps the library row's identity.
 * Source checks: the player and Trakt need a live service, which unit tests don't have.
 */
public class NovaTraktPlayerTest
{
    private static final String DIR = "src/main/java/com/archos/mediacenter/video/";

    private static String source(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(DIR + path)), StandardCharsets.UTF_8);
    }

    @Test
    public void homeSendsTheResumePointToTrakt() throws Exception
    {
        String activity = source("player/PlayerActivity.java");
        int background = activity.indexOf("plain background transition");
        int send = activity.indexOf("onFrontendBackgrounded(mPlayerListener)");
        assertTrue("onStop's background branch tells the service", background > 0 && send > background);
        String service = source("player/PlayerService.java");
        int method = service.indexOf("void onFrontendBackgrounded(PlayerFrontend frontend)");
        assertTrue(method > 0);
        assertTrue("it sends a Trakt pause", service.indexOf("pauseTrakt();", method) > method);
    }

    @Test
    public void theReturnSyncWaitsForTraktsForegroundCheck() throws Exception
    {
        String app = source("CustomApplication.java");
        assertTrue(app.contains("() -> TraktService.sync(this, TraktService.FLAG_SYNC_AUTO)"));
    }

    @Test
    public void aStopInTheCreditsScrobblesAsWatched() throws Exception
    {
        String service = source("player/PlayerService.java");
        int stop = service.indexOf("private void stopTrakt()");
        int credits = service.indexOf("stoppedInCredits(captureCurrentPosition(false))", stop);
        int send = service.indexOf("mTraktClient.watchingStop(mVideoInfo, progress);", stop);
        assertTrue("credits checked before the stop is sent", stop > 0 && credits > stop && send > credits);
        assertTrue(service.contains("progress = Trakt.SCROBBLE_THRESHOLD;"));
    }

    @Test
    public void aNetworkBookmarkKeepsTheLibraryRowsIdentity() throws Exception
    {
        String activity = source("player/PlayerActivity.java");
        assertTrue("remote info is never used whole",
                   !activity.contains("selectVideoInfo(remoteVideoInfo, PlayerService.ResumeSource.NETWORK)"));
        int method = activity.indexOf("private void selectNetworkBookmark(VideoDbInfo local, VideoDbInfo network)");
        assertTrue(method > 0);
        int end = activity.indexOf("selectVideoInfo(local, PlayerService.ResumeSource.NETWORK);", method);
        assertTrue("the local row is what plays", end > method);
        assertTrue("only the resume point is copied", activity.indexOf("local.resume = network.resume;", method) < end);
    }
}
