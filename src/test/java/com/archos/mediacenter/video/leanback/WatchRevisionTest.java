package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import com.archos.mediaprovider.video.VideoStore;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowContentResolver;

/**
 * Brief H step 5, item 41 (NOVA 43e3d29): an older viewing never overwrites a newer watched status. Marking a film
 * watched or unwatched raises the file's watch revision; a viewing that began before that change is not written.
 */
@RunWith(RobolectricTestRunner.class)
public class WatchRevisionTest
{
    private static final long FILE = 42;
    private static final long REVISION_NOW = 2_000;

    @Before
    public void setUp()
    {
        ContentProvider provider = new ContentProvider() {
            @Override public boolean onCreate()
            {
                return true;
            }

            @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order)
            {
                MatrixCursor rows = new MatrixCursor(new String[] {VideoStore.Video.VideoColumns.WATCH_REVISION});
                if (args != null && Long.toString(FILE).equals(args[0]))
                    rows.addRow(new Object[] {REVISION_NOW});
                return rows;
            }

            @Override public String getType(Uri uri)
            {
                return null;
            }

            @Override public Uri insert(Uri uri, ContentValues values)
            {
                return null;
            }

            @Override public int update(Uri uri, ContentValues values, String selection, String[] args)
            {
                return 0;
            }

            @Override public int delete(Uri uri, String selection, String[] args)
            {
                return 0;
            }
        };
        ShadowContentResolver.registerProviderInternal(
            VideoStore.Video.Media.EXTERNAL_CONTENT_URI.getAuthority(), provider);
    }

    @Test
    public void aViewingFromBeforeAManualChangeIsNotWritten()
    {
        Context app = RuntimeEnvironment.getApplication();
        assertTrue("began before the change", ViewingHistory.superseded(app, FILE, REVISION_NOW - 1));
        assertFalse("began after it", ViewingHistory.superseded(app, FILE, REVISION_NOW));
        assertFalse("a file the library doesn't know", ViewingHistory.superseded(app, 7, 0));
        assertFalse("no library row at all", ViewingHistory.superseded(app, -1, 0));
    }
}
