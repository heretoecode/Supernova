package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Process;

import androidx.annotation.WorkerThread;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * R24 (0.158.22): a small card-sized copy of each library poster, exactly the card's pixels, kept beside the app's
 * files. The grid reads the copy, so a poster decodes in a few milliseconds instead of ~230 ms from the full-size
 * file. A copy is made in the background the first time a poster is shown or loaded ahead; until then the card reads
 * the original, as before.
 */
public final class CardPosters
{
    static final String FOLDER = "card-posters";
    static final String SCHEME = "card-poster";
    private static final ExecutorService MAKER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            work.run();
        }, "card-posters");
        thread.setDaemon(true);
        return thread;
    });
    private static final long ASKED_AGAIN_AFTER = 7L * 24 * 60 * 60 * 1000;
    static final long UNUSED_AFTER = 60L * 24 * 60 * 60 * 1000;
    private static final Set<String> QUEUED = Collections.synchronizedSet(new HashSet<>());
    private static volatile File folder;
    private static volatile boolean handled;

    private CardPosters()
    {
    }

    /**
     * R270 (0.159.5): what a card asks the picture loader for. No file is touched here, so the screen's own thread
     * never waits for storage: {@link CardPosterRequestHandler} looks for the copy on the loader's thread, reads it or
     * the original, and has the copy made. Artwork that isn't a local file is asked for as it is.
     */
    public static Uri request(Uri original, int width, int height)
    {
        if (!handled || original == null || width <= 0 || height <= 0 || !ArtworkRecovery.isLocalFile(original))
            return original;
        String path = original.getPath();
        if (path == null || path.contains("/" + FOLDER + "/"))
            return original;
        return new Uri.Builder().scheme(SCHEME).authority("copy").path(path)
            .appendQueryParameter("w", String.valueOf(width))
            .appendQueryParameter("h", String.valueOf(height))
            .build();
    }

    /** The original's own address inside a {@link #request}. */
    static Uri original(Uri request)
    {
        return Uri.fromFile(new File(request.getPath()));
    }

    /** The loader now answers {@link #request}; until then a card asks for the original. */
    static void handled(boolean answered)
    {
        handled = answered;
    }

    /** The card-sized copy when there is one, else the original. Reads storage: never on the screen's own thread. */
    @WorkerThread
    static Uri prefer(Context context, Uri original, int width, int height)
    {
        File copy = copyFile(context, original, width, height);
        if (copy == null)
            return original;
        long made = copy.lastModified();
        if (made <= 0)
            return original;
        // R434: its date says when a card last asked for it, to the week.
        long now = System.currentTimeMillis();
        if (now - made > ASKED_AGAIN_AFTER)
            copy.setLastModified(now);
        return Uri.fromFile(copy);
    }

    /** R434: copies no card has asked for in two months go: of titles that left, and of posters since changed. */
    @WorkerThread
    public static int clearUnused(Context context, long now)
    {
        File base = folder(context);
        File[] copies = base == null ? null : base.listFiles();
        if (copies == null)
            return 0;
        int gone = 0;
        for (File copy : copies)
        {
            if (now - copy.lastModified() > UNUSED_AFTER && copy.delete())
                gone++;
        }
        return gone;
    }

    /** Makes the copy in the background, once, if the original is a local file and no copy exists yet. */
    @WorkerThread
    static void make(Context context, Uri original, int width, int height)
    {
        File copy = copyFile(context, original, width, height);
        if (copy == null || copy.isFile() || !QUEUED.add(copy.getPath()))
            return;
        File source = new File(original.getPath());
        MAKER.execute(() -> {
            try
            {
                write(source, copy, width, height);
            }
            catch (IOException | RuntimeException failed)
            {
                Diagnostics.error("card_poster_copy_failed", failed);
            }
            finally
            {
                QUEUED.remove(copy.getPath());
            }
        });
    }

    /** Where the copy of {@code original} at this size lives; null for artwork that isn't a local file. */
    static File copyFile(Context context, Uri original, int width, int height)
    {
        if (context == null || original == null || width <= 0 || height <= 0 || !ArtworkRecovery.isLocalFile(original))
            return null;
        String path = original.getPath();
        if (path == null || path.contains("/" + FOLDER + "/"))
            return null;
        File source = new File(path);
        File base = folder(context);
        if (base == null)
            return null;
        String name = name(path + "|" + source.lastModified()) + "-" + width + "x" + height + ".jpg";
        return new File(base, name);
    }

    private static File folder(Context context)
    {
        File known = folder;
        if (known != null)
            return known;
        File made = new File(context.getApplicationContext().getFilesDir(), FOLDER);
        if (!made.isDirectory() && !made.mkdirs())
            return null;
        folder = made;
        return made;
    }

    /** Decodes the original at about the card's size, scales it to fit the card and saves it as a JPEG. */
    static void write(File source, File copy, int width, int height) throws IOException
    {
        if (!source.isFile())
            return;
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
            return;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, width, height);
        Bitmap decoded = BitmapFactory.decodeFile(source.getPath(), options);
        if (decoded == null)
            return;
        float scale = Math.min(1f, Math.min(width / (float) decoded.getWidth(), height / (float) decoded.getHeight()));
        int w = Math.max(1, Math.round(decoded.getWidth() * scale));
        int h = Math.max(1, Math.round(decoded.getHeight() * scale));
        Bitmap sized = scale < 1f ? Bitmap.createScaledBitmap(decoded, w, h, true) : decoded;
        File partial = new File(copy.getPath() + ".part");
        try (FileOutputStream out = new FileOutputStream(partial))
        {
            sized.compress(Bitmap.CompressFormat.JPEG, 88, out);
        }
        finally
        {
            if (sized != decoded)
                sized.recycle();
            decoded.recycle();
        }
        if (!partial.renameTo(copy))
        {
            partial.delete();
            throw new IOException("Card poster copy could not be kept");
        }
    }

    /** The largest power of two that keeps the decoded picture at least the card's size. */
    static int sampleSize(int sourceWidth, int sourceHeight, int width, int height)
    {
        int sample = 1;
        while (sourceWidth / (sample * 2) >= width && sourceHeight / (sample * 2) >= height)
            sample *= 2;
        return sample;
    }

    static String name(String text)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 12; i++)
                hex.append(String.format("%02x", digest[i]));
            return hex.toString();
        }
        catch (NoSuchAlgorithmException impossible)
        {
            return Integer.toHexString(text.hashCode());
        }
    }
}
