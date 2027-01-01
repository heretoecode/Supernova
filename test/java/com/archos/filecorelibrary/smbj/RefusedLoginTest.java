package com.archos.filecorelibrary.smbj;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import com.archos.filecorelibrary.AuthenticationException;
import com.archos.filecorelibrary.ServerAnswer;
import com.hierynomus.mserref.NtStatus;
import com.hierynomus.mssmb2.SMB2MessageCommandCode;
import com.hierynomus.mssmb2.SMBApiException;
import java.io.IOException;
import org.junit.Test;

/** heretoecode/Supernova#424: a folder that a Windows share won't list is a failure, never a folder with nothing in it. */
public class RefusedLoginTest
{
    private static SMBApiException answer(NtStatus status, SMB2MessageCommandCode command)
    {
        return new SMBApiException(status.getValue(), command, null);
    }

    @Test public void aWrongPasswordIsARefusedLogin()
    {
        for (NtStatus status : new NtStatus[] {NtStatus.STATUS_LOGON_FAILURE, NtStatus.STATUS_ACCESS_DENIED,
                                               NtStatus.STATUS_ACCOUNT_DISABLED, NtStatus.STATUS_PASSWORD_EXPIRED})
        {
            SMBApiException refused = answer(status, SMB2MessageCommandCode.SMB2_SESSION_SETUP);
            assertThrows(status.name(), AuthenticationException.class, () -> SmbjRawLister.unlisted(refused));
            assertThrows("wrapped: " + status, AuthenticationException.class,
                         () -> SmbjRawLister.unlisted(new IOException(refused)));
        }
    }

    @Test public void anyOtherAnswerKeepsWhatTheServerSaid() throws Exception
    {
        SMBApiException gone = answer(NtStatus.STATUS_OBJECT_PATH_NOT_FOUND, SMB2MessageCommandCode.SMB2_CREATE);
        assertEquals(ServerAnswer.GONE, ServerAnswer.of(SmbjRawLister.unlisted(gone)));
        SMBApiException noSuchShare = answer(NtStatus.STATUS_BAD_NETWORK_NAME, SMB2MessageCommandCode.SMB2_TREE_CONNECT);
        assertEquals(ServerAnswer.NO, ServerAnswer.of(SmbjRawLister.unlisted(noSuchShare)));
    }

    @Test public void aLostLineStaysWhatItWas() throws Exception
    {
        IOException lost = new IOException("line lost");
        assertSame(lost, SmbjRawLister.unlisted(lost));
    }
}
