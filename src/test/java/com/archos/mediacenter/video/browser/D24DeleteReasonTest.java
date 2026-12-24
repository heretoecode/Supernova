package com.archos.mediacenter.video.browser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.net.Uri;
import com.archos.filecorelibrary.localstorage.LocalStorageFileEditor;
import com.archos.mediacenter.video.browser.DeleteFailure.Reason;
import com.archos.mediacenter.video.leanback.DeviceFiles;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * D24 (0.158.12 report: "delete_failed reason=unknown"): paths that failed a delete without an exception (Android's
 * permission answer, a source that answered no, a file still there) recorded no reason. Each now names one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class D24DeleteReasonTest
{
    private static String words(DeleteFailure failure, String file)
    {
        return failure.words(new PlaceName(RuntimeEnvironment.getApplication()), Uri.parse(file), false);
    }

    /** Android 11 without access to all files: a film that another app put there stays. */
    @Test @Config(sdk = 30, shadows = DeviceFiles.OwnFilesOnly.class)
    public void withoutPermissionTheReasonIsAndroids()
    {
        DeleteFailure failure = DeleteFailure.of(new LocalStorageFileEditor.DeleteFailException());
        assertEquals("android_permission_declined", failure.name());
        assertEquals("Android didn't give permission to delete this file.",
                     words(failure, "file:///storage/emulated/0/Movies/D24%20Declined.mkv"));
    }

    @Test @Config(sdk = 30, shadows = DeviceFiles.EveryFile.class)
    public void withAccessItIsStillThere()
    {
        DeleteFailure failure = DeleteFailure.of(new LocalStorageFileEditor.DeleteFailException());
        assertEquals("file_still_there_after_delete", failure.name());
        assertEquals("The file is still on this device after deleting. Try again.",
                     words(failure, "file:///storage/emulated/0/Movies/D24%20Still%20There.mkv"));
    }

    @Test public void aSourceThatAnsweredNoNamesItsReason()
    {
        DeleteFailure failure = new DeleteFailure(Reason.SAID_NO);
        assertEquals("source_answered_no", failure.name());
        assertEquals("This device didn't delete this file.",
                     words(failure, "file:///storage/emulated/0/Movies/D24%20Answered%20No.mkv"));
    }

    @Test public void anUnexpectedFailureNamesItsClassNotUnknown()
    {
        assertEquals("unexpected_IllegalStateException", DeleteFailure.of(new IllegalStateException("odd")).name());
        for (Reason reason : Reason.values())
        {
            assertNotEquals("unknown", new DeleteFailure(reason).name());
        }
    }
}
