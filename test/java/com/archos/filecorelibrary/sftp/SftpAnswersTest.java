package com.archos.filecorelibrary.sftp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.archos.filecorelibrary.AuthenticationException;
import com.jcraft.jsch.JSchException;
import java.io.IOException;
import java.net.ConnectException;
import org.junit.Test;

/** What kept the older SFTP method from connecting: only a login turned down is a wrong password (0.161.1, R394). */
public class SftpAnswersTest
{
    @Test public void onlyATurnedDownLoginIsAWrongPassword()
    {
        for (String no : new String[] {"Auth fail for methods 'publickey,password'", "Auth cancel",
                                       "SSH_MSG_DISCONNECT: 2 Too many authentication failures en-US"})
        {
            assertTrue(no, SFTPSession.told(new JSchException(no)) instanceof AuthenticationException);
        }
        ConnectException off = new ConnectException("Connection refused");
        assertSame(off, SFTPSession.told(new JSchException("java.net.ConnectException: Connection refused", off)));
        Exception down = SFTPSession.told(new JSchException("session is down"));
        assertEquals(IOException.class, down.getClass());
        assertEquals("session is down", down.getMessage());
    }

    @Test public void aNameIsOnlyItself()
    {
        assertEquals("/Films/What\\?/M\\*A\\*S\\*H [1970].mkv", SftpPath.of("/Films/What?/M*A*S*H [1970].mkv"));
        assertEquals("/Films/AC\\\\DC.mkv", SftpPath.of("/Films/AC\\DC.mkv"));
    }
}
