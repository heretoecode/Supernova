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

package com.archos.filecorelibrary.localstorage;

import static com.archos.filecorelibrary.FileUtils.canManageExternalStorage;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.OsConstants;

import com.archos.filecorelibrary.ExtStorageManager;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.TransportOperationTrace;
import com.archos.environment.ArchosUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.channels.Channels;
import java.util.Arrays;


public class LocalStorageFileEditor extends FileEditor {
    private final Context mContext;

    private static final Logger log = LoggerFactory.getLogger(LocalStorageFileEditor.class);

    private static final String PICTURES_PATH = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).getPath();
    private static final String USBHOST_PTP_PATH = ExtStorageManager.getExternalStorageUsbHostPtpDirectory().getPath();
    private static final String VIDEO_PATH = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).getPath();
    private static final String MUSIC_PATH = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).getPath();
    private static final String DCIM_PATH = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM).getPath();
    private static final File STORAGE = Environment.getExternalStorageDirectory();

    /**
     * These directories cannot be deleted, renamed, moved, ...
     */
    public static final String[] DO_NOT_TOUCH = {
        DCIM_PATH,(new File(STORAGE, "Android")).getPath(), MUSIC_PATH, PICTURES_PATH, VIDEO_PATH, USBHOST_PTP_PATH
    };

    public LocalStorageFileEditor(Uri uri, Context context) {
        super(FileUtils.wholeAddress(uri));
        mContext = context;
    }

    public InputStream getInputStream() throws FileNotFoundException {
        try (TransportOperationTrace read = TransportOperationTrace.drive(mUri)) {
            try {
                return read.observe(new FileInputStream(new File(mUri.getPath())));
            }
            catch (FileNotFoundException unopened) {
                notOpened(read, unopened);
                throw unopened;
            }
        }
    }

    /** A file that isn't there is an everyday answer; anything else is the drive's fault (0.160.4 item 5). */
    private static void notOpened(TransportOperationTrace read, FileNotFoundException unopened) {
        Throwable cause = unopened.getCause();
        if (cause instanceof ErrnoException && ((ErrnoException) cause).errno == OsConstants.EIO)
            read.failed(unopened);
        else
            read.missing();
    }

    // Our FileEditor API throw an exception when the delete fails.
    // Since the java.File API does not do it (returns false instead) we're using this home-made exception instead
    public static class DeleteFailException extends Exception {}

    public static boolean checkIfShouldNotTouchFolder(Uri uri) {
        String path = uri.getPath();
        if (path == null) {
            return false;
        }
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return Arrays.asList(DO_NOT_TOUCH).contains(path);
    }

    @Override
    public InputStream getInputStream(long from) throws Exception {
        try (TransportOperationTrace read = TransportOperationTrace.drive(mUri)) {
            RandomAccessFile raf;
            try {
                raf = new RandomAccessFile(new File(mUri.getPath()), "r");
            }
            catch (FileNotFoundException unopened) {
                notOpened(read, unopened);
                throw unopened;
            }
            try {
                raf.seek(from);
                return read.observe(Channels.newInputStream(raf.getChannel()));
            } catch (Throwable failure) {
                read.failed(failure);
                try { raf.close(); }
                catch (Throwable closeFailure) { failure.addSuppressed(closeFailure); }
                throw failure;
            }
        }
    }

    public OutputStream getOutputStream() throws IOException {
        OutputStream fos = null;
        try {
            fos = new FileOutputStream(new File(mUri.getPath()));
        }
        catch (FileNotFoundException e) {
            // when permission error, try externalsdfilewriter (legacy write access only, see ExternalSDFileWriter)
            if (mContext != null && canManageExternalStorage()) {
                ExternalSDFileWriter external = new ExternalSDFileWriter(mContext.getContentResolver(), new File(mUri.getPath()));
                fos = external.write();
            }
            else {
                log.error("getOutputStream: caught FileNotFoundException for {}", mUri);
                throw e;
            }
        }
        return fos;
    }

    @Override
    public boolean touchFile() {
        try {
            boolean create = new File(mUri.getPath()).createNewFile();
            if (create && mContext != null) {
                scanFile(mUri, false);
            }
            return create;
        } catch (IOException e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation") // ACTION_MEDIA_SCANNER_SCAN_FILE used as internal IPC (setPackage targets Nova's own receiver only)
    private void scanFile(Uri toIndex, boolean isAddingDirectory) {
        if (isAddingDirectory && canManageExternalStorage()) {
            ExternalSDFileWriter external = new ExternalSDFileWriter(mContext.getContentResolver(), new File(toIndex.getPath()));
            external.addFolderToDB();
            return;
        }
        if (toIndex.getScheme() == null) {
            toIndex = Uri.parse("file://" + toIndex.toString());
        }
        Intent scanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
        scanIntent.setPackage(ArchosUtils.getGlobalContext().getPackageName());
        scanIntent.setData(toIndex);
        mContext.sendBroadcast(scanIntent);
    }

    @Override
    public boolean mkdir() {
        if (!new File(mUri.getPath()).mkdir()) {
            //when permission error, try externalsdfilewriter (legacy write access only, see ExternalSDFileWriter)
            if (mContext != null && canManageExternalStorage()) {
                ExternalSDFileWriter external = new ExternalSDFileWriter(mContext.getContentResolver(), new File(mUri.getPath()));
                return external.mkdir();
            }
        }
        else if (mContext != null) {
            scanFile(mUri, true);
            return true;
        }
        return false;
    }

    /** This one file: a folder is refused. */
    @Override
    public boolean delete() throws Exception {
        File file = new File(mUri.getPath());
        if (file.isDirectory()) {
            log.warn("delete: {} is a folder: it stays", mUri);
            throw new DeleteFailException();
        }
        if (!file.delete() && file.exists() && !deletedByAndroid(file))
            throw new DeleteFailException();
        try {
            deleteFromDatabase(file);
        } catch (RuntimeException e) {
            log.warn("delete: Android's media library still names {}", mUri, e);
        }
        return true;
    }

    /** Before Android 11, a file on a card an app may not write to could still go through Android's media library. */
    private boolean deletedByAndroid(File file) {
        if (mContext == null || Build.VERSION.SDK_INT > 29)
            return false;
        try {
            return new ExternalSDFileWriter(mContext.getContentResolver(), file).delete();
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public boolean deletesEmptyFolders() {
        return true;
    }

    /** Java's own call for it refuses a folder that holds anything, hidden files included. */
    @Override
    public boolean deleteEmptyFolder() {
        File folder = new File(mUri.getPath());
        return folder.isDirectory() && !checkIfShouldNotTouchFolder(mUri) && folder.delete();
    }

    public void deleteFromDatabase(File file) {
        deleteFromDatabase(file.getAbsolutePath());
    }

    public void deleteFromDatabase(Uri uri) {
        deleteFromDatabase(uri.getPath());
    }

    private void deleteFromDatabase(String path) {
        if (log.isDebugEnabled()) log.debug("deleteFromDatabase: {}", path);
        if (mContext != null) {
            Uri extUri = MediaStore.Files.getContentUri("external");
            String where = MediaStore.MediaColumns.DATA + "=?";
            String[] selectionArgs = { path };
            if (log.isDebugEnabled()) log.debug("deleteFromDatabase: where {}, selectionArgs {}", where, Arrays.toString(selectionArgs));
            mContext.getContentResolver().delete(extUri, where, selectionArgs);
        }
    }

    @Override
    public boolean rename(String newName) {
        if (checkIfShouldNotTouchFolder(mUri)) {
            // when some folders are protected
            return false;
        }
        File newFile = new File(new File(mUri.getPath()).getParentFile(), newName);
        boolean success = new File(mUri.getPath()).renameTo(newFile);
        if (success) {
            deleteFromDatabase(new File(mUri.getPath()));
            scanFile(Uri.fromFile(newFile), newFile.isDirectory());
        }
        return success;
    }

    @Override
    public boolean move(Uri uri) {
        if (checkIfShouldNotTouchFolder(mUri)) {
            // when some folders are protected
            return false;
        }
        if (uri.getScheme().equals(mUri.getScheme())) {
           return new File(mUri.getPath()).renameTo(new File(uri.getPath()));
        }
        return false;
    }

    @Override
    public boolean exists() {
        String path = mUri.getPath();
        if (path == null) return false;
        File f = new File(path);
        if (f.exists()) return true;
        else return false;
    }

}
