package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * R171 (owner, 12 Dec): one rolling history instead of hundreds of files, and "Keep diagnostics for" always wins:
 * four weeks of heavy use at the 4-week setting are all kept; at the size cap only repeated routine events are
 * thinned, never a day inside the period; files older than the period go.
 */
public class R171KeepPeriodWinsTest
{
    private static final long DAY = 24L * 60 * 60 * 1000;

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void fourWeeksOfHeavyUseAreAllInTheReport() throws Exception
    {
        File dir = folder.newFolder("supernova-diagnostics");
        long now = System.currentTimeMillis();
        for (int day = 0; day < 28; day++)
        {
            File file = new File(dir, String.format("history-202611%02d000000.jsonl", day + 1));
            Files.write(file.toPath(), day(day).getBytes(StandardCharsets.UTF_8));
            assertTrue(file.setLastModified(now - (27 - day) * DAY - 60_000));
        }
        File tooOld = new File(dir, "history-20261001000000.jsonl");
        Files.write(tooOld.toPath(), day(99).getBytes(StandardCharsets.UTF_8));
        assertTrue(tooOld.setLastModified(now - 40 * DAY));
        long total = 0;
        for (File file : DiagnosticArchive.files(dir))
        {
            total += file.length();
        }
        long budget = total / 3;
        List<RetentionSnapshot.Entry> files = RetentionSnapshot.oldestFirst(DiagnosticArchive.files(dir));
        DiagnosticRetention.Result result = DiagnosticRetention.trim(files, budget, now - 4 * 7 * DAY, new HashSet<>());
        assertFalse("older than four weeks: gone", tooOld.exists());
        assertEquals("every day inside the period kept", 28, DiagnosticArchive.files(dir).size());
        assertTrue("thinned under the cap: " + result.total + " of " + budget, result.total <= budget);
        assertFalse(result.full);
        for (int day = 0; day < 28; day++)
        {
            File file = new File(dir, String.format("history-202611%02d000000.jsonl", day + 1));
            String kept = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            assertTrue("day " + day + "'s playback kept", kept.contains("\"event\":\"playback_attempt\",\"day\":" + day));
            assertTrue("day " + day + "'s scan kept", kept.contains("\"event\":\"scan_finished\",\"day\":" + day));
        }
        String oldest = new String(Files.readAllBytes(new File(dir, "history-20261101000000.jsonl").toPath()),
                                   StandardCharsets.UTF_8);
        assertFalse("the oldest day lost its routine events first", oldest.contains("artwork_request"));
    }

    @Test
    public void rotatedPiecesJoinOneFileADay() throws Exception
    {
        File dir = folder.newFolder("rolling");
        long noon = System.currentTimeMillis();
        for (int piece = 0; piece < 5; piece++)
        {
            File rotated = new File(dir, "events.jsonl.4");
            Files.write(rotated.toPath(), ("{\"event\":\"piece\",\"n\":" + piece + "}\n").getBytes());
            assertTrue(rotated.setLastModified(noon + piece));
            DiagnosticRetention.joinHistory(dir, rotated);
        }
        List<File> files = DiagnosticArchive.files(dir);
        assertEquals("one history file for the day, not five", 1, files.size());
        assertEquals(5, Files.readAllLines(files.get(0).toPath()).size());
        assertEquals("a day file is exported whole", DiagnosticRetention.HISTORY_FILE_LIMIT,
                     DiagnosticRetention.fileCap(files.get(0).getName(), 256 * 1024));
    }

    @Test
    public void routineEventsAreTheBulk()
    {
        assertTrue(DiagnosticRetention.routine("{\"ts\":1,\"event\":\"artwork_request\",\"x\":2}"));
        assertTrue(DiagnosticRetention.routine("{\"event\":\"operation_end\"}"));
        assertFalse(DiagnosticRetention.routine("{\"event\":\"playback_attempt\"}"));
        assertFalse(DiagnosticRetention.routine("{\"event\":\"report_saved\"}"));
    }

    private static String day(int day)
    {
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < 400; i++)
        {
            lines.append("{\"event\":\"artwork_request\",\"day\":").append(day).append(",\"n\":").append(i)
                .append(",\"pad\":\"xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx\"}\n");
            lines.append("{\"event\":\"operation_end\",\"day\":").append(day).append(",\"n\":").append(i).append("}\n");
        }
        lines.append("{\"event\":\"playback_attempt\",\"day\":").append(day).append("}\n");
        lines.append("{\"event\":\"scan_finished\",\"day\":").append(day).append("}\n");
        return lines.toString();
    }
}
