package com.archos.filecorelibrary.sshj;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.net.ConnectException;
import java.util.concurrent.TimeoutException;
import net.schmizz.sshj.common.SSHException;
import net.schmizz.sshj.sftp.Response.StatusCode;
import net.schmizz.sshj.sftp.SFTPException;
import net.schmizz.sshj.transport.TransportException;
import net.schmizz.sshj.userauth.UserAuthException;
import org.junit.Test;

/** What a server over SSH meant: a "no" to the login, a "no" to one question, or nothing at all (0.161.1, R394). */
public class SshAnswersTest
{
    private static final String NONE_LEFT = "Exhausted available authentication methods";

    @Test public void onlyATurnedDownLoginAsksForThePasswordAgain()
    {
        assertTrue(SshjUtils.refused(new UserAuthException(NONE_LEFT)));
        assertTrue(SshjUtils.refused(new UserAuthException(NONE_LEFT, new UserAuthException("Not that one"))));
        assertFalse("quiet half-way", SshjUtils.refused(
            new UserAuthException(NONE_LEFT, new UserAuthException(new TimeoutException("Timeout expired")))));
        assertFalse("hung up half-way", SshjUtils.refused(
            new UserAuthException(NONE_LEFT, new UserAuthException(new TransportException("Broken transport")))));
        assertFalse("off", SshjUtils.refused(new ConnectException("Connection refused")));
        assertFalse(SshjUtils.refused(new TransportException("Could not verify the host key")));
    }

    @Test public void aNoLeavesTheConnectionAlone()
    {
        for (StatusCode no : new StatusCode[] {StatusCode.NO_SUCH_FILE, StatusCode.PERMISSION_DENIED,
                                               StatusCode.FAILURE, StatusCode.OP_UNSUPPORTED})
        {
            assertTrue(no.name(), SshjUtils.answered(new SFTPException(no, "No")));
        }
        for (StatusCode broken : new StatusCode[] {StatusCode.NO_CONNECTION, StatusCode.CONNECITON_LOST,
                                                   StatusCode.BAD_MESSAGE})
        {
            assertFalse(broken.name(), SshjUtils.answered(new SFTPException(broken, "Lost")));
        }
        assertFalse(SshjUtils.answered(new SFTPException("EOF while reading packet")));
        assertFalse(SshjUtils.answered(new SSHException("Stream closed")));
        assertFalse(SshjUtils.answered(new IOException("Socket closed")));
    }

    @Test public void aLinkBackUpIsKnownByItsPath()
    {
        String folder = "/media/Films/Series 1";
        for (String up : new String[] {".", "..", "../..", "../../..", "/", "/media", "/media/Films/", "../Series 1/",
                                       "../../Films/./Series 1", "../../../../.."})
        {
            assertTrue(up, SshjUtils.leadsBack(folder, up));
        }
        for (String elsewhere : new String[] {"Season 1", "../Series 2", "../Series 10", "/media/Films/Series 11",
                                              "/media/Film", "../../Shows", "...", "..hidden"})
        {
            assertFalse(elsewhere, SshjUtils.leadsBack(folder, elsewhere));
        }
        assertTrue(SshjUtils.leadsBack("/", "/"));
        assertFalse(SshjUtils.leadsBack("/", "media"));
    }
}
