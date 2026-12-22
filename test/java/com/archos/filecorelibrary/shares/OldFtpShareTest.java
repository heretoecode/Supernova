package com.archos.filecorelibrary.shares;

/** FTP, from an old server that only knows how to list, send and take files. */
public class OldFtpShareTest extends FtpShareTest
{
    @Override boolean modern()
    {
        return false;
    }
}
