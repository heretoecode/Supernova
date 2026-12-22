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

package com.archos.mediacenter.video.browser;

import static com.archos.filecorelibrary.FileUtils.isLocal;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.archos.filecorelibrary.AuthenticationException;
import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.filecorelibrary.FileUtilsQ;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.localstorage.LocalStorageFileEditor;
import com.archos.filecorelibrary.webdav.WebdavFileEditor;
import com.archos.mediacenter.filecoreextension.UriUtils;
import com.archos.mediacenter.filecoreextension.upnp2.MetaFileFactoryWithUpnp;
import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;
import com.archos.mediacenter.utils.videodb.XmlDb;
import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;
import com.archos.mediacenter.video.utils.VideoUtils;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.NetworkScanner;
import com.archos.mediaprovider.video.ProviderDiscoveryGate;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.NfoParser;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

/**
 * Created by vapillon on 21/05/15.
 */
public class Delete {
    private static final Logger log = LoggerFactory.getLogger(Delete.class);

    public static final int OP_SINGLE_FILE = 1;
    public static final int OP_MULTIPLE_FILES = 2;
    public static final int OP_FOLDER = 3;

    private static final int MAX_DEPTH = 3; //for folder delete : do not delete
    private static final int MIN_FILE_SIZE =
        300000000; //do not delete parent folder if currently deleted file is inferior to min file size
    private static final int MAX_FOLDER_SIZE =
        30000000; //do not delete parent folder if this folder is bigger than that

    private final Handler mHandler;
    private final DeleteListener mListener;
    private final Context mContext;

    private MetaFile2 currentVideoFileToDelete;
    private long currentVideoFileToDeleteSize;

    private int counter = 0;
    private Uri firstFailure; // only for video files not for associated files

