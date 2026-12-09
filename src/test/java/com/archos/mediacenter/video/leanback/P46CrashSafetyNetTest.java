package com.archos.mediacenter.video.leanback;

import android.app.AlarmManager;
import android.app.Application;
import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * P46 (owner approved, 30 Nov): a crash returns to Home with "Something went wrong · Back to Home" (after D19 records
 * it), once; a second crash within the loop guard is left to Android so a fault on Home can never loop.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P46CrashSafetyNetTest {
    @Test
    public void aCrashReturnsHomeOnceThenTheLoopGuardHolds() {
        Context app = RuntimeEnvironment.getApplication();
        long now = 1_800_000_000_000L;
        assertTrue(CrashSafetyNet.returnHome(app, now));
        AlarmManager alarms = (AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
        assertNotNull("Home is scheduled to open", Shadows.shadowOf(alarms).getNextScheduledAlarm());
        assertFalse("a second crash 10 s later is not caught again",
                    CrashSafetyNet.returnHome(app, now + 10_000));
        assertTrue("a crash much later is caught again",
                   CrashSafetyNet.returnHome(app, now + CrashSafetyNet.LOOP_GUARD_MS + 1));
    }

    @Test
    public void homeSaysWhatHappenedOnce() {
        Context app = RuntimeEnvironment.getApplication();
        assertTrue(CrashSafetyNet.returnHome(app, 1_700_000_000_000L));
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            assertTrue(CrashSafetyNet.consumeNotice(host.get()));
            android.view.View root = host.get().findViewById(android.R.id.content);
            assertNotNull("the message shows", PreviewPagesTest.findText(root, CrashSafetyNet.MESSAGE));
            assertFalse("only once", CrashSafetyNet.consumeNotice(host.get()));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void theLoopGuardIsAMinute() {
        assertTrue(CrashSafetyNet.mayReturn(0, 5));
        assertFalse(CrashSafetyNet.mayReturn(1000, 1000 + 30_000));
        assertTrue(CrashSafetyNet.mayReturn(1000, 1000 + 61_000));
    }

    /**
     * A crash during shutdown (jcifs' hook closing its pool) must not call System.exit, which would wait forever for
     * the exit already under way; the 0.158.21 conformance run hung on it. Outside shutdown the check says so.
     */
    @Test
    public void aCrashWhileTheProcessEndsDoesNotEndItAgain() throws Exception {
        assertFalse(CrashSafetyNet.shuttingDown());
        String source = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/archos/mediacenter/video/diagnostics/Diagnostics.java")));
        assertFalse("Diagnostics ends the process only through CrashSafetyNet.endProcess",
                    source.contains("System.exit("));
    }
}
