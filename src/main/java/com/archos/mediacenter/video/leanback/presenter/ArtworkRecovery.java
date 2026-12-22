package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.ScraperImage;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * D8 (0.158.8): a poster whose cached file is gone (123 TV Shows posters in the 26 Nov diagnostics, all
 * FileNotFoundException) is fetched again from where it came from and kept again, never left blank. Each missing
 * file is tried once per app run, one at a time, off the main thread.
 */
public final class ArtworkRecovery
{
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "ArtworkRecovery");
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Set<String> TRIED = new HashSet<>();
    /** D21: what each missing file was replaced with, so the next bind of that card goes straight there. */
    private static final java.util.concurrent.ConcurrentHashMap<String, Uri> FOUND =
        new java.util.concurrent.ConcurrentHashMap<>();

    private ArtworkRecovery()
    {
    }

    /** True for artwork that should be a file on this device. */
    public static boolean isLocalFile(Uri uri)
    {
        if (uri == null)
            return false;
        String scheme = uri.getScheme();
        return scheme == null || "file".equalsIgnoreCase(scheme);
    }

    /**
     * D21 (0.158.12 report: 137 FileNotFoundException on TV Shows posters, D8 still there): a card asked for the same
     * missing file every time it was bound, and only the first attempt was recovered. The replacement is remembered
     * and used from then on.
     */
    public static Uri resolve(Uri uri)
    {
        if (uri == null)
            return null;
        Uri found = FOUND.get(uri.toString());
        return found == null ? uri : found;
    }

    /** D21: a local artwork file that is no longer there, known before asking the image loader to fail on it. */
    public static boolean missingLocal(Uri uri)
    {
        if (!isLocalFile(uri) || uri.getPath() == null)
            return false;
        return !new File(uri.getPath()).isFile();
    }

    static void remember(Uri missing, Uri found)
    {
        if (missing != null && found != null && !missing.equals(found))
            FOUND.put(missing.toString(), found);
    }

    /** First time only for this file: true if a fetch was started. */
    static synchronized boolean claim(Uri missing)
    {
        return missing != null && TRIED.add(missing.toString());
    }

    public static void recover(Context context, Base item, Uri missing, Consumer<Uri> recovered)
    {
        if (context == null || item == null || !isLocalFile(missing) || !claim(missing))
            return;
        Context app = context.getApplicationContext();
        WORK.execute(() -> {
            Uri found = find(app, item, missing);
            Diagnostics.event("artwork_recovery", "outcome", found == null ? "unavailable" : "fetched_again");
            if (found != null) {
                remember(missing, found);
                keepForGood(missing, found);
                MAIN.post(() -> recovered.accept(found));
            }
        });
    }

    /**
     * R24: a poster found again is saved over the missing file, so it doesn't fail (and wait ~900 ms) again on the
     * next visit or after a restart. Only a local file found elsewhere is copied; nothing is overwritten.
     */
    static boolean keepForGood(Uri missing, Uri found)
    {
        if (!isLocalFile(missing) || !isLocalFile(found) || missing.getPath() == null || found.getPath() == null)
            return false;
        File target = new File(missing.getPath());
        File source = new File(found.getPath());
        if (target.exists() || !source.isFile() || target.equals(source))
            return false;
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs())
            return false;
        File partial = new File(target.getPath() + ".part");
        try
        {
            copy(source, partial);
            if (partial.renameTo(target))
            {
                Diagnostics.event("artwork_recovery", "outcome", "kept_for_good");
                return true;
            }
        }
        catch (java.io.IOException | RuntimeException failed)
        {
            Diagnostics.error("artwork_keep_failed", failed);
        }
        partial.delete();
        return false;
    }

    private static void copy(File source, File target) throws java.io.IOException
    {
        try (java.io.InputStream in = new java.io.FileInputStream(source);
             java.io.OutputStream out = new java.io.FileOutputStream(target))
        {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0)
                out.write(buffer, 0, read);
        }
    }

    private static Uri find(Context context, Base item, Uri missing)
    {
        String path = missing.getPath();
        if (path != null && new File(path).isFile())
            return Uri.fromFile(new File(path));
        try
        {
            BaseTags tags = item.getFullScraperTags(context);
            ScraperImage poster = tags == null ? null : tags.getDefaultPoster();
            if (poster == null || poster.getLargeUrl() == null || poster.getLargeUrl().isEmpty())
                return null;
            File file = poster.getLargeFileF();
            if (file != null && !file.isFile())
                poster.download(context);
            if (file != null && file.isFile())
                return Uri.fromFile(file);
            // Kept nowhere: show it straight from its source this time.
            return Uri.parse(poster.getLargeUrl());
        }
        catch (RuntimeException unavailable)
        {
            return null;
        }
    }
}
