package com.archos.filecorelibrary;

import com.archos.filecorelibrary.sshj.SshjUtils;
import com.hierynomus.mserref.NtStatus;
import com.hierynomus.mssmb2.SMBApiException;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;
import com.thegrizzlylabs.sardineandroid.impl.SardineException;
import java.io.FileNotFoundException;
import java.io.IOException;
import jcifs.smb.SmbAuthException;
import jcifs.smb.SmbException;
import net.schmizz.sshj.sftp.SFTPException;

/**
 * What a server meant by a failure, whichever way it is reached: every way has exceptions of its own, and a server's
 * "no" must never be taken for a server that couldn't be reached (0.161.1).
 */
public enum ServerAnswer
{
    /** What was asked for isn't there. */
    GONE,
    /** It won't: the login, or the file's own permissions, don't allow it. */
    REFUSED,
    /** It was reached and said no, for a reason of its own. */
    NO,
    /** None: it couldn't be reached, or the fault is somewhere else. */
    NONE;

    /** Failures are wrapped in one another, never this deep. */
    private static final int DEEPEST = 8;

    /** The answer that this failure carries, or one of the failures behind it. */
    public static ServerAnswer of(Throwable failure)
    {
        Throwable each = failure;
        for (int depth = 0; each != null && depth < DEEPEST; depth++)
        {
            ServerAnswer answer = in(each);
            if (answer != NONE)
            {
                return answer;
            }
            each = each.getCause();
        }
        return NONE;
    }

    private static ServerAnswer in(Throwable failure)
    {
        if (failure instanceof FileNotFoundException)
        {
            return GONE;
        }
        if (failure instanceof AuthenticationException || failure instanceof SmbAuthException)
        {
            return REFUSED;
        }
        if (failure instanceof SFTPException)
        {
            return ofSftp((SFTPException) failure);
        }
        if (failure instanceof SftpException)
        {
            return ofOlderSftp((SftpException) failure);
        }
        if (failure instanceof SMBApiException)
        {
            return ofSmb(((SMBApiException) failure).getStatus());
        }
        if (failure instanceof SmbException)
        {
            return ofOlderSmb(((SmbException) failure).getNtStatus());
        }
        if (failure instanceof SardineException)
        {
            return ofHttp(((SardineException) failure).getStatusCode());
        }
        return NONE;
    }

    private static ServerAnswer ofSftp(SFTPException failure)
    {
        switch (failure.getStatusCode())
        {
            case NO_SUCH_FILE:
            case NO_SUCH_PATH:
                return GONE;
            case PERMISSION_DENIED:
            case WRITE_PROTECT:
                return REFUSED;
            default:
                return SshjUtils.answered(failure) ? NO : NONE;
        }
    }

    private static ServerAnswer ofOlderSftp(SftpException failure)
    {
        switch (failure.id)
        {
            case ChannelSftp.SSH_FX_NO_SUCH_FILE:
                return GONE;
            case ChannelSftp.SSH_FX_PERMISSION_DENIED:
                return REFUSED;
            case ChannelSftp.SSH_FX_NO_CONNECTION:
            case ChannelSftp.SSH_FX_CONNECTION_LOST:
                return NONE;
            default:
                // A line that broke is wrapped in one of these too
                return failure.getCause() == null ? NO : NONE;
        }
    }

    private static ServerAnswer ofSmb(NtStatus status)
    {
        switch (status)
        {
            case STATUS_NO_SUCH_FILE:
            case STATUS_OBJECT_NAME_NOT_FOUND:
            case STATUS_OBJECT_PATH_NOT_FOUND:
                return GONE;
            case STATUS_ACCESS_DENIED:
            case STATUS_CANNOT_DELETE:
            case STATUS_LOGON_FAILURE:
            case STATUS_LOGON_TYPE_NOT_GRANTED:
            case STATUS_ACCOUNT_DISABLED:
            case STATUS_PASSWORD_EXPIRED:
                return REFUSED;
            case STATUS_NETWORK_NAME_DELETED:
            case STATUS_USER_SESSION_DELETED:
            case STATUS_NETWORK_SESSION_EXPIRED:
                return NONE;
            default:
                return NO;
        }
    }

    private static ServerAnswer ofOlderSmb(int status)
    {
        switch (status)
        {
            case SmbException.NT_STATUS_NO_SUCH_FILE:
            case SmbException.NT_STATUS_OBJECT_NAME_NOT_FOUND:
            case SmbException.NT_STATUS_OBJECT_PATH_NOT_FOUND:
                return GONE;
            case SmbException.NT_STATUS_ACCESS_DENIED:
            case SmbException.NT_STATUS_NETWORK_ACCESS_DENIED:
            case SmbException.NT_STATUS_CANNOT_DELETE:
                return REFUSED;
            case SmbException.NT_STATUS_UNSUCCESSFUL:
            case SmbException.NT_STATUS_NETWORK_NAME_DELETED:
            case SmbException.NT_STATUS_OK:
                return NONE;
            default:
                return NO;
        }
    }

    private static ServerAnswer ofHttp(int status)
    {
        switch (status)
        {
            case 404:
            case 410:
                return GONE;
            case 401:
            case 403:
            case 405:
            case 409:
            case 423:
                return REFUSED;
            default:
                return NO;
        }
    }

    /** The number a web server answered with (403), or -1 when it was no such server. */
    public static int httpStatus(Throwable failure)
    {
        Throwable each = failure;
        for (int depth = 0; each != null && depth < DEEPEST; depth++)
        {
            if (each instanceof SardineException)
            {
                return ((SardineException) each).getStatusCode();
            }
            each = each.getCause();
        }
        return -1;
    }

    /** Whether the server couldn't be reached, or stopped answering. */
    public static boolean unreached(Throwable failure)
    {
        if (of(failure) != NONE)
        {
            return false;
        }
        Throwable each = failure;
        for (int depth = 0; each != null && depth < DEEPEST; depth++)
        {
            if (each instanceof IOException || each instanceof JSchException)
            {
                return true;
            }
            each = each.getCause();
        }
        return false;
    }
}
