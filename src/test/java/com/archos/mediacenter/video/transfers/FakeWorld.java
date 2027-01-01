package com.archos.mediacenter.video.transfers;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/** A made-up network, drive, library and TV for the queue's tests. */
final class FakeWorld implements Surroundings
{
    static final long GB = 1_000_000_000L;

    final Map<String, byte[]> network = Collections.synchronizedMap(new HashMap<>());
    final List<String> events = Collections.synchronizedList(new ArrayList<>());
    final List<String> removed = Collections.synchronizedList(new ArrayList<>());
    final List<File> library = Collections.synchronizedList(new ArrayList<>());
    volatile boolean scanning;
    volatile boolean watching;
    volatile boolean standby;
    volatile boolean unreachable;
    volatile boolean driveAway;
    volatile boolean companionsFail;
    volatile boolean deleteFails;
    volatile long free = 500 * GB;
    /** What goes wrong as the copy begins, if anything does. */
    volatile RuntimeException breaks;
    /** The room in one folder, where it isn't the same as everywhere. */
    final Map<String, Long> roomAt = new ConcurrentHashMap<>();
    /** The folders whose drive is pulled out. */
    final java.util.Set<String> awayAt = ConcurrentHashMap.newKeySet();
    volatile long total = 1000 * GB;
    volatile long now = 1_000_000;
    volatile int hour = 3;
    volatile long modified = 5;
    /** The source stops answering after this many bytes, once. */
    volatile long dropsAfter = -1;
    /** Reading waits here while it is closed, so a test can look at a copy that is running. */
    volatile boolean gateOpen = true;
    /** The gate closes by itself after this many bytes, once. */
    volatile long gateClosesAfter = -1;
    volatile Listed listed = Listed.MATCHED;
    /** Something that happens while the library is asked about a copy, or while a drive's room is looked at: once. */
    volatile Runnable whileAdopting;
    volatile Runnable whileLookingAtTheDrive;
    /** Something that happens between a copy being started and the old unfinished ones being cleared away: once. */
    volatile Runnable onceStarted;
    /** The copies the library was asked to list, those it was told have gone, and the files caught up with. */
    final java.util.List<String> adopted = new java.util.concurrent.CopyOnWriteArrayList<>();
    final java.util.List<String> forgotten = new java.util.concurrent.CopyOnWriteArrayList<>();
    final java.util.List<String> caughtUp = new java.util.concurrent.CopyOnWriteArrayList<>();
    volatile boolean awake;
    volatile long nextTry;

    byte[] put(String address, int size)
    {
        byte[] bytes = new byte[size];
        new Random(address.hashCode()).nextBytes(bytes);
        network.put(address, bytes);
        return bytes;
    }

    @Override public boolean scanning()
    {
        return scanning;
    }

    @Override public boolean watching()
    {
        return watching;
    }

    @Override public boolean standby()
    {
        return standby;
    }

    @Override public long now()
    {
        return now;
    }

    @Override public int hour()
    {
        return hour;
    }

    @Override public Remote remote(String address) throws Exception
    {
        if (unreachable)
        {
            throw new IOException("No route to host");
        }
        byte[] bytes = network.get(address);
        if (bytes == null)
        {
            return null;
        }
        return new Remote()
        {
            private final long date = modified;

            @Override public long size()
            {
                return bytes.length;
            }

            @Override public long modified()
            {
                return date;
            }

            @Override public InputStream open(long from)
            {
                if (breaks != null)
                {
                    throw breaks;
                }
                return new Line(bytes, (int) from);
            }

            @Override public boolean bringCompanions(File copy)
            {
                return !companionsFail;
            }
        };
    }

    private final class Line extends ByteArrayInputStream
    {
        Line(byte[] bytes, int from)
        {
            super(bytes, from, bytes.length - from);
        }

        @Override public synchronized int read(byte[] into, int offset, int length)
        {
            if (gateClosesAfter >= 0 && pos >= gateClosesAfter)
            {
                gateClosesAfter = -1;
                gateOpen = false;
            }
            while (!gateOpen)
            {
                try
                {
                    Thread.sleep(5);
                }
                catch (InterruptedException called)
                {
                    throw new IllegalStateException("Interrupted while reading");
                }
            }
            if (dropsAfter >= 0 && pos >= dropsAfter)
            {
                dropsAfter = -1;
                throw new IllegalStateException("Connection reset");
            }
            return super.read(into, offset, length);
        }
    }

    @Override public Drive drive(File folder)
    {
        Runnable happens = whileLookingAtTheDrive;
        whileLookingAtTheDrive = null;
        run(happens);
        boolean away = driveAway || awayAt.contains(folder.getPath());
        return away ? null : new Drive(roomAt.getOrDefault(folder.getPath(), free), total);
    }

    private static void run(Runnable happens)
    {
        if (happens != null)
        {
            happens.run();
        }
    }

    @Override public void addToLibrary(File root)
    {
        library.add(root);
    }

    @Override public Listed adopt(Transfer transfer, File copy)
    {
        Runnable happens = whileAdopting;
        whileAdopting = null;
        run(happens);
        adopted.add(copy.getPath());
        return listed;
    }

    @Override public boolean sameTitle(Transfer transfer)
    {
        return listed == Listed.MATCHED && network.containsKey(transfer.source);
    }

    @Override public void catchUp(Transfer transfer)
    {
        caughtUp.add(transfer.source);
    }

    @Override public void forget(File moved)
    {
        forgotten.add(moved.getPath());
    }

    @Override public boolean removeSource(Transfer transfer, File copy)
    {
        if (deleteFails)
        {
            return false;
        }
        removed.add(transfer.source);
        network.remove(transfer.source);
        return true;
    }

    @Override public void awake(boolean running, long next)
    {
        awake = running;
        nextTry = next;
        if (running)
        {
            Runnable happens = onceStarted;
            onceStarted = null;
            run(happens);
        }
    }

    @Override public void event(String name, Object... facts)
    {
        events.add(name + " " + java.util.Arrays.toString(facts));
    }
}
