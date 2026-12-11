package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

/**
 * R46 (11 Dec report): seven library reads ran in a burst, each about 5 s. Seven requests in a burst now run one at
 * a time, and those that waited are served by the read that started after they arrived: two reads at most.
 */
public class R46LibraryReadQueueTest
{
    @Test
    public void sevenRequestsInABurstRunOneAtATimeAndShareTheReads() throws Exception
    {
        LibraryReadQueue queue = new LibraryReadQueue();
        AtomicInteger running = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger served = new AtomicInteger();
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch burstArrived = new CountDownLatch(6);
        List<Thread> pages = new ArrayList<>();
        for (int page = 0; page < 7; page++)
        {
            boolean first = page == 0;
            Thread thread = new Thread(() -> {
                if (!first)
                {
                    await(firstStarted);
                }
                long ticket = queue.arrive();
                if (!first)
                {
                    burstArrived.countDown();
                }
                queue.lock();
                try
                {
                    if (queue.servedSince(ticket))
                    {
                        served.incrementAndGet();
                        return;
                    }
                    long read = queue.begin();
                    most.accumulateAndGet(running.incrementAndGet(), Math::max);
                    reads.incrementAndGet();
                    firstStarted.countDown();
                    if (first)
                    {
                        await(burstArrived);
                    }
                    sleep(30);
                    running.decrementAndGet();
                    queue.succeeded(read);
                }
                finally
                {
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
        assertEquals("the one running and one for the burst", 2, reads.get());
        assertEquals("the other five reuse it", 5, served.get());
    }

    @Test
    public void aReadThatFailedServesNobody()
    {
        LibraryReadQueue queue = new LibraryReadQueue();
        long ticket = queue.arrive();
        queue.begin();
        assertTrue("not served by a read that did not finish well", !queue.servedSince(ticket));
        long read = queue.begin();
        queue.succeeded(read);
        assertTrue(queue.servedSince(ticket));
        assertTrue("a read that started before this request never serves it", !queue.servedSince(queue.arrive()));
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
