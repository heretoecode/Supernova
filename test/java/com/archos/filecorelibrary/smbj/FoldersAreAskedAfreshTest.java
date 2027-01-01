package com.archos.filecorelibrary.smbj;

import static org.junit.Assert.assertFalse;

import android.app.Application;
import com.hierynomus.mssmb2.SMB2GlobalCapability;
import com.hierynomus.smbj.SmbConfig;
import java.lang.reflect.Field;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * heretoecode/Supernova#406: a newer Samba lends out its folders ("directory leases"), and the library then keeps a
 * folder's listing until the server says it changed. Files that the server adds by itself were never noticed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class FoldersAreAskedAfreshTest
{
    @Test public void noFolderIsBorrowed() throws Exception
    {
        SmbjUtils.getInstance(RuntimeEnvironment.getApplication());
        Field kept = SmbjUtils.class.getDeclaredField("smbConfig");
        kept.setAccessible(true);
        SmbConfig asked = (SmbConfig)kept.get(null);
        assertFalse(asked.isDirectoryLeasingEnabled());
        assertFalse(asked.getClientCapabilities().contains(
            SMB2GlobalCapability.SMB2_GLOBAL_CAP_DIRECTORY_LEASING));
    }
}
