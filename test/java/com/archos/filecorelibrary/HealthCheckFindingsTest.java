// Copyright 2026 Supernova contributors
// SPDX-License-Identifier: Apache-2.0
package com.archos.filecorelibrary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.test.core.app.ApplicationProvider;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.contentstorage.DocumentUriBuilder;
import com.archos.filecorelibrary.samba.SambaSingleSetting;
import com.archos.filecorelibrary.sshj.SshjFile2;

import net.schmizz.sshj.sftp.FileAttributes;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/** 0.160.3: faults the code scanners found in the file library. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HealthCheckFindingsTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private Context context;

    @Before public void context() {
        context = ApplicationProvider.getApplicationContext();
        ArchosUtils.setGlobalContext(context);
    }

    @Test public void aCopyThatBreaksHalfWayLeavesNothingOpen() throws Exception {
        AtomicBoolean closed = new AtomicBoolean();
        FileEditor source = new BrokenSource(closed);
        File target = new File(folder.getRoot(), "copy.srt");
        assertThrows(IOException.class, () -> source.copyFileTo(Uri.fromFile(target), context));
        assertTrue("the source is still open", closed.get());
    }

    @Test public void anSftpEntryWithoutDetailsIsStillListed() {
        SshjFile2 entry = new SshjFile2((FileAttributes) null, Uri.parse("sshj://example.test/films/Harbour.mkv"));
        assertEquals("Harbour.mkv", entry.getName());
        assertTrue(entry.isFile());
        assertFalse(entry.isDirectory());
        assertEquals(0, entry.length());
    }

    @Test public void aWindowsShareUserNeedsNoDomain() {
        SambaSingleSetting setting = new SambaSingleSetting("example.test");
        setting.setUsername(null, "anna");
        assertEquals("anna", setting.getUsername());
        setting.setUsername("HOME", "anna");
        assertEquals("HOME/anna", setting.getUsername());
    }

    @Test public void askingADocumentsNameClosesTheAnswer() {
        Robolectric.setupContentProvider(Names.class, "names.test");
        assertEquals("Harbour.mkv", DocumentUriBuilder.getNameFromContentProvider(Uri.parse("content://names.test/1")));
        assertTrue("the answer is still open", Names.last.isClosed());
    }

    private static final class BrokenSource extends FileEditor {
        private final AtomicBoolean closed;

        BrokenSource(AtomicBoolean closed) {
            super(Uri.parse("file:///films/Harbour.srt"));
            this.closed = closed;
        }

        @Override public boolean touchFile() {
            return false;
        }

        @Override public boolean mkdir() {
            return false;
        }

        @Override public InputStream getInputStream() {
            return new InputStream() {
                @Override public int read() throws IOException {
                    throw new IOException("the connection dropped");
                }

                @Override public void close() {
                    closed.set(true);
                }
            };
        }

        @Override public InputStream getInputStream(long from) {
            return getInputStream();
        }

        @Override public OutputStream getOutputStream() {
            return null;
        }

        @Override public boolean exists() {
            return true;
        }
    }

    public static class Names extends ContentProvider {
        static MatrixCursor last;

        @Override public boolean onCreate() {
            return true;
        }

        @Override public Cursor query(Uri uri, String[] columns, String where, String[] values, String order) {
            last = new MatrixCursor(new String[] { OpenableColumns.DISPLAY_NAME });
            last.addRow(new Object[] { "Harbour.mkv" });
            return last;
        }

        @Override public String getType(Uri uri) {
            return null;
        }

        @Override public Uri insert(Uri uri, ContentValues values) {
            return null;
        }

        @Override public int delete(Uri uri, String where, String[] values) {
            return 0;
        }

        @Override public int update(Uri uri, ContentValues values, String where, String[] args) {
            return 0;
        }
    }
}
