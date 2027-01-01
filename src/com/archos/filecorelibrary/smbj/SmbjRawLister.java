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

package com.archos.filecorelibrary.smbj;

import static com.archos.filecorelibrary.FileUtils.getFilePath;
import static com.archos.filecorelibrary.FileUtils.getShareName;
import static com.archos.filecorelibrary.FileUtils.isDotDirectoryEntry;

import android.net.Uri;

import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;
import com.archos.filecorelibrary.ServerAnswer;
import com.archos.filecorelibrary.AuthenticationException;
import com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation;
import com.hierynomus.smbj.session.SMB2GuestSigningRequiredException;
import com.hierynomus.smbj.share.DiskShare;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class SmbjRawLister extends RawLister {

    private static final Logger log = LoggerFactory.getLogger(SmbjRawLister.class);

    public SmbjRawLister(Uri uri) {
        super(uri);
    }

    @Override
    public ArrayList<MetaFile2> getFileList() throws IOException, AuthenticationException {
        try {
            var files = new ArrayList<MetaFile2>();
            final SmbjUtils smbjUtils = SmbjUtils.peekInstance();
            if (smbjUtils == null) {
                throw new IOException("SmbjUtils instance is null");
            }
            final String filePath = getFilePath(mUri);
            final String shareName = getShareName(mUri);
            List<FileIdBothDirectoryInformation> diskShareLst = smbjUtils.withReadRetry(mUri, () -> {
                DiskShare share = smbjUtils.getSmbShare(mUri);
                if (share == null) {
                    throw new IOException("Failed to connect to SMB share: share is null for " + mUri);
                }
                return share.list(filePath);
            });
            for (var fileOrDir : diskShareLst) {
                final String filename = fileOrDir.getFileName();
                if (isDotDirectoryEntry(filename)) {
                    continue;
                }
                final String fullFilename = "/" + shareName + "/" + filename;
                if (log.isTraceEnabled()) log.trace("getFileList: adding {}", fullFilename);
                files.add(new SmbjFile2(fileOrDir, FileUtils.buildChildUri(mUri, filename)));
            }
            return files;
        } catch (SMB2GuestSigningRequiredException e) {
            log.warn("SMB2GuestSigningRequiredException listing smbj files", e);
            throw new AuthenticationException();
        } catch (Throwable failure) {
            throw unlisted(failure);
        }
    }

    /**
     * What a folder that couldn't be listed is told as: a refused login, or the failure itself. It was null for most of
     * the server's answers, a wrong password among them, and was taken for an empty folder (heretoecode/Supernova#424).
     */
    static IOException unlisted(Throwable failure) throws AuthenticationException {
        log.warn("Failed listing smbj files", failure);
        if (ServerAnswer.of(failure) == ServerAnswer.REFUSED) {
            throw new AuthenticationException();
        }
        return failure instanceof IOException ? (IOException) failure : new IOException("Not listed", failure);
    }

}
