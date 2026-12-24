package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.FileUtilsQ;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowEnvironment;

/** Files of this device in a test that deletes them: Android's own list of media is there, and empty. */
public final class DeviceFiles
{
    /** As on the Shield once Supernova was given access to all files. */
    @Implements(Environment.class)
    public static class EveryFile extends ShadowEnvironment
    {
        @Implementation protected static boolean isExternalStorageManager()
        {
            return true;
        }
    }

    /** Without that access. */
    @Implements(Environment.class)
    public static class OwnFilesOnly extends ShadowEnvironment
    {
        @Implementation protected static boolean isExternalStorageManager()
        {
            return false;
        }
    }

    public static final class NoMedia extends ContentProvider
    {
        @Override public boolean onCreate()
        {
            return true;
        }

        @Override public Cursor query(Uri uri, String[] columns, String where, String[] values, String order)
        {
            return null;
        }

        @Override public String getType(Uri uri)
        {
            return null;
        }

        @Override public Uri insert(Uri uri, ContentValues values)
        {
            return null;
        }

        @Override public int delete(Uri uri, String where, String[] values)
        {
            return 0;
        }

        @Override public int update(Uri uri, ContentValues change, String where, String[] values)
        {
            return 0;
        }
    }

    private DeviceFiles()
    {
    }

    public static void ready()
    {
        Application app = RuntimeEnvironment.getApplication();
        Robolectric.setupContentProvider(NoMedia.class, "media");
        ArchosUtils.setGlobalContext(app);
        FileUtilsQ.getInstance(app);
    }
}
