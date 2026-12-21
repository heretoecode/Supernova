// Copyright 2026 Courville Software
// SPDX-License-Identifier: Apache-2.0
// Supernova 0.159.4: NOVA 37ba078's test, plus a test for NOVA 2825569 (no path in the warning).

package com.archos.filecorelibrary;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;

import androidx.test.core.app.ApplicationProvider;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;
import org.slf4j.LoggerFactory;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class FileUtilsGetRealUriTest {

    private static final String AUTHORITY = "tv-filemanager-test";

    private static final String PRIVATE_PATH = "Holiday Films/A Made-Up Title (2001).mkv";

    // NOVA 37ba078: a provider that is not exported throws SecurityException; the content:// URI is kept.
    @Test
    public void testDeniedProviderFallsBackToContentUri() {
        final boolean[] queried = { false };
        registerDenyingProvider(queried);
        Context context = ApplicationProvider.getApplicationContext();
        Uri denied = Uri.parse("content://" + AUTHORITY + "/video/1");

        Uri result = FileUtils.getRealUriFromVideoURI(context, denied);

        assertEquals(denied, result);
        assertTrue(queried[0]);
    }

    // NOVA 2825569: the warning names the authority and the exception type, never the path or the message.
    @Test
    public void testDeniedProviderWarningCarriesNoPath() {
        registerDenyingProvider(new boolean[] { false });
        Logger logger = (Logger) LoggerFactory.getLogger(FileUtils.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            Uri denied = Uri.parse("content://" + AUTHORITY + "/" + Uri.encode(PRIVATE_PATH));
            FileUtils.getRealUriFromVideoURI(ApplicationProvider.getApplicationContext(), denied);
        } finally {
            logger.detachAppender(appender);
        }
        boolean warned = false;
        for (ILoggingEvent event : appender.list) {
            String line = event.getFormattedMessage();
            if (!line.contains("getRealUriFromVideoURI"))
                continue;
            warned = true;
            assertTrue(line, line.contains(AUTHORITY));
            assertTrue(line, line.contains("SecurityException"));
            assertFalse(line, line.contains("Holiday"));
            assertFalse(line, line.contains("Made-Up"));
        }
        assertTrue("the denial is still logged", warned);
    }

    // A non-content URI is returned untouched, without consulting any provider.
    @Test
    public void testNonContentUriReturnedUnchanged() {
        Context context = ApplicationProvider.getApplicationContext();
        Uri fileUri = Uri.parse("file:///storage/emulated/0/Movies/movie.mkv");
        assertEquals(fileUri, FileUtils.getRealUriFromVideoURI(context, fileUri));
    }

    private static void registerDenyingProvider(boolean[] queried) {
        ContentProvider provider = new ContentProvider() {
            @Override public boolean onCreate() { return true; }
            @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String order) {
                queried[0] = true;
                throw new SecurityException("Permission Denial: opening provider for " + PRIVATE_PATH);
            }
            @Override public String getType(Uri uri) { return null; }
            @Override public Uri insert(Uri uri, ContentValues values) { return null; }
            @Override public int delete(Uri uri, String s, String[] a) { return 0; }
            @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
        };
        ProviderInfo info = new ProviderInfo();
        info.authority = AUTHORITY;
        provider.attachInfo(ApplicationProvider.getApplicationContext(), info);
        ShadowContentResolver.registerProviderInternal(AUTHORITY, provider);
    }
}
