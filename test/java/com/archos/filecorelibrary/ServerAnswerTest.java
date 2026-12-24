package com.archos.filecorelibrary;

import static com.archos.filecorelibrary.ServerAnswer.GONE;
import static com.archos.filecorelibrary.ServerAnswer.NO;
import static com.archos.filecorelibrary.ServerAnswer.NONE;
import static com.archos.filecorelibrary.ServerAnswer.REFUSED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hierynomus.mserref.NtStatus;
import com.hierynomus.mssmb2.SMB2MessageCommandCode;
import com.hierynomus.mssmb2.SMBApiException;
import com.hierynomus.smbj.common.SMBRuntimeException;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;
import com.thegrizzlylabs.sardineandroid.impl.SardineException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import jcifs.smb.SmbException;
import net.schmizz.sshj.sftp.Response.StatusCode;
import net.schmizz.sshj.sftp.SFTPException;
import org.junit.Test;

/** One set of answers for every kind of connection (0.161.1). */
public class ServerAnswerTest
{
    private static SMBApiException smb(NtStatus status)
    {
        return new SMBApiException(status.getValue(), SMB2MessageCommandCode.SMB2_CREATE, "Create failed", null);
    }

    private static void check(ServerAnswer expected, Throwable failure)
    {
        assertEquals(String.valueOf(failure), expected, ServerAnswer.of(failure));
        assertFalse(String.valueOf(failure), ServerAnswer.unreached(failure));
    }

    @Test public void aFileThatIsNotThere()
    {
        check(GONE, new FileNotFoundException("/Films/Anchor.mkv"));
        check(GONE, new SFTPException(StatusCode.NO_SUCH_FILE, "No such file"));
        check(GONE, new SftpException(2, "No such file"));
        check(GONE, smb(NtStatus.STATUS_OBJECT_NAME_NOT_FOUND));
        check(GONE, smb(NtStatus.STATUS_OBJECT_PATH_NOT_FOUND));
        check(GONE, new SmbException(SmbException.NT_STATUS_OBJECT_NAME_NOT_FOUND, false));
        check(GONE, new SardineException("Gone", 404, "Not Found"));
    }

    @Test public void aServerThatWillNot()
    {
        check(REFUSED, new AuthenticationException());
        check(REFUSED, new SFTPException(StatusCode.PERMISSION_DENIED, "Permission denied"));
        check(REFUSED, new SftpException(3, "Permission denied"));
        check(REFUSED, smb(NtStatus.STATUS_ACCESS_DENIED));
        check(REFUSED, smb(NtStatus.STATUS_CANNOT_DELETE));
        check(REFUSED, new SmbException(SmbException.NT_STATUS_ACCESS_DENIED, false));
        check(REFUSED, new SardineException("Locked", 423, "Locked"));
        check(REFUSED, new IllegalStateException("wrapped", smb(NtStatus.STATUS_ACCESS_DENIED)));
    }

    @Test public void aServerWithAReasonOfItsOwn()
    {
        check(NO, new SFTPException(StatusCode.FAILURE, "Failure"));
        check(NO, new SftpException(4, "Failure"));
        check(NO, smb(NtStatus.STATUS_SHARING_VIOLATION));
        check(NO, new SmbException(SmbException.NT_STATUS_SHARING_VIOLATION, false));
        check(NO, new SardineException("Broken", 503, "Unavailable"));
    }

    @Test public void aServerThatDidNotAnswer()
    {
        for (Throwable silent : new Throwable[] {
                 new ConnectException("Connection refused"), new SocketTimeoutException("Read timed out"),
                 new SFTPException(StatusCode.CONNECITON_LOST, "Lost"), new JSchException("session is down"),
                 new SftpException(4, "", new IOException("Pipe closed")),
                 new SMBRuntimeException(new IOException("Broken pipe")), new SmbException("Failed to connect")})
        {
            assertEquals(String.valueOf(silent), NONE, ServerAnswer.of(silent));
            assertTrue(String.valueOf(silent), ServerAnswer.unreached(silent));
        }
    }

    @Test public void aWebServersNumberIsReadThroughWhatWrapsIt()
    {
        assertEquals(405, ServerAnswer.httpStatus(new SardineException("No", 405, "Method Not Allowed")));
        assertEquals(500, ServerAnswer.httpStatus(new IOException(new SardineException("Broken", 500, "Error"))));
        assertEquals("another kind of server", -1, ServerAnswer.httpStatus(smb(NtStatus.STATUS_ACCESS_DENIED)));
        assertEquals("no failure", -1, ServerAnswer.httpStatus(null));
    }

    @Test public void aFaultOfOurOwnIsNobodysAnswer()
    {
        assertEquals(NONE, ServerAnswer.of(new IllegalStateException("odd")));
        assertFalse(ServerAnswer.unreached(new IllegalStateException("odd")));
        assertEquals(NONE, ServerAnswer.of(null));
        assertFalse(ServerAnswer.unreached(null));
    }
}
