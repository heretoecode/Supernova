package com.archos.filecorelibrary.shares;

import android.app.Application;
import android.net.Uri;
import java.io.File;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** FTP, from a server that offers the newer commands (file facts, sizes, dates). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class FtpShareTest extends ShareContract
{
    private TinyFtpServer server;

    @Override Uri serve(File folder) throws Exception
    {
        server = new TinyFtpServer(folder, USER, PASSWORD, modern());
        return Uri.parse("ftp://127.0.0.1:" + server.port());
    }

    boolean modern()
    {
        return true;
    }

    @Override void stop() throws Exception
    {
        server.close();
    }
}
