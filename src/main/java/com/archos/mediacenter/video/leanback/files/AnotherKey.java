package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;

import com.archos.filecorelibrary.sftp.SftpHostTrust;

import java.util.Locale;

/**
 * An SFTP server shows a key by which it is known from the first time on. Another one means that it has been set up
 * anew, or that another machine answers at its address. It was refused without a word, for ever: the setting to
 * forget the old key stood on no page any more (health check 31).
 */
final class AnotherKey
{
    static final String WHY = "It may have been set up anew, or another machine may be answering at its address.";
    private static final int USUAL_PORT = 22;
    /** Failures are wrapped in one another, never this deep. */
    private static final int DEEPEST = 8;

    private AnotherKey()
    {
    }

    static boolean shown(Throwable failure)
    {
        Throwable each = failure;
        for (int depth = 0; each != null && depth < DEEPEST; depth++)
        {
            // Both ways of reaching such a server belong to the library: here they are known by their words only.
            String said = each.toString();
            if (said.contains("HOST_KEY_NOT_VERIFIABLE") || said.contains("HostKey has been changed"))
            {
                return true;
            }
            each = each.getCause();
        }
        return false;
    }

    static String words(String connection)
    {
        return connection + " doesn't show the key it had before";
    }

    /** Forgets the old key: the one it shows next is the one it is known by. */
    static void trust(Uri folder)
    {
        int port = folder.getPort() < 0 ? USUAL_PORT : folder.getPort();
        SftpHostTrust.forget(String.valueOf(folder.getHost()).toLowerCase(Locale.ROOT) + ":" + port);
    }
}
