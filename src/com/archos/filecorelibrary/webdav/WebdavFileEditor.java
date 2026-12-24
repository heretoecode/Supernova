// Copyright 2023 Pierre-Hugues HUSSON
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

package com.archos.filecorelibrary.webdav;

import static com.archos.filecorelibrary.FileUtils.caughtException;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.TransportReadObserver;
import com.archos.filecorelibrary.TransportOperationTrace;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.OwnedStreams;
import com.archos.filecorelibrary.FileUtils;
import com.thegrizzlylabs.sardineandroid.impl.OkHttpSardine;
import com.thegrizzlylabs.sardineandroid.impl.SardineException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;

import okhttp3.Request;
import okhttp3.Headers;
import okhttp3.OkHttpClient;

public class WebdavFileEditor extends FileEditor {

    private static final Logger log = LoggerFactory.getLogger(WebdavFileEditor.class);

    private OkHttpSardine mSardine;
    private OkHttpClient mHttpClient;
    private long mLength = -1;
    private boolean alreadyAbsent;
    public boolean wasAlreadyAbsent(){return alreadyAbsent;}

    public WebdavFileEditor(Uri uri) {
        super(FileUtils.wholeAddress(uri));
        mSardine = WebdavUtils.peekInstance().getSardine(uri);
        mHttpClient = WebdavUtils.peekInstance().getHttpClient(uri);
    }

    @Override
    public InputStream getInputStream() throws Exception {
        return getInputStream(-1);
    }

    @Override
    public InputStream getInputStream(long from) throws Exception
    {
        try (TransportOperationTrace operation = TransportOperationTrace.begin(
            "webdavs".equalsIgnoreCase(mUri.getScheme()) ?
                TransportReadObserver.Protocol.WEBDAVS : TransportReadObserver.Protocol.WEBDAV, mUri))
        {
            try
            {
                return operation.observe(observedgetInputStream(from));
            }
            catch (Exception | Error failure)
            {
                operation.failed(failure);
                throw failure;
            }
        }
    }

    private InputStream observedgetInputStream(long from) throws Exception {
        var uri = WebdavFile2.uriToHttp(mUri);
        if (log.isTraceEnabled()) log.trace("getInputStream: requesting length for {}", uri);
        var reqBuilder = new Request.Builder()
            .url(uri.toString())
            .get();
        if (from >= 0) {
            var headers = new HashMap<String, String>();
            headers.put("Range", "bytes=" + from + "-");
            reqBuilder.headers(Headers.of(headers));
        }
        var req = reqBuilder.build();
        var call = mHttpClient.newCall(req);
        var resp = call.execute();
        TransportOperationTrace.response(resp.code());
        try {
            if (from >= 0) {
                if (resp.code() == 416) {
                    throw new IOException("HTTP 416: Range Not Satisfiable for offset " + from);
                }
                if (resp.code() != 206) {
                    throw new IOException("Server returned HTTP " + resp.code() + " instead of 206 Partial Content for range offset " + from);
                }
                var contentRange = resp.header("Content-Range");
                if (contentRange == null || !validateExactContentRangeStart(contentRange, from)) {
                    throw new IOException("Content-Range missing or invalid: expected start " + from + ", got: " + contentRange);
                }
            } else if (!resp.isSuccessful()) {
                throw new IOException("HTTP error " + resp.code() + ": " + resp.message());
            }

            var body = resp.body();
            if (body == null) {
                throw new IOException("Empty response body for: " + uri);
            }

            // For 206 Partial Content responses, extract total size from Content-Range
            // header (format: "bytes start-end/total") rather than Content-Length which
            // only reflects the partial response size
            var contentRange = resp.header("Content-Range");
            if (contentRange != null && contentRange.contains("/")) {
                var totalStr = contentRange.substring(contentRange.indexOf('/') + 1).trim();
                if (!"*".equals(totalStr)) {
                    try {
                        mLength = Long.parseLong(totalStr);
                        if (log.isTraceEnabled()) log.trace("getInputStream: got total length {} from Content-Range: {}", mLength, contentRange);
                    } catch (NumberFormatException e) {
                        log.warn("getInputStream: failed to parse Content-Range total: {}", contentRange);
                    }
                }
            }

            // Fall back to Content-Length if Content-Range was not available
            if (mLength < 0) {
                var length = resp.header("Content-Length");
                if (length != null) {
                    try {
                        mLength = Long.parseLong(length);
                        if (log.isTraceEnabled()) log.trace("getInputStream: got length {} from Content-Length", mLength);
                    } catch (NumberFormatException e) {
                        log.warn("getInputStream: failed to parse Content-Length: {}", length);
                    }
                }
            }

            return TransportReadObserver.observe("webdavs".equalsIgnoreCase(mUri.getScheme()) ? TransportReadObserver.Protocol.WEBDAVS : TransportReadObserver.Protocol.WEBDAV, OwnedStreams.cancellableInput(body.byteStream(), resp::close, call::cancel));
        } catch (Exception e) {
            resp.close();
            throw e;
        }
    }

