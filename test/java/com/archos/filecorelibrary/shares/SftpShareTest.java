package com.archos.filecorelibrary.shares;

import android.app.Application;
import android.net.Uri;
import java.io.File;
import java.util.List;
import org.apache.sshd.common.file.virtualfs.VirtualFileSystemFactory;
import org.apache.sshd.server.SshServer;
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider;
import org.apache.sshd.sftp.server.SftpSubsystemFactory;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** SFTP, from a real SSH server run by the test. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class SftpShareTest extends ShareContract
{
    private SshServer server;

    @Override Uri serve(File folder) throws Exception
    {
        System.setProperty("user.home", folder.getParent());
        server = SshServer.setUpDefaultServer();
        server.setHost("127.0.0.1");
        server.setPort(0);
        server.setKeyPairProvider(new SimpleGeneratorHostKeyProvider());
        server.setPasswordAuthenticator((user, password, session) -> USER.equals(user) && PASSWORD.equals(password));
        server.setSubsystemFactories(List.of(new SftpSubsystemFactory()));
        server.setFileSystemFactory(new VirtualFileSystemFactory(folder.toPath()));
        server.start();
        return Uri.parse(scheme() + "://127.0.0.1:" + server.getPort());
    }

    String scheme()
    {
        return "sftp";
    }

    @Override void stop() throws Exception
    {
        server.stop(true);
    }
}