    /**
     * D6 (0.158.8): why the last delete of a file failed, kept so the warning can say it in plain words and the
     * diagnostics record it. Before 0.158.8 every failure went to the log as "not_supplied".
     */
    private static final java.util.Map<String, String[]> FAILURES =
        java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<String, String[]>() {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<String, String[]> eldest) {
                return size() > 32;
            }
        });

    static final String REASON_PROVIDER = "provider_owned";
    static final String REASON_REFUSED = "server_refused";
    static final String REASON_SERVER = "server_error";
    static final String REASON_NETWORK = "network";
    static final String REASON_MISSING = "not_found";
    static final String REASON_UNKNOWN = "unknown";

    /** Files found already gone in this run (M2), so the page can say so instead of "deleted". */
    static final java.util.Set<String> ALREADY_GONE = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** True when this file was found already gone from its source and removed from the library (M2). */
    static final java.util.Set<String> CONNECTION_GONE =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** P4: whether this delete found the file's connection removed (the message names the connection, not a file). */
    public static boolean wasConnectionGone(Uri uri) {
        return uri != null && CONNECTION_GONE.contains(uri.toString());
    }

    static boolean connectionRemoved(Context context, Uri uri) {
        try {
            return com.archos.mediacenter.video.leanback.files.ConnectionGone.connectionGone(context, uri);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    /** P4's words: the copy's connection is gone, so it has left the library. */
    public static String connectionGoneMessage(Uri uri) {
        return "The connection to " + serverName(uri) + " was removed, so this copy can't be reached. "
            + "It's been removed from your library.";
    }

    public static boolean wasAlreadyGone(Uri uri) {
        return uri != null && ALREADY_GONE.contains(uri.toString());
    }

    /**
     * The lookup's answer means "no such file" (or there was no answer but no error either), never "couldn't reach
     * the server": a refused or lost connection keeps the file in the library.
     */
    public static boolean alreadyGone(Exception lookup) {
        if (lookup == null || lookup instanceof java.io.FileNotFoundException)
            return true;
        if (lookup instanceof SftpException)
            return ((SftpException) lookup).id == 2; // SSH_FX_NO_SUCH_FILE
        if (httpStatus(lookup) == 404 || httpStatus(lookup) == 410)
            return true;
        String message = String.valueOf(lookup.getMessage()).toLowerCase(Locale.ROOT);
        return message.contains("no such file") || message.contains("not found")
            || message.contains("object_name_not_found") || message.contains("object_path_not_found");
    }

    /** Takes a file that is no longer on its source out of the library (the file is already gone). */
    static void forget(Context context, Uri uri) {
        try {
            if (isLocal(uri)) {
                new LocalStorageFileEditor(uri, context).deleteFromDatabase(uri);
                return;
            }
            context.getContentResolver().delete(com.archos.mediaprovider.video.VideoStoreInternal.FILES_SCANNED,
                "_data=?", new String[] {uri.toString()});
        } catch (RuntimeException failed) {
            Diagnostics.error("delete_forget_failed", failed, "reason", "library_record_kept");
        }
    }

    /** D24: why the delete didn't happen, for paths that know it without an exception. Never overwrites a reason. */
    static final String REASON_SYSTEM_DECLINED = "android_permission_declined";
    static final String REASON_STILL_THERE = "file_still_there_after_delete";
    static final String REASON_SOURCE_SAID_NO = "source_answered_no";

    static void noteReason(Uri uri, String reason) {
        if (uri == null || FAILURES.containsKey(uri.toString()))
            return;
        recordFailure(uri, reason, -1, null);
    }

    /**
     * D24 (0.158.12 report: "delete_failed reason=unknown"): the reason recorded for this file. With no reason
     * recorded the event says which step reported the failure instead of "unknown".
     */
    static String failureReason(Uri uri, String step) {
        String[] failure = uri == null ? null : FAILURES.get(uri.toString());
        if (failure == null)
            return "not_recorded_at_" + step;
        if (REASON_UNKNOWN.equals(failure[0]) && !failure[2].isEmpty())
            return "unexpected_" + failure[2];
        return failure[0];
    }

    static void recordFailure(Uri uri, String reason, int httpStatus, Throwable failure) {
        if (uri == null)
            return;
        String failureClass = failure == null ? "" : failure.getClass().getSimpleName();
        FAILURES.put(uri.toString(), new String[] {reason, Integer.toString(httpStatus), failureClass});
    }

    /** Sorts a delete failure into one plain reason (D6), with the server's answer where it gave one. */
    static void recordFailure(Uri uri, Throwable failure) {
        int status = httpStatus(failure);
        if (status > 0) {
            boolean refused = status == 401 || status == 403 || status == 405 || status == 409 || status == 423;
            recordFailure(uri, refused ? REASON_REFUSED : REASON_SERVER, status, failure);
        } else if (failure instanceof IOException || failure instanceof JSchException) {
            recordFailure(uri, REASON_NETWORK, -1, failure);
        } else if (failure instanceof SftpException) {
            int id = ((SftpException) failure).id;
            recordFailure(uri, id == 3 ? REASON_REFUSED : REASON_SERVER, -1, failure);
        } else {
            recordFailure(uri, REASON_UNKNOWN, -1, failure);
        }
    }

    /** The server's HTTP answer carried by a WebDAV failure (Sardine's exception, read without linking to it). */
    static int httpStatus(Throwable failure) {
        if (failure == null)
            return -1;
        try {
            Object status = failure.getClass().getMethod("getStatusCode").invoke(failure);
            return status instanceof Integer ? (Integer) status : -1;
        } catch (ReflectiveOperationException | RuntimeException absent) {
            return -1;
        }
    }

    /** The delete warning's words for why this file could not be deleted (D6, RULES §7b). */
    public static String failureMessage(Uri uri) {
        String[] failure = uri == null ? null : FAILURES.get(uri.toString());
        return describe(
            uri, failure == null ? REASON_UNKNOWN : failure[0], failure == null ? -1 : Integer.parseInt(failure[1]));
    }

    static String describe(Uri uri, String reason, int httpStatus) {
        String server = serverName(uri);
        switch (reason) {
            case REASON_PROVIDER:
                return server + " looks after this file through your " + server
                    + " connection, so it can't be deleted from here. Delete it on " + server + ".";
            case REASON_REFUSED:
                if (httpStatus == 405)
                    return server + " doesn't allow deleting files over this connection.";
                return server + " didn't allow this file to be deleted.";
            case REASON_SERVER:
                return server + " couldn't delete this file" + (httpStatus > 0 ? " (error " + httpStatus + ")." : ".");
            case REASON_NETWORK:
                return "Couldn't reach " + server + " to delete this file. Check the connection and try again.";
            case REASON_MISSING:
                return "This file was already gone from " + server + ", so it's been removed from your library.";
            case REASON_SYSTEM_DECLINED:
                return "Android didn't give permission to delete this file.";
            case REASON_STILL_THERE:
                return "The file is still on " + server + " after deleting. Try again.";
            case REASON_SOURCE_SAID_NO:
                return server + " didn't delete this file.";
            default:
                return "Couldn't delete the file.";
        }
    }

    public static String serverName(Uri uri) {
        String host = uri == null ? null : uri.getHost();
        if (host == null || host.isEmpty())
            return "This device";
        String lower = host.toLowerCase(Locale.ROOT);
        if (lower.equals("put.io") || lower.endsWith(".put.io"))
            return "Put.io";
        return host;
    }

    public long getCurrentVideoFileToDeleteSize() {
        return currentVideoFileToDeleteSize;
    }

    public void setCurrentVideoFileToDeleteSize(long size) {
        this.currentVideoFileToDeleteSize = size;
    }

    public void completeSystemDelete(final List<Uri> uris, final boolean isSuccess, final int operationKind) {
        completeSystemDelete(uris, isSuccess, operationKind, currentVideoFileToDeleteSize);
    }

    public void completeSystemDelete(
        final List<Uri> uris, final boolean isSuccess, final int operationKind, final long deletedFileSize) {
        Diagnostics.event("delete_android_answer", "success", isSuccess, "files", uris == null ? 0 : uris.size(),
            "kind", operationKind);
        if (log.isDebugEnabled())
            log.debug("completeSystemDelete: isSuccess {}, kind {}, deletedFileSize {}, count {}", isSuccess,
                operationKind, deletedFileSize, uris == null ? 0 : uris.size());
        if (uris == null || uris.isEmpty()) {
            return;
        }
        if (deletedFileSize > 0) {
            this.currentVideoFileToDeleteSize = deletedFileSize;
        }
        // The system callback is a permission result, not proof that every file vanished.
        new Thread(() -> {
            for (Uri uri : uris) {
                boolean removed = isSuccess && (!isLocal(uri) || !new File(uri.getPath()).exists());
                if (operationKind == OP_FOLDER) {
                    if (removed)
                        deleteFolderOK(uri);
                    else
                        mHandler.post(() -> {
                            if (mListener != null)
                                mListener.onDeleteVideoFailed(uri);
                        });
                } else if (removed) {
                    if (isLocal(uri))
                        cleanupDeletedLocal(uri);
                    deleteOK(uri);
                } else {
                    noteReason(uri, isSuccess ? REASON_STILL_THERE : REASON_SYSTEM_DECLINED);
                    deleteNOK(uri);
                }
            }
        }, "Nova-delete-cleanup").start();
    }

    public void deleteOK(List<Uri> fileUris) { // flush backlog
        if (log.isDebugEnabled())
            log.debug("deleteOK: counter {}, count {}", counter, fileUris.size());
        for (Uri uri : fileUris)
            deleteOK(uri);
    }

    public synchronized void deleteOK(Uri fileUri) {
        Diagnostics.event("delete_done", "scheme", fileUri == null ? "" : fileUri.getScheme());
        counter--;
        if (log.isDebugEnabled())
            log.debug("deleteOK: {} counter {}", sourceKind(fileUri), counter);
        if (counter == 0) {
            if (firstFailure != null) {
                Uri failed = firstFailure;
                mHandler.post(() -> {
                    if (mListener != null)
                        mListener.onDeleteVideoFailed(failed);
                });
                return;
            }
            // sometimes we will want to delete parent folder, when empty or only filled with little files like subtitles or nfo
            // then, ask the user
            if (mListener != null) {
                new Thread(() -> {
                    if (isLocal(fileUri)) { // record if this is a directory being deleted for later
                        if (log.isDebugEnabled())
                            log.debug("deleteOK: locale file/folder trying to delete if directory");
                        LocalStorageFileEditor editor = new LocalStorageFileEditor(fileUri, mContext);
                        editor.deleteDir(fileUri);
                    }

                    if (isLocal(fileUri)
                        && !LocalStorageFileEditor.checkIfShouldNotTouchFolder(FileUtils.getParentUrl(fileUri))) {
                        long shouldIDelete =
                            getFolderSizeAndStopOnMax(FileUtils.getParentUrl(fileUri), MAX_FOLDER_SIZE, 0, 0);
                        if ((currentVideoFileToDeleteSize > MIN_FILE_SIZE || shouldIDelete == 0)
                            && MAX_FOLDER_SIZE > shouldIDelete && shouldIDelete >= 0) {
                            mHandler.post(() -> {
                                if (log.isDebugEnabled())
                                    log.debug(
                                        "deleteOK onVideoFileRemoved ask for folder removal {}", sourceKind(fileUri));
                                mListener.onVideoFileRemoved(fileUri, true, FileUtils.getParentUrl(fileUri));
                            });
                        } else {
                            mHandler.post(() -> {
                                if (log.isDebugEnabled())
                                    log.debug("deleteOK onVideoFileRemoved {}", sourceKind(fileUri));
                                mListener.onVideoFileRemoved(fileUri, false, null);
                            });
                        }
                    } else {
                        mHandler.post(() -> {
                            if (log.isDebugEnabled())
                                log.debug("deleteOK onVideoFileRemoved {}", sourceKind(fileUri));
                            mListener.onVideoFileRemoved(fileUri, false, null);
                        });
                    }
                    mHandler.post(() -> {
                        if (log.isDebugEnabled())
                            log.debug("deleteOK onDeleteSuccess {}", sourceKind(fileUri));
                        mListener.onDeleteSuccess();
                    });
                }).start();
            }
        }
    }

    public void deleteNOK(List<Uri> fileUris) { // flush backlog
        for (Uri uri : fileUris)
            deleteNOK(uri);
    }

    public synchronized void deleteNOK(Uri fileUri) {
        String[] failure = fileUri == null ? null : FAILURES.get(fileUri.toString());
        Diagnostics.event("delete_failed", "scheme", fileUri == null ? "" : fileUri.getScheme(), "reason",
            failureReason(fileUri, "delete"), "http_status", failure == null ? -1 : Integer.parseInt(failure[1]),
            "failure_class", failure == null || failure[2].isEmpty() ? "none" : failure[2]);
        if (firstFailure == null)
            firstFailure = fileUri;
        counter--;
        if (log.isDebugEnabled())
            log.debug("deleteNOK: {} counter {}", sourceKind(fileUri), counter);
        if (counter == 0) {
            if (mListener != null)
                mHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (log.isDebugEnabled())
                            log.debug("deleteNOK onDeleteVideoFailed {}", sourceKind(fileUri));
                        mListener.onDeleteVideoFailed(fileUri);
                    }
                });
        }
    }

    public void deleteFolderOK(Uri folderUri) {
        if (log.isDebugEnabled())
            log.debug("deleteFolderOK: {} counter {}", sourceKind(folderUri), counter);
        if (mListener != null)
            mHandler.post(() -> {
                if (log.isDebugEnabled())
                    log.debug("deleteFolder onFolderRemoved {}", sourceKind(folderUri));
                mListener.onFolderRemoved(folderUri);
            });
    }

    public void startMultipleDeleteProcess(final List<Uri> toDelete) { // Uri are only video files
        if (log.isDebugEnabled())
            log.debug("startMultipleDeleteProcess: {}", ((toDelete != null) ? toDelete.size() : 0));
        new Thread() {
            @Override
            public void run() {
                if (toDelete != null) {
                    synchronized (Delete.this) {
                        counter = toDelete.size();
                        firstFailure = null;
                    }
                    if (log.isDebugEnabled())
                        log.debug("startMultipleDeleteProcess: counter {}", counter);
                    Boolean allUrisLocal = true;
                    List<Uri> toDeleteLocal = new ArrayList<>();
                    for (Uri toDeleteUri : toDelete) {
                        final Uri fileUri = toDeleteUri;
                        if (!isLocal(fileUri)) {
                            allUrisLocal = false;
                            // delete file
                            deleteFileAndAssociatedFiles(mContext, fileUri);
                        } else {
                            toDeleteLocal.add(fileUri);
                        }
                    }
                    if (log.isDebugEnabled())
                        log.debug("startMultipleDeleteProcess: all uris are local {}", allUrisLocal);
                    // delete local files in a batch
                    deleteLocalFilesAndAssociatedFiles(mContext, toDeleteLocal);
                }
            }
        }.start();
    }

    public interface DeleteListener {
        void onVideoFileRemoved(Uri videoFile, boolean askForFolderRemoval, Uri folderToDelete);
        void onDeleteVideoFailed(Uri videoFile);
        void onFolderRemoved(Uri folder);
        /**
         * when full delete process has finished -> called immediately after
         * onVideoFileRemoved() on single file delete or at the end of list
         * delete when multiple files to delete
         *
         */
        void onDeleteSuccess();
    }

    private static String sourceKind(Uri uri) {
        String scheme = uri == null ? null : uri.getScheme();
        return scheme != null
                && Arrays
                       .asList("file", "content", "webdav", "webdavs", "smb", "smbj", "sshj", "sftp", "ftp", "ftps",
                           "http", "https", "upnp")
                       .contains(scheme.toLowerCase(Locale.ROOT))
            ? scheme.toLowerCase(Locale.ROOT)
            : "other";
    }
    private final ThreadLocal<Boolean> absentRemoteSource = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return false;
        }
    };
    private boolean sourceWasAbsent() {
        boolean absent = Boolean.TRUE.equals(absentRemoteSource.get());
        absentRemoteSource.remove();
        return absent;
    }
    public Delete(DeleteListener listener, Context context) {
        mHandler = new Handler(Looper.getMainLooper());
        mListener = listener;
        mContext = context != null ? context.getApplicationContext() : null;
    }

    public void deleteAssociatedNfoFiles(final Uri fileUri) { //when deleting a description, also delete Nfo
        if (log.isDebugEnabled())
            log.debug("deleteAssociatedNfoFiles: {}", sourceKind(fileUri));
        new Thread() {
            @Override
            public void run() {
                if (!UriUtils.isImplementedByFileCore(fileUri)
                    || "upnp".equals(fileUri.getScheme())) //we can't delete files on upnp
                    return;
                if (ProviderDiscoveryGate.protects(mContext, fileUri))
                    return;
                List<Uri> toDelete = getAssociatedFiles(fileUri);
                if (toDelete != null) {
                    if (log.isDebugEnabled())
                        log.debug("deleteAssociatedNfoFiles: counter {}", counter);
                    for (Uri uri : toDelete) {
                        try {
                            synchronized (ProviderDiscoveryGate.LOCK) {
                                if (!ProviderDiscoveryGate.protects(mContext, uri))
                                    FileEditorFactory.getFileEditorForUrl(uri, mContext).delete();
                            }
                        } catch (Exception e) {
                            log.error("deleteAssociatedNfoFiles: error_class={}", e.getClass().getSimpleName());
                        }
                    }
                }
            }
        }.start();
    }

    public void startDeleteProcess(final Uri fileUri) {
        // Each delete step is logged (0.157 plan item 26); only the kind of source, never the path.
        Diagnostics.event("delete_started", "scheme", fileUri == null ? "" : fileUri.getScheme());
        if (log.isDebugEnabled())
            log.debug("startDeleteProcess: {}", sourceKind(fileUri));
        synchronized (this) {
            counter = 1;
            firstFailure = null;
        } // one fileUri
        new Thread() {
            @Override
            public void run() {
                currentVideoFileToDeleteSize = 0;
                // P4 (owner, 27 Nov): a copy whose connection was removed can't be reached, and never will be; Delete
                // takes it out of the library and says so, rather than "Couldn't delete the file".
                if (connectionRemoved(mContext, fileUri)) {
                    forget(mContext, fileUri);
                    ALREADY_GONE.add(fileUri.toString());
                    CONNECTION_GONE.add(fileUri.toString());
                    Diagnostics.event(
                        "delete_already_gone", "scheme", fileUri.getScheme(), "reason", "connection_removed");
                    deleteOK(fileUri);
                    return;
                }
                //retieve video size
                MetaFile2 currentVideoFileToDelete = null;
                Exception lookup = null;
                try {
                    currentVideoFileToDelete = MetaFileFactoryWithUpnp.getMetaFileForUrl(fileUri);
                } catch (Exception e) {
                    lookup = e;
                }
                boolean webdav =
                    "webdav".equalsIgnoreCase(fileUri.getScheme()) || "webdavs".equalsIgnoreCase(fileUri.getScheme());
                if (currentVideoFileToDelete == null && !webdav) {
                    // M2 (owner, 26 Nov): a file already gone from its source is a delete that succeeded: it
                    // leaves the library and the warning says so. An unreachable server is still a failure.
                    if (alreadyGone(lookup)) {
                        forget(mContext, fileUri);
                        ALREADY_GONE.add(fileUri.toString());
                        Diagnostics.event("delete_already_gone", "scheme", fileUri.getScheme(), "reason",
                            lookup == null ? "no_such_file" : lookup.getClass().getSimpleName());
                        deleteOK(fileUri);
                        return;
                    }
                    recordFailure(fileUri, lookup);
                    deleteNOK(fileUri);
                    return;
                }
                currentVideoFileToDeleteSize = currentVideoFileToDelete == null ? 0 : currentVideoFileToDelete.length();
                // async now
                deleteFileAndAssociatedFiles(mContext, fileUri);
            }
        }.start();
    }

    public void deleteFileAndAssociatedFiles(Context context, Uri fileUri) {
        if (!("upnp".equals(fileUri.getScheme())
                || "http".equals(fileUri.getScheme()))) { // no delete with upnp or http
            if (log.isDebugEnabled())
                log.debug("deleteFileAndAssociatedFiles: {}", sourceKind(fileUri));
            new Thread() {
                @Override
                public void run() {
                    Boolean isDeleteOK;
                    // TODO if directory do not get associate files....
                    // Get list of all files (video and associated)
                    List<Uri> associatedFiles = getAssociatedFiles(fileUri);
                    // Do not forget to add the video file!
                    List<Uri> allFiles = new ArrayList<>(associatedFiles.size() + 1);
                    allFiles.add(fileUri);
                    allFiles.addAll(associatedFiles);
                    if (log.isDebugEnabled())
                        log.debug("deleteFileAndAssociatedFiles: counter {}", counter);
                    // Delete found associated files
                    for (Uri uri : allFiles) {
                        try {
                            isDeleteOK = deletePhysicalFile(context, uri);
                            if (uri.equals(fileUri)) {
                                // null means Android's permission UI owns completion; do not
                                // delete sidecars or announce success before its result arrives.
                                if (isDeleteOK == null)
                                    return;
                                if (!isDeleteOK) {
                                    noteReason(fileUri, REASON_SOURCE_SAID_NO);
                                    deleteNOK(fileUri);
                                    return;
                                }
                                // Confirmed missing media only removes its own library record.
                                // Never turn stale-entry cleanup into deletion of surviving sidecars.
                                if (sourceWasAbsent()) {
                                    deleteOK(fileUri);
                                    return;
                                }
                            }
                            if (log.isDebugEnabled())
                                log.debug("deleteFileAndAssociatedFiles: delete achieved {}, counter {}",
                                    sourceKind(uri), counter);
                        } catch (Exception e) {
                            log.error(
                                "deleteFileAndAssociatedFiles: failed to delete source {}, counter {}, error_class={}",
                                sourceKind(uri), counter, e.getClass().getSimpleName());
                            if (uri == fileUri) // D6: keep the real reason for the warning and diagnostics
                                recordFailure(fileUri, e);
                            if (uri == fileUri) { // if failure is on main file
                                deleteNOK(fileUri);
                                log.error(
                                    "deleteFileAndAssociatedFiles: failed to delete main source {}, counter {}, error_class={}",
                                    sourceKind(uri), counter, e.getClass().getSimpleName());
                                return;
                            }
                        }
                    }
                    deleteOK(fileUri);
                    //delete subs
                    if (!FileUtils.isSlowRemote(fileUri)) {
                        SubtitleManager.deleteAssociatedSubs(fileUri, context);
                        XmlDb.deleteAssociatedResumeDatabase(fileUri);
                    }
                }
            }.start();
        }
    }

    /** Preserve the native FileCore/Android permission flow, but commit library removal
     * only after the physical delete succeeds. FileCore's remote null return means
     * success; its local null return means a pending system permission request. */
    private Boolean deletePhysicalFile(Context context, Uri uri) throws Exception {
        synchronized (ProviderDiscoveryGate.LOCK) {
            if (ProviderDiscoveryGate.protects(context, uri)) {
                // D6: a folder another connection owns is not deleted over WebDAV; say so plainly.
                recordFailure(uri, REASON_PROVIDER, -1, null);
                return false;
            }
            absentRemoteSource.set(false);
            FileEditor editor = FileEditorFactory.getFileEditorForUrl(uri, context);
            Boolean result = editor.delete();
            if (editor instanceof WebdavFileEditor)
                absentRemoteSource.set(((WebdavFileEditor) editor).wasAlreadyAbsent());
            if (editor instanceof LocalStorageFileEditor) {
                if (result == null)
                    return null;
                if (!result || new File(uri.getPath()).exists())
                    return false;
                ((LocalStorageFileEditor) editor).deleteFromDatabase(uri);
                notifyLocalDeleted(uri);
            } else {
                if (Boolean.FALSE.equals(result)) {
                    recordFailure(uri, REASON_REFUSED, -1, null);
                    return false;
                }
                NetworkScanner.removeVideos(context, uri);
            }
            return true;
        }
    }

    private void notifyLocalDeleted(Uri uri) {
        @SuppressWarnings("deprecation")
        Intent scan = new Intent(
            Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.parse(VideoUtils.getMediaLibCompatibleFilepathFromUri(uri)));
        scan.setPackage(mContext.getPackageName());
        mContext.sendBroadcast(scan);
    }

    private void cleanupDeletedLocal(Uri uri) {
        if (new File(uri.getPath()).exists())
            return;
        notifyLocalDeleted(uri);
        for (Uri associated : getAssociatedFiles(uri)) {
            try {
                deletePhysicalFile(mContext, associated);
            } catch (Exception unavailable) {
                log.debug(
                    "Optional sidecar cleanup unavailable: error_class={}", unavailable.getClass().getSimpleName());
            }
        }
        SubtitleManager.deleteAssociatedSubs(uri, mContext);
        XmlDb.deleteAssociatedResumeDatabase(uri);
    }

    public void deleteLocalFilesAndAssociatedFiles(Context context, List<Uri> fileUris) {
        new Thread(() -> {
            List<Uri> contentUris = new ArrayList<>();
            List<Uri> deferredFiles = new ArrayList<>();
            for (Uri uri : fileUris) {
                Uri content = Build.VERSION.SDK_INT > 29 ? FileUtilsQ.getContentUri(uri) : null;
                if (content != null) {
                    contentUris.add(content);
                    deferredFiles.add(uri);
                    continue;
                }
                try {
                    Boolean result = deletePhysicalFile(context, uri);
                    if (Boolean.TRUE.equals(result)) {
                        cleanupDeletedLocal(uri);
                        deleteOK(uri);
                    } else if (Boolean.FALSE.equals(result)) {
                        noteReason(uri, REASON_SOURCE_SAID_NO);
                        deleteNOK(uri);
                    }
                } catch (Exception failure) {
                    recordFailure(uri, failure);
                    deleteNOK(uri);
                }
            }
            if (!contentUris.isEmpty()) {
                try {
                    Boolean result = FileUtilsQ.deleteAll(FileUtilsQ.getDeleteLauncher(), contentUris);
                    if (result == null)
                        return; // system result calls completeSystemDelete
                    for (Uri uri : deferredFiles) {
                        if (result && !new File(uri.getPath()).exists()) {
                            cleanupDeletedLocal(uri);
                            deleteOK(uri);
                        } else {
                            noteReason(uri, result ? REASON_STILL_THERE : REASON_SYSTEM_DECLINED);
                            deleteNOK(uri);
                        }
                    }
                } catch (Exception failure) {
                    for (Uri uri : deferredFiles)
                        recordFailure(uri, failure);
                    deleteNOK(deferredFiles);
                }
            }
        }, "Nova-delete-local").start();
    }

    public void deleteFolder(final Uri uri) {
        if (log.isDebugEnabled())
            log.debug("deleteFolder: {}", sourceKind(uri));
        new Thread() {
            @Override
            public void run() {
                try {
                    synchronized (ProviderDiscoveryGate.LOCK) {
                        if (ProviderDiscoveryGate.protects(mContext, uri))
                            throw new IOException("Use the provider API to manage this folder");
                        FileEditor editor = FileEditorFactory.getFileEditorForUrl(uri, mContext);
                        Boolean result = editor.delete();
                        if (result == null && editor instanceof LocalStorageFileEditor)
                            return;
                        if (Boolean.FALSE.equals(result))
                            throw new IOException("Folder deletion failed");
                        deleteFolderOK(uri);
                    }
                } catch (Exception e) {
                    mHandler.post(() -> {
                        if (mListener != null)
                            mListener.onDeleteVideoFailed(uri);
                    });
                }
            }
        }.start();
    }

    private static long getFolderSizeAndStopOnMax(Uri toList, long maxSize, long currentSize, int currentDepth) {
        if (currentDepth >= MAX_DEPTH)
            return -1;
        if (currentSize < maxSize && toList != null) {
            RawLister lister = RawListerFactoryWithUpnp.getRawListerForUrl(toList);
            try {
                List<MetaFile2> metaFiles = lister.getFileList();
                if (metaFiles != null) {
                    for (MetaFile2 metaFile : metaFiles) {
                        long foundSize = 0;
                        if (metaFile.isDirectory())
                            foundSize =
                                getFolderSizeAndStopOnMax(metaFile.getUri(), maxSize, currentSize, currentDepth++);
                        else
                            foundSize = metaFile.length();
                        if (foundSize
                            == -1) // if foundSize==-1 (error) return error -> an error occured in size retrieval
                            return -1;
                        currentSize += foundSize;
                    }
                } else
                    return -1;
                if (currentSize >= maxSize)
                    return currentSize;
            } catch (IOException e) {
                currentSize = -1;
            } catch (SftpException e) {
                currentSize = -1;
            } catch (JSchException e) {
                currentSize = -1;
            } catch (AuthenticationException e) {
                currentSize = -1;
            }
        }

        return currentSize;
    }

    /**
     * Get all the files that are in the same directory and starting with the same name
     * @param fileUri
     * @return
     */
    private static List<Uri> getAssociatedFiles(Uri fileUri) {
        // TODO if fileUri is a folder do not provide associatedFiles?
        List<Uri> result = new LinkedList<>();

        final Uri parentUri = FileUtils.getParentUrl(fileUri);
        if (parentUri == null) {
            return result;
        }

        final String filenameWithoutExtension = FileUtils.getFileNameWithoutExtension(fileUri);
        if (filenameWithoutExtension == null || filenameWithoutExtension.isEmpty()) {
            return result;
        }
        final String[] extensionsToClean = new String[] {"-fanart.archos.jpg", "-poster.archos.jpg", ".archos.nfo"};

        for (String extension : extensionsToClean) {
            // relocate uri for local files to writeable location to comply with API30
            Uri uri = FileUtils.relocateNfoAppPublicDirForNfoJpgFiles(
                Uri.parse(parentUri.toString() + filenameWithoutExtension + extension));
            if (uri != null) { // is it possible?
                result.add(uri);
            }
        }
        // R19: plain database reads, never screen loaders, on this worker thread.
        Context app = ArchosUtils.getGlobalContext();

        //check if episode of a TV SHOW
        if ("file".equals(fileUri.getScheme()))
            fileUri = Uri.parse(fileUri.getPath());
        Cursor cursor = LibraryRows.file(fileUri.toString()).read(app);

        if (cursor != null && cursor.getCount() > 0) {
            cursor.moveToFirst();
            VideoCursorMapper videoCursorMapper = new VideoCursorMapper();
            videoCursorMapper.bindColumns(cursor);
            Video video = (Video) videoCursorMapper.bind(cursor);

            if (video != null && video instanceof Episode) {
                EpisodeTags tags = (EpisodeTags) video.getFullScraperTags(ArchosUtils.getGlobalContext());
                if (tags != null) {
                    boolean shouldDeleteSeasonExportedFiles =
                        nothingElse(app, tags.getShowId(), tags.getSeason(), fileUri);
                    if (shouldDeleteSeasonExportedFiles) {
                        //add nfo/jpg files to delete

                        boolean shouldDeleteShowExportedFiles = nothingElse(app, tags.getShowId(), -1, fileUri);
                        //add season poster file
                        String formatedName =
                            parentUri + NfoParser.getCustomSeasonPosterName(tags.getShowTitle(), tags.getSeason());
                        if (formatedName != null)
                            result.add(Uri.parse(formatedName));

                        if (shouldDeleteShowExportedFiles) {
                            //add show files
                            formatedName = NfoParser.getCustomShowNfoName(tags.getShowTitle());
                            if (formatedName != null)
                                result.add(Uri.parse(parentUri + formatedName));
                            formatedName = NfoParser.getCustomShowPosterName(tags.getShowTitle());
                            if (formatedName != null)
                                result.add(Uri.parse(parentUri + formatedName));
                            formatedName = NfoParser.getCustomShowBackdropName(tags.getShowTitle());
                            if (formatedName != null)
                                result.add(Uri.parse(parentUri + formatedName));
                        }
                    }
                }
            }
        }

        if (cursor != null)
            cursor.close();

        return result;
    }

    /**
     * Whether this file is the last of its season (or of its show, -1), counting hidden and watched episodes. When the
     * library can't answer, something may be left, so nothing shared is deleted.
     */
    private static boolean nothingElse(Context app, long show, int season, Uri file) {
        try (Cursor files = LibraryRows.everyFile(show, season).read(app)) {
            if (files == null) {
                return false;
            }
            int path = files.getColumnIndexOrThrow(VideoStore.MediaColumns.DATA);
            while (files.moveToNext()) {
                String other = files.getString(path);
                if (other != null && !Uri.parse(other).equals(file)) {
                    return false;
                }
            }
            return true;
        }
    }
}
