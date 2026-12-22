package com.archos.filecorelibrary.shares;

/** SFTP through the other library, the one the quicker setting uses. */
public class SshjShareTest extends SftpShareTest
{
    @Override String scheme()
    {
        return "sshj";
    }
}
