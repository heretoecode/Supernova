package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The report's health summary: memory per page and the other measures, over-limit lines first. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class DiagnosticHealthSummaryTest
{
    @Test public void overLimitLinesComeFirstWithMemoryPerPage() throws Exception
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            new JSONObject().put("event", "performance_trend").put("page", "player").put("pss_kb", 640 * 1024),
            new JSONObject().put("event", "performance_trend").put("page", "home").put("pss_kb", 380 * 1024),
            new JSONObject().put("event", "startup_ready").put("start", "cold").put("first_frame_ms", 2100),
            new JSONObject().put("event", "page_switch").put("from", "home").put("to", "tv").put("drawn_ms", 180),
            new JSONObject().put("event", "legacy_component_started").put("component", "ListDialog")
                .put("page", "MainActivityLeanback")));
        int player = text.indexOf("OVER  Memory on player: peak 640 MB");
        int home = text.indexOf("ok    Memory on home: peak 380 MB");
        assertTrue(text, player > 0 && home > player);
        assertTrue(text.contains("OVER  Old screens that opened: 1: ListDialog (MainActivityLeanback)"));
        assertTrue(text.contains("ok    Cold start to Home: slowest 2100 ms"));
        assertTrue(text.contains("ok    Slowest page switch: home → tv, 180 ms"));
    }

    /** P48 (0.159.5): how long Play takes to the first picture, for each kind of source. */
    @Test public void playToFirstPictureIsShownForEachSource() throws Exception
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            new JSONObject().put("event", "first_frame").put("source", "sftp").put("ms", 1800),
            new JSONObject().put("event", "first_frame").put("source", "sftp").put("ms", 2600),
            new JSONObject().put("event", "first_frame").put("source", "sftp").put("ms", 3400),
            new JSONObject().put("event", "first_frame").put("source", "local").put("ms", 700)));
        assertTrue(text, text.contains(
            "OVER  Play to first picture, sftp: slowest 3400 ms, average 2600 ms over 3 starts (limit 3000 ms)"));
        assertTrue(text, text.contains(
            "ok    Play to first picture, local: slowest 700 ms, average 700 ms over 1 start (limit 3000 ms): too few to judge"));
    }

    /** #284: 15.4 % slow frames on a screen that draws nothing took one of the report's first places. */
    @Test public void aScreenThatDrawsNothingIsNotJudgedByItsMovement() throws Exception
    {
        String text = DiagnosticHealthSummary.build(Arrays.asList(
            new JSONObject().put("event", "ui_frame_summary").put("screen", "HomeScreenOpen").put("frames", 13)
                .put("slow_frames", 2),
            new JSONObject().put("event", "ui_frame_summary").put("screen", "MainActivityLeanback")
                .put("frames", 1000).put("slow_frames", 30)));
        assertTrue(text, text.contains("Slow frames on MainActivityLeanback: 3.0 %"));
        assertTrue(text, !text.contains("HomeScreenOpen"));
    }

    @Test public void onlyTheScreensThatMayNeverOpenCount()
    {
        assertTrue(DiagnosticTimings.legacy(
            "com.archos.mediacenter.video.browser.BrowserByIndexedVideos.lists.ListDialog"));
        assertTrue(!DiagnosticTimings.legacy("com.archos.mediacenter.video.leanback.MainFragment"));
        // #285: ours, with NOVA's names. They took a place in the report's top three.
        for (String ours : new String[] {"leanback.MainActivityLeanback", "leanback.details.VideoDetailsActivity",
                                         "leanback.details.VideoDetailsFragment", "player.PlayerActivity",
                                         "leanback.CustomLibraryActivity", "leanback.homescreen.HomeScreenOpen"})
            assertTrue(ours, !DiagnosticTimings.legacy("com.archos.mediacenter.video." + ours));
        assertTrue(!DiagnosticTimings.legacy("androidx.fragment.app.Fragment"));
    }
}
