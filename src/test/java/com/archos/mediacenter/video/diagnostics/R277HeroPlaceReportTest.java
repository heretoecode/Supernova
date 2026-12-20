package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;
import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** R277: the report sees the hero's place; any top other than 112 px is flagged in Home's "Home hero" line. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R277HeroPlaceReportTest
{
    private static JSONObject place(String reason, int top) throws Exception
    {
        JSONObject record = new JSONObject();
        record.put("event", "home_hero_place");
        record.put("utc_ms", 1);
        record.put("reason", reason);
        record.put("top_1080p", top);
        return record;
    }

    private static JSONObject minute() throws Exception
    {
        JSONObject record = new JSONObject();
        record.put("event", "home_hero_minute");
        record.put("utc_ms", 2);
        record.put("changes", 3);
        record.put("held_by", "");
        record.put("pill_percent", 100);
        return record;
    }

    @Test
    public void everyTopAt112SaysSo() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(minute());
        window.add(place("first_frame", 112));
        window.add(place("change", 112));
        window.add(place("rebind", 111));
        String line = DiagnosticFindings.hero(window);
        assertTrue(line, line.startsWith("Home hero: "));
        assertTrue(line, line.contains("place: 3 checks, all at 112 px"));
        assertFalse(line, line.contains("FINDING"));
    }

    @Test
    public void aTopOtherThan112IsFlaggedWithWhenItHappened() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(minute());
        window.add(place("first_frame", 8));
        window.add(place("change", 112));
        String line = DiagnosticFindings.hero(window);
        assertTrue(line, line.contains("FINDING: top at 8 px (1) instead of 112 (R240), at first_frame ×1"));
    }

    @Test
    public void noRecordSaysNotRecorded() throws Exception
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(minute());
        assertTrue(DiagnosticFindings.hero(window).contains("place: not recorded"));
        assertTrue(DiagnosticFindings.hero(new ArrayList<>()).contains("place: not recorded"));
    }
}
