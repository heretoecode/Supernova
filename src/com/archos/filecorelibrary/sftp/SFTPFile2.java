// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.filecorelibrary.sftp;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;
import com.archos.filecorelibrary.sshj.SshjUtils;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpATTRS;
import com.jcraft.jsch.SftpException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

public class SFTPFile2 extends MetaFile2 {

    private static final Logger log = LoggerFactory.getLogger(SFTPFile2.class);

    private static final long serialVersionUID = 2L;

    private final String mName;
    private final boolean mIsDirectory;
    private final boolean mIsFile;
    private final long mLastModified;
    private final boolean mCanRead;
    private final boolean mCanWrite;
    private final long mLength;
    private final String mUriString;
    
    /*
     * if this file is a symbolic link, filename isn't the same as file path
     * 
     */   
    public SFTPFile2(SftpATTRS stat, String filename, Uri uri) {
        if (filename == null){
            throw new IllegalArgumentException("filename cannot be null");
        }
        if (uri == null) {
            throw new IllegalArgumentException("uri cannot be null");
        }

        mUriString = uri.toString();
        mName = filename;
        mIsDirectory = stat.isDir();
        mIsFile = !stat.isDir();
        mLastModified = ((long) stat.getMTime()) * 1000L;
        //TODO : permissions
        mCanRead = true;
        mCanWrite = true;
        mLength = stat.getSize();
        if (log.isTraceEnabled()) log.trace("SFTPFile2: uri={}, mName={}, isDirectory={}, lastModified={}, length={}", mUriString, mName, mIsDirectory, mLastModified, mLength);
    }

    @SuppressWarnings("unused")
    private SFTPFile2() {
        throw new IllegalArgumentException("Unauthorized to create a SFTPFile2 from nothing! Can only be created from a com.jcraft.jsch.SftpATTRS and an android.net.Uri");
    }

    /**
     * An entry of a folder. A link is what it leads to; asked about it, the server follows it by itself, also when it
     * says "../Films" (0.161.1, R393).
     * @return null for a link that leads nowhere, or back to a folder it is in: a scan would go round for ever
     */
    static SFTPFile2 listed(ChannelSftp channel, ChannelSftp.LsEntry entry, Uri folder) {
        Uri uri = FileUtils.buildChildUri(folder, entry.getFilename());
        if (!entry.getAttrs().isLink())
            return new SFTPFile2(entry.getAttrs(), entry.getFilename(), uri);
        try {
            SftpATTRS target = channel.stat(SftpPath.of(uri));
            if (SshjUtils.leadsBack(SshjUtils.getSftpPath(folder), channel.readlink(SftpPath.of(uri))))
                return null;
            return new SFTPFile2(target, entry.getFilename(), uri);
        } catch (SftpException nowhere) {
            if (log.isDebugEnabled()) log.debug("listed: {} leads nowhere", uri, nowhere);
            return null;
        }
    }

    @Override
    public String getName() {
        return mName;
    }

    @Override
    public boolean isDirectory() {
        return mIsDirectory;
    }

    @Override
    public boolean isFile() {
        return mIsFile;
    }

    @Override
    public long lastModified() {
        return mLastModified;
    }

    @Override
    public long length() {
        return mLength;
    }

    @Override
    public boolean canRead() {
        return mCanRead;
    }

    @Override
    public boolean canWrite() {
        return mCanWrite;
    }

    @Override
    public boolean isRemote() {
        return true;
    }

    @Override
    public boolean equals(Object other) {
        if (other instanceof SFTPFile2) {
            return getUri().equals( ((SFTPFile2)other).getUri() );
        } else {
            return false;
        }
    }

    @Override
    public Uri getUri() {
        return Uri.parse(this.mUriString);
    }

    @Override
    public RawLister getRawListerInstance() {
        return new SFTPRawLister(getUri());
    }

    @Override
    public FileEditor getFileEditorInstance(Context ct) {
        return new SftpFileEditor(getUri());
    }

    /**
     * get metafile2 object from a uri (please use this only if absolutely necessary
     *
     */
    public static MetaFile2 fromUri(Uri uri) throws Exception {
        if (log.isDebugEnabled()) log.debug("fromUri: {}, path={}", uri, uri.getPath());
        Channel channel = null;
        try {
            channel = SFTPSession.getInstance().getSFTPChannel(uri);
            SftpATTRS attrs = ((ChannelSftp)channel).stat(SftpPath.of(uri));
            channel.disconnect();
            SFTPSession.getInstance().releaseSession(channel);
            return new SFTPFile2(attrs,FileUtils.getName(uri), uri);
        } catch (JSchException e) {
            log.warn("fromUri: JSchException for {}", uri, e);
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
            throw SFTPSession.told(e);
        } catch (SftpException e) {
            log.warn("fromUri: SftpException for {}", uri, e);
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
            throw e;
        }
    }
}
