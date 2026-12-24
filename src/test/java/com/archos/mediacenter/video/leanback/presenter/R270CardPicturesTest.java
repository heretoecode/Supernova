package com.archos.mediacenter.video.leanback.presenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import com.squareup.picasso.ArtworkExecutor;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.Request;
import com.squareup.picasso.RequestHandler;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import okio.Okio;

/**
 * R270 (19 Dec report): the screen's own thread spent 200 s looking for card-sized artwork copies. A card now only
 * names what it wants; the picture loader's threads touch the files, and take cards on screen before those ahead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R270CardPicturesTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    @After
    public void backToOriginals()
    {
        CardPosters.handled(false);
    }

    @Test
    public void theLoaderReadsTheOriginalOnceThenTheCardSizedCopy() throws Exception
    {
        File original = poster(1000, 1500);
        CardPosterRequestHandler handler = new CardPosterRequestHandler(context);
        Uri asked = CardPosters.request(Uri.fromFile(original), 280, 420);
        Request request = new Request.Builder(asked).build();
        assertTrue(handler.canHandleRequest(request));
        assertEquals("the original first", original.length(), bytes(handler.load(request, 0)));
        File copy = CardPosters.copyFile(context, Uri.fromFile(original), 280, 420);
        for (int i = 0; i < 2400 && !copy.isFile(); i++)
            Thread.sleep(25);
        assertTrue("the copy is made for next time", copy.isFile());
        assertEquals("then the copy", copy.length(), bytes(handler.load(request, 0)));
        // R434: a copy that is still asked for is never taken for one that nobody wants.
        long now = System.currentTimeMillis();
        assertTrue(copy.setLastModified(now - CardPosters.UNUSED_AFTER + 1000));
        assertEquals(copy.length(), bytes(handler.load(request, 0)));
        assertEquals(0, CardPosters.clearUnused(context, now + 60_000));
        assertTrue(copy.isFile());
    }

    @Test
    public void askingTouchesNoFile()
    {
        new CardPosterRequestHandler(context);
        Uri gone = Uri.fromFile(new File(context.getCacheDir(), "never there & odd #1.jpg"));
        Uri asked = CardPosters.request(gone, 280, 420);
        assertEquals("card-poster", asked.getScheme());
        assertEquals("the name survives whatever is in it", gone, CardPosters.original(asked));
        assertEquals("the same card asks the same way, so load-ahead fills its memory entry", asked,
                     CardPosters.request(gone, 280, 420));
        assertThrows("a missing file is the loader's answer, so the card can fetch it again",
                     FileNotFoundException.class, () -> new CardPosterRequestHandler(context)
                         .load(new Request.Builder(asked).build(), 0));
    }

    @Test
    public void onlyLocalArtworkIsAskedForByCopy()
    {
        new CardPosterRequestHandler(context);
        Uri online = Uri.parse("https://image.example/poster.jpg");
        assertSame(online, CardPosters.request(online, 280, 420));
        assertEquals(null, CardPosters.request(null, 280, 420));
        CardPosters.handled(false);
        Uri local = Uri.parse("file:///poster.jpg");
        assertSame("without the handler the original is asked for", local, CardPosters.request(local, 280, 420));
    }

    @Test
    public void aCardOnScreenGoesBeforeEverythingLoadedAhead() throws Exception
    {
        List<String> order = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch busy = new CountDownLatch(2);
        CountDownLatch next = new CountDownLatch(3);
        Semaphore go = new Semaphore(0);
        ArtworkExecutor executor = new ArtworkExecutor();
        Picasso loader = new Picasso.Builder(context).executor(executor)
            .addRequestHandler(new RequestHandler() {
                @Override
                public boolean canHandleRequest(Request request)
                {
                    return "test".equals(request.uri.getScheme());
                }

                @Override
                public Result load(Request request, int networkPolicy) throws IOException
                {
                    order.add(request.uri.getHost());
                    busy.countDown();
                    next.countDown();
                    try
                    {
                        go.tryAcquire(60, TimeUnit.SECONDS);
                    }
                    catch (InterruptedException stopped)
                    {
                        throw new IOException(stopped);
                    }
                    return new Result(Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888), Picasso.LoadedFrom.DISK);
                }
            }).build();
        try
        {
            for (int i = 0; i < 22; i++)
                loader.load(Uri.parse("test://ahead" + i)).priority(Picasso.Priority.LOW).fetch();
            assertTrue(busy.await(60, TimeUnit.SECONDS));
            // As a card's into(image) asks; a plain fetch() would count as loaded ahead.
            loader.load(Uri.parse("test://card")).priority(Picasso.Priority.NORMAL).fetch();
            for (int wait = 0; wait < 1200 && executor.getQueue().size() < 21; wait++)
                Thread.sleep(50);
            assertEquals("everything but the two being read is waiting", 21, executor.getQueue().size());
            // One of the two is let go, so one thread takes the next picture: with both, a busy machine can note
            // the card later than it was taken.
            go.release();
            assertTrue(next.await(60, TimeUnit.SECONDS));
            assertEquals("straight after the two already being read", "card", order.get(2));
        }
        finally
        {
            go.release(1000);
            loader.shutdown();
        }
    }

    /** Picasso asks for more or fewer threads as the network changes; the screen keeps its room to draw. */
    @Test
    public void picturesNeverTakeMoreThanTwoThreads()
    {
        ArtworkExecutor executor = new ArtworkExecutor();
        assertEquals(2, executor.getCorePoolSize());
        executor.setCorePoolSize(4);
        executor.setMaximumPoolSize(4);
        assertEquals(2, executor.getCorePoolSize());
        assertEquals(2, executor.getMaximumPoolSize());
        executor.shutdown();
    }

    private static long bytes(RequestHandler.Result result) throws IOException
    {
        return Okio.buffer(result.getSource()).readByteArray().length;
    }

    private File poster(int width, int height) throws IOException
    {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(0xff336699);
        File file = File.createTempFile("poster", ".jpg", context.getCacheDir());
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
        }
        return file;
    }
}
