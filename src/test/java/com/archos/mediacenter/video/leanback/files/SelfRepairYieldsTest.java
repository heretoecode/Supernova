package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Step 2 item 17 (7–8 Dec reports: Files › This Device held up by self-repair): self-repair waits while Files is on
 * screen and carries on once it has gone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class SelfRepairYieldsTest
{
    @Test
    public void selfRepairWaitsWhileFilesIsOnScreen() throws Exception
    {
        SelfRepair.forgetFilesPages();
        SelfRepair.filesOnScreen(true);
        AtomicBoolean carriedOn = new AtomicBoolean();
        Thread worker = new Thread(() -> carriedOn.set(SelfRepair.yieldToFiles()));
        try
        {
            worker.start();
            worker.join(600);
            assertTrue("still waiting while Files is on screen", worker.isAlive());
            assertFalse(carriedOn.get());
        }
        finally
        {
            SelfRepair.filesOnScreen(false);
        }
        worker.join(60_000);
        assertFalse("carries on once Files has gone", worker.isAlive());
        assertTrue(carriedOn.get());
    }

    @Test
    public void nothingWaitsWhenFilesIsNotShown()
    {
        SelfRepair.forgetFilesPages();
        assertFalse(SelfRepair.filesShown());
        assertTrue(SelfRepair.yieldToFiles());
    }
}
