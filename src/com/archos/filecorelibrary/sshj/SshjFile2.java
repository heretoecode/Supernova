// Copyright 2023 Courville Software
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

package com.archos.filecorelibrary.sshj;

import static com.archos.filecorelibrary.sshj.SshjUtils.getSftpPath;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;

import net.schmizz.sshj.sftp.FileAttributes;
import net.schmizz.sshj.sftp.FileMode;
import net.schmizz.sshj.sftp.RemoteResourceInfo;
import net.schmizz.sshj.sftp.SFTPClient;
import net.schmizz.sshj.xfer.FilePermission;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.UnknownHostException;

public class SshjFile2 extends MetaFile2 {

    private static final Logger log = LoggerFactory.getLogger(SshjFile2.class);

    private static final long serialVersionUID = 2L;

    private final String mName;
    private final boolean mIsDirectory;
    private final boolean mIsFile;
    private final long mLastModified;
    private final boolean mCanRead;
    private final boolean mCanWrite;
    private final long mLength;
    private final String mUriString;

    public SshjFile2(RemoteResourceInfo fileOrDir, Uri uri) {
        if (log.isTraceEnabled()) log.trace("SshjFile2: {}", uri);
        final FileAttributes fileAttributes = fileOrDir.getAttributes();
        mUriString = uri.toString();
        mName = FileUtils.getName(uri);
        if (fileAttributes == null) log.error("SshjFile2: fileAttributes is null for {}", uri);
        // A server that sends no details for one entry: it is listed as a plain file of unknown size and date
        final FileMode.Type type = fileAttributes != null ? fileAttributes.getType() : FileMode.Type.REGULAR;
        mIsDirectory = (type == FileMode.Type.DIRECTORY);
        mIsFile = (type == FileMode.Type.REGULAR || type == FileMode.Type.SYMLINK);
        mLastModified = fileAttributes != null ? fileAttributes.getMtime() : 0;
        // TODO proper implementation of mCanRead/mCanWrite (would involve ssh session)
        /*
        // instead of saying true, assume if U/G/O is set to W that it is writeable
        // proper implementation would require to identify uid/gid of session
        mCanRead = fileAttributes.getPermissions().contains(FilePermission.USR_R) ||
                fileAttributes.getPermissions().contains(FilePermission.GRP_R) ||
                fileAttributes.getPermissions().contains(FilePermission.OTH_R);
        mCanWrite = fileAttributes.getPermissions().contains(FilePermission.USR_W) ||
                fileAttributes.getPermissions().contains(FilePermission.GRP_W) ||
                fileAttributes.getPermissions().contains(FilePermission.OTH_W);
         */
        mCanRead = true;
        mCanWrite = true;
        mLength = fileAttributes != null ? fileAttributes.getSize() : 0;
        if (log.isTraceEnabled()) log.trace("SshjFile2: uri={}, mName={}, isDirectory={}, lastModified={}, canWrite={}, length={}", mUriString, mName, isDirectory(), mLastModified, canWrite(), mLength);
    }

    public SshjFile2(FileAttributes fileAttributes, Uri uri) {
        if (fileAttributes == null) log.error("SshjFile2: argument fileAttributes is null for {}", uri);
        if (log.isTraceEnabled()) log.trace("SshjFile2: {}", uri);
        mUriString = uri.toString();
        mName = FileUtils.getName(uri);
        // A server that sends no details for one entry: it is listed as a plain file of unknown size and date
        final FileMode.Type type = fileAttributes != null ? fileAttributes.getType() : FileMode.Type.REGULAR;
        mIsDirectory = (type == FileMode.Type.DIRECTORY);
        mIsFile = (type == FileMode.Type.REGULAR || type == FileMode.Type.SYMLINK);
        mLastModified = fileAttributes != null ? fileAttributes.getMtime() : 0;
        // TODO proper implementation of mCanRead/mCanWrite (would involve ssh session)
        /*
        mCanRead = fileAttributes.getPermissions().contains(FilePermission.USR_R) ||
                fileAttributes.getPermissions().contains(FilePermission.GRP_R) ||
                fileAttributes.getPermissions().contains(FilePermission.OTH_R);
        mCanWrite = fileAttributes.getPermissions().contains(FilePermission.USR_W) ||
                fileAttributes.getPermissions().contains(FilePermission.GRP_W) ||
                fileAttributes.getPermissions().contains(FilePermission.OTH_W);
         */
        mCanRead = true;
        mCanWrite = true;
        mLength = fileAttributes != null ? fileAttributes.getSize() : 0;
        if (log.isTraceEnabled()) log.trace("SshjFile2: uriString={}, mName={}, isDirectory={}, lastModified={}, canWrite={}, length={}", mUriString, mName, isDirectory(), mLastModified, canWrite(), mLength);
    }

    /**
     * An entry of a folder. A link is what it leads to, as every other kind of connection shows it: a folder can be
     * opened, a film has its own size (0.161.1, R393).
     * @return null for a link that leads nowhere, or back to a folder it is in: a scan would go round for ever; and for
     * one the server won't follow for this account, which says nothing about the rest of the folder (0.162.2)
     */
    static SshjFile2 listed(SFTPClient client, RemoteResourceInfo entry, Uri folder) throws IOException {
        Uri uri = FileUtils.buildChildUri(folder, entry.getName());
        FileAttributes own = entry.getAttributes();
        if (own == null || own.getType() != FileMode.Type.SYMLINK)
            return new SshjFile2(entry, uri);
        String path = getSftpPath(uri);
        try {
            FileAttributes target = client.statExistence(path);
            if (target == null || SshjUtils.leadsBack(getSftpPath(folder), client.readlink(path)))
                return null;
            return new SshjFile2(target, uri);
        } catch (IOException refused) {
            if (!SshjUtils.answered(refused))
                throw refused;
            log.debug("listed: {} can't be followed", uri, refused);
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
        if (other instanceof SshjFile2) {
            return getUri().equals(((SshjFile2) other).getUri());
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
        return new SshjRawLister(getUri());
    }

    @Override
    public FileEditor getFileEditorInstance(Context ct) {
        return new SshjFileEditor(Uri.parse(mUriString));
    }

    /**
     * get metafile2 object from a uri (please use this only if absolutely necessary)
     */
    public static MetaFile2 fromUri(Uri uri) throws Exception {
        if (log.isTraceEnabled()) log.trace("fromUri: {}", uri);
        FileAttributes found;
        try {
            found = SshjUtils.reading(uri,
                    () -> SshjUtils.peekInstance().getSFTPClient(uri).statExistence(getSftpPath(uri)));
        } catch (IOException e) {
            log.warn("fromUri: caught IOException", e);
            SshjUtils.failed(uri, e);
            if (e.getCause() instanceof UnknownHostException)
                throw (UnknownHostException) e.getCause();
            throw e;
        }
        if (found == null)
            throw new FileNotFoundException("No such file");
        return new SshjFile2(found, uri);
    }

}
