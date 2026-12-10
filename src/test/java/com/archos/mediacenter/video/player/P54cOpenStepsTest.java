package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P54c (9 Dec report): the seedbox's failed opens were logged before their file check finished, so the report said
 * "not_checked" and couldn't tell a missing file from a server fault. A failure now waits for the check.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class P54cOpenStepsTest
{
    @Test
    public void aFailureBeforeTheCheckIsReportedWithWhatTheCheckFound()
    {
        OpenSteps steps = new OpenSteps();
        steps.reached(OpenSteps.Step.STORED_ADDRESS);
        steps.ended(true, "io", "sftp");
        assertNull("nothing is reported while the check is still going", steps.waitingFields());
        steps.checkDone("no");
        Object[] fields = steps.waitingFields();
        assertNotNull(fields);
        List<Object> list = Arrays.asList(fields);
        assertEquals("no", list.get(list.indexOf("file_there") + 1));
        assertEquals(true, list.get(list.indexOf("waited_for_check") + 1));
        assertEquals("sftp", list.get(list.indexOf("source_kind") + 1));
        assertNull("reported once", steps.waitingFields());
    }

    @Test
    public void aFailureAfterTheCheckDoesNotWait()
    {
        OpenSteps steps = new OpenSteps();
        steps.reached(OpenSteps.Step.STORED_ADDRESS);
        steps.checkDone("yes");
        steps.ended(true, "io", "sftp");
        assertNull(steps.waitingFields());
        assertEquals(OpenSteps.Step.FOLDER_RECORD, steps.failedAt());
    }
}
