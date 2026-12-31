package com.archos.mediacenter.video.data;

import android.net.Uri;

import com.archos.filecorelibrary.sshj.SshjUtils;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

/**
 * P48 (0.159.5, faster playback start): the server's connection is opened while the title's Details page is being
 * read, so Play doesn't wait for it. Only SFTP needs it: signing in there takes several exchanges with the server;
 * the other kinds sign in with each request.
 */
public final class ConnectionAhead
{
    private static final ExecutorService OPENER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "ConnectionAhead");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile Uri wanted;

    private ConnectionAhead()
    {
    }

    /** The page now shows this file. Moving on before its turn comes means nothing is opened for it. */
    public static void forFile(Uri file)
    {
        forFile(file, uri -> SshjUtils.openAhead(uri));
    }

    static void forFile(Uri file, Predicate<Uri> open)
    {
        wanted = file;
        String scheme = file == null ? null : file.getScheme();
        if (!"sftp".equalsIgnoreCase(scheme) && !"sshj".equalsIgnoreCase(scheme))
            return;
        OPENER.execute(() -> {
            if (!file.equals(wanted))
                return;
            long started = System.nanoTime();
            boolean ready = open.test(file);
            Diagnostics.event("connection_ahead", "kind", "sftp", "ready", ready, "ms",
                              (System.nanoTime() - started) / 1_000_000);
        });
    }
}
