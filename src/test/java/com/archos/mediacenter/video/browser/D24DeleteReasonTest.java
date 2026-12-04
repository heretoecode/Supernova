package com.archos.mediacenter.video.browser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.net.Uri;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * D24 (0.158.12 report: "delete_failed reason=unknown"): paths that failed a delete without an exception (Android's
 * permission answer, a source that answered no, a file still there) recorded no reason. Each now names one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class D24DeleteReasonTest
{
    @Test public void aDeclinedSystemDeleteNamesItsReason()
    {
        Uri file = Uri.parse("file:///storage/emulated/0/Movies/D24%20Declined.mkv");
        Delete.noteReason(file, Delete.REASON_SYSTEM_DECLINED);
        assertEquals("android_permission_declined", Delete.failureReason(file, "delete"));
        assertEquals("Android didn't give permission to delete this file.", Delete.failureMessage(file));
    }

    @Test public void aSourceThatAnsweredNoNamesItsReason()
    {
        Uri file = Uri.parse("sftp://seedbox.example/media/D24 Answered No.mkv");
        Delete.noteReason(file, Delete.REASON_SOURCE_SAID_NO);
        assertEquals("source_answered_no", Delete.failureReason(file, "delete"));
        assertTrue(Delete.failureMessage(file).endsWith("didn't delete this file."));
    }

    @Test public void aRecordedServerReasonIsNeverOverwritten()
    {
        Uri file = Uri.parse("smb://nas.example/share/D24 Refused.mkv");
        Delete.recordFailure(file, Delete.REASON_REFUSED, 403, null);
        Delete.noteReason(file, Delete.REASON_SOURCE_SAID_NO);
        assertEquals("server_refused", Delete.failureReason(file, "delete"));
    }

    @Test public void anUnexpectedFailureNamesItsClassNotUnknown()
    {
        Uri file = Uri.parse("smb://nas.example/share/D24 Odd.mkv");
        Delete.recordFailure(file, new IllegalStateException("odd"));
        assertEquals("unexpected_IllegalStateException", Delete.failureReason(file, "delete"));
        Uri never = Uri.parse("smb://nas.example/share/D24 Never Recorded.mkv");
        assertNotEquals("unknown", Delete.failureReason(never, "delete"));
        assertEquals("not_recorded_at_delete", Delete.failureReason(never, "delete"));
    }
}
