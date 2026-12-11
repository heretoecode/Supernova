package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.files.ConnectionLine;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** R50: a source that fails sign-in three scans in a row is paused and its connection says Needs a look. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R50SignInPauseTest
{
    @Test
    public void threeSignInFailuresInARowPauseASource()
    {
        Context context = RuntimeEnvironment.getApplication();
        Uri folder = Uri.parse("sftp://old-login@seedbox.example.net/media");
        String id = ScanSourceHealth.idOf(folder.toString());
        ScanSourceHealth.scanned(context, id, true, false);
        ScanSourceHealth.scanned(context, id, true, false);
        assertFalse("two failures are not enough", ScanSourceHealth.paused(context, folder));
        ScanSourceHealth.scanned(context, id, true, false);
        assertTrue("three in a row pause it", ScanSourceHealth.paused(context, folder));
        assertEquals("Needs a look", ConnectionLine.NEEDS_A_LOOK);
        ScanSourceHealth.resume(context, Collections.singletonList(folder));
        assertFalse("Test tries it again", ScanSourceHealth.paused(context, folder));
    }

    @Test
    public void aScanThatSignsInClearsTheCount()
    {
        assertEquals(1, ScanSourceHealth.next(0, true));
        assertEquals(0, ScanSourceHealth.next(2, false));
        assertFalse(ScanSourceHealth.paused(2));
        assertTrue(ScanSourceHealth.paused(ScanSourceHealth.PAUSE_AFTER));
        assertTrue("a sign-in refusal reads as one",
                   LibraryScanController.failure("SftpAuthenticationException", "connect")
                   == ScanProgress.Failure.SIGN_IN);
    }
}
