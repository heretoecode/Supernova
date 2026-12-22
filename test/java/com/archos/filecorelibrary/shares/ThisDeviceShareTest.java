package com.archos.filecorelibrary.shares;

import android.app.Application;
import android.net.Uri;
import java.io.File;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** This device's own folders and USB drives. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ThisDeviceShareTest extends ShareContract
{
    @Override Uri serve(File folder)
    {
        return Uri.fromFile(folder);
    }

    @Override void stop()
    {
    }

    @Override boolean asksForAPassword()
    {
        return false;
    }
}
