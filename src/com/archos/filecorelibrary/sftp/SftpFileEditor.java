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

import com.archos.filecorelibrary.NetworkHost;

import android.net.Uri;
import android.util.Log;

import com.archos.filecorelibrary.TransportReadObserver;
import com.archos.filecorelibrary.TransportOperationTrace;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.OwnedStreams;
import com.archos.filecorelibrary.ReadOptions;
import com.archos.filecorelibrary.sshj.SshjUtils;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpATTRS;
import com.jcraft.jsch.SftpException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class SftpFileEditor  extends FileEditor{

    private static final Logger log = LoggerFactory.getLogger(SftpFileEditor.class);

    private static final String TAG = "SftpFileEditor";
    private static final boolean DBG = false;

    public SftpFileEditor(Uri uri) {
        super(uri);
    }

    @Override
    public boolean touchFile() {
        return false;
    }

    @Override
    public boolean mkdir() {
        if (log.isDebugEnabled()) log.debug("mkdir: {}", mUri.getPath());
        Channel channel = null;
        try {
            channel = SFTPSession.getInstance().getSFTPChannel(mUri);
            ChannelSftp channelSftp = (ChannelSftp)channel;
            channelSftp.mkdir(SshjUtils.getSftpPath(mUri)); // the one call that takes a name as it stands
            channel.disconnect();
            SFTPSession.getInstance().releaseSession(channel);
            return true;
        }
        catch (SftpException e) {
            log.warn("mkdir: SftpException for {}", mUri, e);
        } catch (JSchException e) {
            log.warn("mkdir: JSchException for {}", mUri, e);
        } finally {
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
        }
        return false;
    }

    private void releaseChannel(Channel channel) {
        try {
            channel.disconnect();
        } finally {
            SFTPSession.getInstance().releaseSession(channel);
        }
    }

    private InputStream openInputStream(long from, ReadOptions options) throws JSchException, SftpException
    {
        try (TransportOperationTrace operation = TransportOperationTrace.begin(
            TransportReadObserver.Protocol.SFTP, mUri))
        {
            try
            {
                return operation.observe(observedopenInputStream(from, options));
            }
            catch (Exception | Error failure)
            {
                operation.failed(failure);
                throw failure;
            }
        }
    }

    private InputStream observedopenInputStream(long from, ReadOptions options) throws JSchException, SftpException {
        if (from < 0) throw new IllegalArgumentException("Negative file offset");
        Channel channel = SFTPSession.getInstance().getSFTPChannel(mUri);
        try {
            ((ChannelSftp) channel).setBulkRequests(options.pipelineDepth());
            InputStream stream = ((ChannelSftp) channel).get(SftpPath.of(mUri), null, from);
            return TransportReadObserver.observe(TransportReadObserver.Protocol.SFTP, options.wrap(OwnedStreams.input(stream, () -> releaseChannel(channel))));
        } catch (Throwable failure) {
            try { releaseChannel(channel); }
            catch (Throwable closeFailure) { failure.addSuppressed(closeFailure); }
            throw failure;
        }
    }

    @Override
    public InputStream getInputStream() throws FileNotFoundException, JSchException, SftpException {
        return openInputStream(0, ReadOptions.DEFAULT);
    }

    @Override
    public InputStream getInputStream(long from) throws Exception {
        return openInputStream(from, ReadOptions.DEFAULT);
    }

    @Override
    public InputStream getInputStream(ReadOptions options) throws Exception {
        return getInputStream(0, options);
    }

    @Override
    public InputStream getInputStream(long from, ReadOptions options) throws Exception {
        return openInputStream(from, options);
    }

    @Override
    public OutputStream getOutputStream() throws FileNotFoundException, JSchException, SftpException {
        Channel channel = SFTPSession.getInstance().getSFTPChannel(mUri);
        try {
            OutputStream stream = ((ChannelSftp) channel).put(SftpPath.of(mUri));
            return OwnedStreams.output(stream, () -> releaseChannel(channel));
        } catch (Throwable failure) {
            try { releaseChannel(channel); }
            catch (Throwable closeFailure) { failure.addSuppressed(closeFailure); }
            throw failure;
        }
    }

    /** This one file: the protocol's own call for it refuses a folder. */
    @Override
    public boolean delete() throws Exception {
        if (log.isDebugEnabled()) log.debug("delete: {}", mUri);
        Channel channel = null;
        try {
            channel = SFTPSession.getInstance().getSFTPChannel(mUri);
            ((ChannelSftp)channel).rm(SftpPath.of(mUri));
            return true;
        } catch (JSchException e) {
            log.warn("delete: JSchException for {}", mUri, e);
            throw SFTPSession.told(e);
        } finally {
            if (channel != null && channel.isConnected())
                releaseChannel(channel);
        }
    }

    @Override
    public boolean deletesEmptyFolders() {
        return true;
    }

    /** The protocol's own call for it refuses a folder that holds anything. */
    @Override
    public boolean deleteEmptyFolder() throws Exception {
        Channel channel = SFTPSession.getInstance().getSFTPChannel(mUri);
        try {
            ((ChannelSftp)channel).rmdir(SftpPath.of(mUri));
            return true;
        } catch (SftpException refused) {
            if (log.isDebugEnabled()) log.debug("deleteEmptyFolder: {} stays", mUri, refused);
            return false;
        } finally {
            releaseChannel(channel);
        }
    }

    @Override
    public boolean rename(String newName){
        if (log.isDebugEnabled()) log.debug("rename: {} to {}", mUri.getPath(), newName);
        Channel channel = null;
        try {
             channel = SFTPSession.getInstance().getSFTPChannel(mUri);
            String path = SshjUtils.getSftpPath(mUri);
            String renamed = new File(new File(path).getParentFile(), newName).getPath();
            ((ChannelSftp)channel).rename(SftpPath.of(path), SftpPath.of(renamed));
            channel.disconnect();
            SFTPSession.getInstance().releaseSession(channel);
            return true;
        } catch (Exception e) {
            log.warn("rename: failed to rename {} to {}", mUri, newName, e);
        }finally {
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
        }
        return false;
    }

    @Override
    public boolean move(Uri uri) {
        if(!mUri.getScheme().equals(uri.getScheme())|| !NetworkHost.sameHost(NetworkHost.host(mUri), NetworkHost.host(uri))||NetworkHost.port(mUri)!=NetworkHost.port(uri))
            return false;
        if (log.isDebugEnabled()) log.debug("move: {} to {}", mUri, uri);
        Channel channel = null;
        try {
            channel = SFTPSession.getInstance().getSFTPChannel(mUri);
            ((ChannelSftp)channel).rename(SftpPath.of(mUri), SftpPath.of(uri));
            channel.disconnect();
            SFTPSession.getInstance().releaseSession(channel);
            return true;
        } catch (Exception e) {
            log.warn("move: failed to move {} to {}", mUri, uri, e);
        }finally {
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
        }
        return false;
    }


    @Override
    public boolean exists() {
        if (log.isTraceEnabled()) log.trace("exists: checking {}", mUri.getPath());
        Channel channel = null;
        try {
            channel = SFTPSession.getInstance().getSFTPChannel(mUri);
            SftpATTRS attrs =  ((ChannelSftp)channel).stat(SftpPath.of(mUri));
            channel.disconnect();
            SFTPSession.getInstance().releaseSession(channel);
            return attrs !=null;
        } catch (Exception e) {
            if(channel!=null&&channel.isConnected())
                channel.disconnect();
            if (DBG) Log.d(TAG, mUri + " not found");
            //generating an exception is the way to check if the file/dir exists thus silence the stacktrace
            //e.printStackTrace();
        }finally {
            if(channel!=null&&channel.isConnected()) {
                channel.disconnect();
                SFTPSession.getInstance().releaseSession(channel);
            }
        }
        return false;
    }


}
