package com.archos.mediacenter.video.leanback.homescreen;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Looper;

import com.archos.mediaprovider.video.VideoStore;

import org.robolectric.Robolectric;
import org.robolectric.Shadows;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** A library that takes as long to read as a test wants, as a very big one does on the Shield. */
public final class SlowLibrary extends ContentProvider
{
    private final CountDownLatch begun = new CountDownLatch(1);
    private final CountDownLatch done = new CountDownLatch(1);

    public static SlowLibrary install()
    {
        return Robolectric.buildContentProvider(SlowLibrary.class).create(VideoStore.AUTHORITY).get();
    }

    /** Returns once somebody is reading the library, with the main thread at work meanwhile. */
    public void waitUntilRead() throws InterruptedException
    {
        waitFor(() -> begun.getCount() == 0);
    }

    /** The read ends, with nothing found. */
    public void done()
    {
        done.countDown();
    }

    /** Time goes on meanwhile: a page that is about to be drawn holds the main thread's work back until it has been. */
    static void waitFor(BooleanSupplier there) throws InterruptedException
    {
        long until = System.currentTimeMillis() + 20_000;
        while (!there.getAsBoolean())
        {
            if (System.currentTimeMillis() > until)
            {
                throw new AssertionError("Waited in vain");
            }
            Thread.sleep(20);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
        }
    }

    @Override
    public boolean onCreate()
    {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] columns, String selection, String[] args, String order)
    {
        begun.countDown();
        try
        {
            done.await(60, TimeUnit.SECONDS);
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    @Override
    public String getType(Uri uri)
    {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values)
    {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] args)
    {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args)
    {
        return 0;
    }
}