    static boolean validateExactContentRangeStart(String contentRange, long expectedStart) {
        // Format: "bytes <start>-<end>/<total>"
        try {
            if (!contentRange.startsWith("bytes ")) return false;
            String rangePart = contentRange.substring(6).trim();
            int dashIdx = rangePart.indexOf('-');
            if (dashIdx == -1) return false;
            long actualStart = Long.parseLong(rangePart.substring(0, dashIdx).trim());
            return actualStart == expectedStart;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public long length() throws Exception {
        return mLength;
    }

    @Override
    public boolean touchFile() {
        return false;
    }

    @Override
    public boolean mkdir() {
        try {
            var u = WebdavFile2.uriToHttp(mUri);
            mSardine.createDirectory(u.toString());
            return true;
        } catch (IOException e) {
            caughtException(e, "WebdavFileEditor:mkdir", "IOException in mkdir " + mUri);
        }
        return false;
    }

    /** This one file. The protocol takes a folder with all that is in it, so the server is asked first what this is. */
    @Override
    public boolean delete() throws Exception {
        alreadyAbsent=false;
        var u = WebdavFile2.uriToHttp(mUri);
        boolean there = false;
        try {
            if (WebdavFile2.fromUri(mUri).isDirectory()) {
                log.warn("WebDAV delete: a folder, so it stays");
                return false;
            }
            there = true;
            mSardine.delete(u.toString());log.info("WebDAV delete: outcome=deleted");
        }
        catch (com.thegrizzlylabs.sardineandroid.impl.SardineException failure) {
            // DELETE is idempotent only for authoritative absence. Propagate every other failure.
            log.info("WebDAV delete: http_status={}",failure.getStatusCode());
            if (failure.getStatusCode() != 404) throw failure;
            // When the line drops before the answer, the order is sent again by itself: "no such file" for one that
            // had just been there means that it has been deleted, unless the server still shows it
            if (there && stillThere()) return false;
            alreadyAbsent = !there;
            log.info("WebDAV delete: not there (HTTP 404), before={}", there);
        } catch (java.io.IOException failure) {
            log.info("WebDAV delete: error_class={}",failure.getClass().getSimpleName());throw failure;
        }
        return true;
    }

    private boolean stillThere() {
        try {
            WebdavFile2.fromUri(mUri);
            return true;
        } catch (Exception gone) {
            return false;
        }
    }

    @Override
    public boolean move(Uri uri) {
        var origin = WebdavFile2.uriToHttp(mUri);
        try {
            if (origin != null) {
                var destination = WebdavFile2.uriToHttp(uri);
                if (destination != null) {
                    mSardine.move(origin.toString(), destination.toString());
                    return true;
                }
            }
        } catch (IOException e) {
            caughtException(e, "WebdavFileEditor:rename", "IOException in move " + mUri + " into " + uri);
        }
        return false;
    }

    @Override
    public boolean rename(String newName) {
        return move(FileUtils.buildChildUri(FileUtils.getParentUrl(mUri), newName));
    }

    @Override
    public boolean exists() {
        try {
            var u = WebdavFile2.uriToHttp(mUri);
            boolean doesItExist;
            if (u != null) {
                doesItExist = mSardine.exists(u.toString());
                if (log.isTraceEnabled()) {
                    if (doesItExist) log.trace("exists: {} exists", mUri);
                    else if (log.isTraceEnabled()) log.trace("exists: {} does not exist", mUri);
                }
                return doesItExist;
            } else {
                log.warn("exists: uriToHttp returned null!");
            }
        } catch (IOException e) {
            caughtException(e, "WebdavFileEditor:exists", "IOException in exists for " + mUri);
        }
        return false;
    }

    @Override
    public OutputStream getOutputStream() throws IOException {
        Context context = WebdavUtils.getContext();
        File cacheDir = context != null ? context.getCacheDir() : null;
        File tempFile = File.createTempFile("webdav_upload_", ".tmp", cacheDir);
        return new FileOutputStream(tempFile) {
            private boolean isClosed = false;

            @Override
            public void close() throws IOException {
                if (isClosed) return;
                isClosed = true;
                try {
                    super.close();
                    var u = WebdavFile2.uriToHttp(mUri);
                    mSardine.put(u.toString(), tempFile, "application/octet-stream");
                } finally {
                    if (tempFile.exists() && !tempFile.delete()) {
                        log.warn("getOutputStream: failed to delete temp upload file {}", tempFile.getAbsolutePath());
                    }
                }
            }
        };
    }
}
