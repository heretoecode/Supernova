package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** P48 (0.159.5): Details opens the server's connection, so Play finds it ready. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class ConnectionAheadTest
{
    @Test
    public void onlyTheTitleBeingLookedAtOpensItsServer() throws Exception
    {
        List<String> opened = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch busy = new CountDownLatch(1);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch last = new CountDownLatch(1);
        ConnectionAhead.forFile(Uri.parse("sftp://one.test/film.mkv"), uri -> {
            opened.add(uri.getHost());
            busy.countDown();
            try
            {
                return go.await(60, TimeUnit.SECONDS);
            }
            catch (InterruptedException stopped)
            {
                return false;
            }
        });
        assertTrue("without holding up the page", busy.await(60, TimeUnit.SECONDS));
        ConnectionAhead.forFile(Uri.parse("sftp://passed-by.test/film.mkv"), uri -> opened.add(uri.getHost()));
        ConnectionAhead.forFile(Uri.parse("file:///storage/films/film.mkv"), uri -> opened.add("local"));
        ConnectionAhead.forFile(Uri.parse("sftp://two.test/film.mkv"), uri -> {
            opened.add(uri.getHost());
            last.countDown();
            return true;
        });
        go.countDown();
        assertTrue(last.await(60, TimeUnit.SECONDS));
        assertEquals("a title passed by, and a local file, open nothing", Arrays.asList("one.test", "two.test"),
                     opened);
    }

    /** 0.162.2: connections made since the newer SFTP method became the usual one are written sshj://. */
    @Test
    public void aServerOnTheNewerMethodIsOpenedToo() throws Exception
    {
        CountDownLatch opened = new CountDownLatch(1);
        ConnectionAhead.forFile(Uri.parse("sshj://newer.test/film.mkv"), uri -> {
            opened.countDown();
            return true;
        });
        assertTrue(opened.await(10, TimeUnit.SECONDS));
    }
}
