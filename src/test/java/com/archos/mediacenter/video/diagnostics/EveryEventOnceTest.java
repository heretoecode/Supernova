package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import java.io.File;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * Brief H item 14 (R167, R195): every event once. One scan writes one start and one finish carrying its tally (it was
 * written by every process of the app); the app's processes ending together are one exit; a scan stopped part-way
 * is cancelled, not failed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class EveryEventOnceTest
{
    private static final String SOURCE = "0123456789abcdef01234567";

    private Application app;

    @Before
    public void setup()
    {
        app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        new File(app.getFilesDir(), "supernova-diagnostics").mkdirs();
        ReflectionHelpers.setStaticField(PreviewLibraryScan.class, "installed", false);
        PreviewLibraryScan.install(app);
    }

    @After
    public void teardown() throws Exception
    {
        flush();
        Diagnostics.setEnabled(app, false);
    }

    @Test
    public void oneScanWritesOneStartOneFinishAndOneTally() throws Exception
    {
        assertTrue("the test runs as the main process", Diagnostics.mainProcess(app));
        send("batch-once", "started", null);
        send("batch-once", "complete", null);
        flush();
        List<JSONObject> records = DiagnosticArchive.records(new File(app.getFilesDir(), "supernova-diagnostics"));
        assertEquals("one start", 1, count(records, "scan_started", "batch-once"));
        assertEquals("one finish", 1, count(records, "scan_complete", "batch-once"));
        JSONObject finish = find(records, "scan_complete", "batch-once");
        assertTrue("its tally", finish.has("checked") && finish.has("new") && finish.has("updated"));
    }

    @Test
    public void aStoppedScanIsCancelledNotFailed() throws Exception
    {
        send("batch-stopped", "started", null);
        send("batch-stopped", "failed",
             "com.jcraft.jsch.SftpException: Caused by: java.io.InterruptedIOException");
        flush();
        List<JSONObject> records = DiagnosticArchive.records(new File(app.getFilesDir(), "supernova-diagnostics"));
        assertEquals(0, count(records, "scan_failed", "batch-stopped"));
        assertEquals(1, count(records, "scan_cancelled", "batch-stopped"));
    }

    @Test
    public void processesEndingTogetherAreOneExit()
    {
        assertTrue(DiagnosticExits.sameExit(1000, 1004));
        assertTrue(DiagnosticExits.sameExit(1000, 3900));
        assertFalse("a later exit is another exit", DiagnosticExits.sameExit(1000, 60_000));
    }

    private void send(String batch, String phase, String trace)
    {
        Intent intent = new Intent(app.getPackageName() + ".SCAN_LIFECYCLE")
            .setPackage(app.getPackageName())
            .putExtra("phase", phase)
            .putExtra("batch_id", batch)
            .putExtra("source_id", SOURCE)
            .putExtra("source_kind", "sftp")
            .putExtra("checked", 7L);
        if (trace != null)
        {
            intent.putExtra("failure_class", "SftpException").putExtra("failure_trace", trace);
        }
        app.sendBroadcast(intent);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static int count(List<JSONObject> records, String event, String batch)
    {
        int count = 0;
        for (JSONObject record : records)
        {
            if (record.optString("event").equals(event) && record.optString("batch_id").equals(batch))
            {
                count++;
            }
        }
        return count;
    }

    private static JSONObject find(List<JSONObject> records, String event, String batch)
    {
        for (JSONObject record : records)
        {
            if (record.optString("event").equals(event) && record.optString("batch_id").equals(batch))
            {
                return record;
            }
        }
        return new JSONObject();
    }

    private static void flush() throws Exception
    {
        for (String name : List.of("IMPORTANT", "WORK"))
        {
            ThreadPoolExecutor executor = ReflectionHelpers.getStaticField(Diagnostics.class, name);
            executor.submit(() -> { }).get(10, TimeUnit.SECONDS);
        }
    }
}
