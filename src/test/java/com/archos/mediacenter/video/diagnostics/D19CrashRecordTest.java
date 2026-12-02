package com.archos.mediacenter.video.diagnostics;

import android.app.Application;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * D19 (0.158.12 report, BRIEF_0158_C item 16): the two crashes of 27 Nov were recorded with reason "not_known" and no
 * class: the uncaught handler passed only the thread and the trace. A crash record names its class, message, root
 * cause, first app frame and stack, and always fits in one record.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D19CrashRecordTest {
    @Test
    public void crashRecordNamesClassMessageCauseAndStack() throws Exception {
        Throwable crash = new IllegalStateException("Player surface gone",
                                                    new java.io.FileNotFoundException("stale copy unreadable"));
        String line = Diagnostics.crashRecord(new Thread("main"), crash);
        assertFalse("the crash is recorded", line.isEmpty());
        JSONObject record = new JSONObject(line);
        assertEquals("uncaught_exception", record.getString("event"));
        assertEquals("FATAL", record.getString("severity"));
        assertEquals("java.lang.IllegalStateException", record.getString("failure_class"));
        assertEquals("Player surface gone", record.getString("message"));
        assertEquals("java.io.FileNotFoundException", record.getString("cause_class"));
        assertEquals("FileNotFoundException: stale copy unreadable", record.getString("reason"));
        assertNotEquals("not_known", record.getString("reason"));
        assertTrue(record.getString("trace").contains("IllegalStateException"));
        assertFalse("the trace is the crash's own, not the reporting call site", record.has("trace_origin"));
        assertTrue(record.getString("top_frame").contains("D19CrashRecordTest"));
    }

    @Test
    public void hugeCrashStillFitsInOneRecord() throws Exception {
        Throwable deep = new RuntimeException("deep");
        StackTraceElement[] frames = new StackTraceElement[20000];
        for (int i = 0; i < frames.length; i++)
            frames[i] = new StackTraceElement("com.archos.Deep" + i, "call" + i, "Deep.java", i);
        deep.setStackTrace(frames);
        String line = Diagnostics.crashRecord(Thread.currentThread(), deep);
        assertFalse("a huge crash is not dropped for size", line.isEmpty());
        JSONObject record = new JSONObject(line);
        assertEquals("java.lang.RuntimeException", record.getString("failure_class"));
        assertTrue(record.getString("trace").length() <= Diagnostics.CRASH_TRACE_LIMIT + 64);
    }

    @Test
    public void crashWithoutMessageStillHasAReason() throws Exception {
        JSONObject record = new JSONObject(Diagnostics.crashRecord(null, new NullPointerException()));
        assertEquals("NullPointerException", record.getString("reason"));
        assertEquals("(no message)", record.getString("message"));
        assertEquals("unknown", record.getString("thread"));
    }
}
