package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.view.KeyEvent;
import com.archos.mediacenter.video.leanback.SharedMetadata;
import com.archos.mediacenter.video.streaming.StreamingActions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Brief H items 13, 16 and 17 (P121, R71, R61, R110, R152, R154, R169): what the report now records that the
 * 11-15 Dec reports could not show.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class P121ReportAdditionsTest
{
    @Test
    public void menuThreeTimesQuicklyMarksTheMoment()
    {
        DiagnosticMark mark = new DiagnosticMark();
        assertFalse(mark.press(KeyEvent.KEYCODE_MENU, 1000));
        assertFalse(mark.press(KeyEvent.KEYCODE_MENU, 1400));
        assertTrue("the third press within 1.5 s marks", mark.press(KeyEvent.KEYCODE_MENU, 1900));
        assertFalse("and the count starts again", mark.press(KeyEvent.KEYCODE_MENU, 2000));
        DiagnosticMark slow = new DiagnosticMark();
        slow.press(KeyEvent.KEYCODE_MENU, 0);
        slow.press(KeyEvent.KEYCODE_MENU, 1000);
        assertFalse("too slow", slow.press(KeyEvent.KEYCODE_MENU, 2600));
        DiagnosticMark broken = new DiagnosticMark();
        broken.press(KeyEvent.KEYCODE_MENU, 0);
        broken.press(KeyEvent.KEYCODE_DPAD_DOWN, 100);
        broken.press(KeyEvent.KEYCODE_MENU, 200);
        assertFalse("another key in between breaks the combo", broken.press(KeyEvent.KEYCODE_MENU, 300));
    }

    @Test
    public void smoothnessIsSummarisedPerPage()
    {
        List<Map<String, Object>> events = new ArrayList<>();
        DiagnosticFrameMetrics metrics = new DiagnosticFrameMetrics("MainActivityLeanback", 1,
            (name, values) -> {
                Map<String, Object> fields = new HashMap<>();
                for (int i = 0; i + 1 < values.length; i += 2)
                {
                    fields.put(String.valueOf(values[i]), values[i + 1]);
                }
                events.add(fields);
            });
        metrics.page(1, "Home");
        metrics.frame(1);
        metrics.frame(50_000_001);
        metrics.page(60_000_001, "Movies");
        metrics.frame(70_000_001);
        metrics.frame(80_000_001);
        metrics.flush(90_000_001, "pause");
        assertEquals(2, events.size());
        assertEquals("Home", events.get(0).get("page"));
        assertEquals(1L, events.get(0).get("slow_frames"));
        assertEquals("Movies", events.get(1).get("page"));
        assertEquals(0L, events.get(1).get("slow_frames"));
    }

    @Test
    public void theHeaderGivesTheClocksOffsetAsANumber()
    {
        long now = System.currentTimeMillis();
        int offset = Diagnostics.utcOffsetMinutes(now);
        assertEquals(java.util.TimeZone.getDefault().getOffset(now) / 60000, offset);
        assertTrue(Math.abs(offset) <= 14 * 60);
    }

    @Test
    public void whyATitleHasNoAgeBadge() throws Exception
    {
        assertEquals("not_fetched", SharedMetadata.noBadgeReason(null, "GB"));
        JSONObject usOnly = new JSONObject("{\"results\":[{\"iso_3166_1\":\"US\",\"rating\":\"TV-MA\"}]}");
        assertEquals("none_for_country", SharedMetadata.noBadgeReason(usOnly, "GB"));
        JSONObject empty = new JSONObject("{\"results\":[{\"iso_3166_1\":\"US\",\"rating\":\"\"}]}");
        assertEquals("none_anywhere", SharedMetadata.noBadgeReason(empty, "GB"));
    }

    @Test
    public void handOffsShowTheAddressFormNeverTheAddress()
    {
        // #285: Netflix's title number is what tells a wrong title from the right one; the "https://" hid it all.
        String netflix = StreamingActions.addressForm(Uri.parse("https://www.netflix.com/title/81234567?trackId=99"));
        assertEquals("netflix.com/title/81234567", netflix);
        assertEquals("the report keeps it", netflix, DiagnosticRedactor.clean(netflix));
        assertEquals("watch.example.com/title/#",
                     StreamingActions.addressForm(Uri.parse("https://watch.example.com/title/81234567")));
        String form = StreamingActions.addressForm(Uri.parse("https://app.example.com/watch/abc123def?t=secret"));
        assertEquals("app.example.com/watch/*", form);
        assertFalse(form.contains("secret"));
        assertEquals("none", StreamingActions.addressForm(null));
    }

    @Test
    public void theOtherAdditionsAreRecorded() throws Exception
    {
        String root = "src/main/java/com/archos/mediacenter/video/";
        assertTrue(read(root + "player/Player.java").contains("\"refresh_rate_switch\""));
        assertTrue(read(root + "player/Player.java").contains("\"refresh_rate_switch_result\""));
        assertTrue(read(root + "player/PlayerController.java").contains("\"seek_preview_pictures\""));
        String match = root + "leanback/scrapping/";
        assertTrue(read(match + "FixMatchFragment.java").contains("\"fix_match_search\""));
        assertTrue(read(match + "FixMatchTitleFragment.java").contains("\"fix_match_saved\""));
        assertTrue(read(match + "FixMatchShowFragment.java").contains("\"fix_match_saved\""));
        assertTrue(read(root + "leanback/search/PreviewSearch.java").contains("\"search_online\", \"asked\""));
        assertTrue(read(root + "utils/backup/LogicalBackupExporter.java").contains("\"Backup gathering\""));
        assertTrue(read(root + "diagnostics/DiagnosticReportSaver.java").contains("\"report_saved\""));
        assertTrue(read(root + "diagnostics/Diagnostics.java").contains("\"owner_mark\""));
        assertTrue(read(root + "diagnostics/Diagnostics.java").contains("\"utc_offset_minutes\""));
    }

    private static String read(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
