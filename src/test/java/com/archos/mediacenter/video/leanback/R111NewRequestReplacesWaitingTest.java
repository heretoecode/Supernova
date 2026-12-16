package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

/**
 * R111 + R165 (Brief H item 12): one library read at a time for the whole app, and a new request replaces a waiting
 * one. While a read runs, an older and a newer request wait; the older steps aside, the newer makes the one read, and
 * that read serves the older one.
 */
public class R111NewRequestReplacesWaitingTest
{
    @Test
    public void theNewestWaitingRequestMakesTheOneRead() throws Exception
    {
        LibraryReadQueue queue = new LibraryReadQueue();
        AtomicInteger running = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger served = new AtomicInteger();
        AtomicReference<String> secondReader = new AtomicReference<>();
        CountDownLatch firstReading = new CountDownLatch(1);
        CountDownLatch olderWaiting = new CountDownLatch(1);
        CountDownLatch newerWaiting = new CountDownLatch(1);
        List<Thread> pages = new ArrayList<>();
        String[] names = {"running", "older", "newer"};
        for (String name : names)
        {
            Thread thread = new Thread(() -> {
                if (name.equals("older"))
                {
                    await(firstReading);
                }
                if (name.equals("newer"))
                {
                    await(olderWaiting);
                }
                long ticket = queue.arrive();
                long place = queue.join();
                if (name.equals("older"))
                {
                    olderWaiting.countDown();
                }
                if (name.equals("newer"))
                {
                    newerWaiting.countDown();
                }
                queue.lock();
                try
                {
                    while (!queue.servedSince(ticket) && queue.newerWaiting(place))
                    {
                        queue.stepAside();
                    }
                    queue.leave(place);
                    if (queue.servedSince(ticket))
                    {
                        served.incrementAndGet();
                        return;
                    }
                    long read = queue.begin();
                    most.accumulateAndGet(running.incrementAndGet(), Math::max);
                    reads.incrementAndGet();
                    if (name.equals("running"))
                    {
                        firstReading.countDown();
                        await(newerWaiting);
                        sleep(50);
                    }
                    else
                    {
                        secondReader.set(name);
                    }
                    running.decrementAndGet();
                    queue.succeeded(read);
                }
                finally
                {
                    queue.leave(place);
                    queue.unlock();
                }
            });
            pages.add(thread);
            thread.start();
        }
        for (Thread thread : pages)
        {
            thread.join(10_000);
        }
        assertEquals("never two reads at once", 1, most.get());
        assertEquals("the one running and one for the waiting pair", 2, reads.get());
        assertEquals("the newer request made the read", "newer", secondReader.get());
        assertEquals("the older request was served by it", 1, served.get());
    }

    @Test
    public void nobodyNewerMeansNoStepAside()
    {
        LibraryReadQueue queue = new LibraryReadQueue();
        long older = queue.join();
        long newer = queue.join();
        assertTrue(queue.newerWaiting(older));
        assertTrue("the newest has nobody to give way to", !queue.newerWaiting(newer));
        queue.leave(newer);
        assertTrue("a newer request that left no longer counts", !queue.newerWaiting(older));
    }

    @Test
    public void theLibraryLoaderStepsAsideAndSkipsALeftPage() throws Exception
    {
        String source = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewLibraryLoader.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("LIBRARY_READ.newerWaiting(place)"));
        assertTrue(source.contains("LIBRARY_READ.stepAside()"));
        assertTrue("a page already left makes no read", source.contains("\"library_read_skipped\""));
    }

    private static void await(CountDownLatch latch)
    {
        try
        {
            latch.await();
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
    }

    private static void sleep(long ms)
    {
        try
        {
            Thread.sleep(ms);
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
    }
}
