package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.app.Dialog;
import android.view.View;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks that metadata match previews stay read-only until explicit acceptance. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewMatchReviewTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }
    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }
    @Test
    public void previewAndBackNeverApplyMatchAndAcceptanceRunsOnce() {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup();
        AtomicInteger applied = new AtomicInteger();
        try {
            Dialog first = PreviewDialog.review(
                host.get(), "Match Preview", "Fixture title", "Use This Match", applied::incrementAndGet);
            assertEquals(0, applied.get());
            PreviewPagesTest.findText(first.getWindow().getDecorView(), "Back").performClick();
            assertEquals(0, applied.get());
            Dialog second = PreviewDialog.review(
                host.get(), "Match Preview", "Fixture episode", "Use This Episode", applied::incrementAndGet);
            View accept = PreviewPagesTest.findText(second.getWindow().getDecorView(), "Use This Episode");
            accept.performClick();
            assertEquals(1, applied.get());
            assertFalse(second.isShowing());
            accept.performClick();
            assertEquals(1, applied.get());
        } finally {
            host.pause().stop().destroy();
        }
    }
}
