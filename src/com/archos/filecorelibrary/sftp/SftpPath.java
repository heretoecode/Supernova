package com.archos.filecorelibrary.sftp;

import android.net.Uri;
import com.archos.filecorelibrary.sshj.SshjUtils;

/**
 * A path as the older SFTP library wants it. To it, * and ? in a name mean "anything goes" and \ hides the letter after
 * it: deleting "Who Sailed?.mkv" took "Who Sailed!.mkv" too. Marked, every character is only itself (0.161.1, R392).
 */
final class SftpPath
{
    private SftpPath()
    {
    }

    static String of(Uri uri)
    {
        return of(SshjUtils.getSftpPath(uri));
    }

    static String of(String path)
    {
        return path.replaceAll("[\\\\*?]", "\\\\$0");
    }
}
