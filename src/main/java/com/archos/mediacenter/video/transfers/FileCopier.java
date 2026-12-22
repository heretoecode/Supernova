package com.archos.mediacenter.video.transfers;

import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.util.function.LongConsumer;
import java.util.zip.CRC32;

/**
 * Copies one file so that it can stop anywhere and go on later, and reads it back before it counts as done. The
 * unfinished copy has a name of its own; it takes its real name only when every piece has been compared, and never
 * the place of a file that is already there.
 */
final class FileCopier
{
    /** Where the bytes come from. */
    interface Source
    {
        InputStream open(long from) throws Exception;
    }

    /** Asked after every piece read or compared: false stops the copy where it is. It may take its time to answer. */
    interface Gate
    {
        boolean go(int bytes, long tookMs);
    }

    /** The drive refused the bytes: nothing to do with where they came from. */
    static final class WriteFailure extends IOException
    {
        private static final long serialVersionUID = 1L;

        WriteFailure(IOException cause)
        {
            super(cause.getMessage(), cause);
        }
    }

    private static final int BUFFER = 1024 * 1024;

    private final File part;
    private final BlockLog log;
    private final long size;
    private final long modified;

    FileCopier(File part, File log, long size, long modified)
    {
        this.part = part;
        this.log = new BlockLog(log);
        this.size = size;
        this.modified = modified;
    }

    /** How far an earlier try got. */
    long already() throws IOException
    {
        long blocks = log.blocks(size, modified);
        long there = Math.min(size, blocks * BlockLog.BLOCK);
        return part.length() >= there ? there : 0;
    }

    /** True when the whole file has been written; false when the gate stopped it. */
    boolean copy(Source source, Gate gate, LongConsumer progress) throws Exception
    {
        long at = already();
        progress.accept(at);
        if (at == size)
        {
            return true;
        }
        byte[] buffer = new byte[BUFFER];
        try (RandomAccessFile out = target(at); InputStream in = source.open(at))
        {
            while (at < size)
            {
                long end = Math.min(size, at + BlockLog.BLOCK);
                CRC32 checksum = new CRC32();
                for (long here = at; here < end;)
                {
                    long started = System.nanoTime();
                    int read = in.read(buffer, 0, (int) Math.min(buffer.length, end - here));
                    if (read < 0)
                    {
                        throw new EOFException("The source ended early");
                    }
                    write(out, buffer, read);
                    checksum.update(buffer, 0, read);
                    here += read;
                    progress.accept(here);
                    if (!gate.go(read, (System.nanoTime() - started) / 1_000_000))
                    {
                        return false;
                    }
                }
                keep(out, (int) (at / BlockLog.BLOCK), checksum.getValue());
                at = end;
            }
        }
        return true;
    }

    /** The unfinished copy, cut back to what is known to be right. */
    private RandomAccessFile target(long at) throws WriteFailure
    {
        try
        {
            if (at == 0)
            {
                log.begin(size, modified);
            }
            RandomAccessFile out = new RandomAccessFile(part, "rw");
            out.setLength(at);
            out.seek(at);
            return out;
        }
        catch (IOException refused)
        {
            throw new WriteFailure(refused);
        }
    }

    private static void write(RandomAccessFile out, byte[] buffer, int bytes) throws WriteFailure
    {
        try
        {
            out.write(buffer, 0, bytes);
        }
        catch (IOException refused)
        {
            throw new WriteFailure(refused);
        }
    }

    private void keep(RandomAccessFile out, int index, long checksum) throws WriteFailure
    {
        try
        {
            out.getFD().sync();
            log.add(index, checksum);
        }
        catch (IOException refused)
        {
            throw new WriteFailure(refused);
        }
    }

    /** What reading the copy back found. */
    enum Check
    {
        SAME,
        DIFFERENT,
        STOPPED
    }

    Check check(Gate gate) throws IOException
    {
        long[] expected = log.checksums();
        if (part.length() != size || expected.length != (size + BlockLog.BLOCK - 1) / BlockLog.BLOCK)
        {
            return Check.DIFFERENT;
        }
        byte[] buffer = new byte[BUFFER];
        try (InputStream in = new java.io.FileInputStream(part))
        {
            for (int index = 0; index < expected.length; index++)
            {
                CRC32 checksum = new CRC32();
                long left = Math.min(BlockLog.BLOCK, size - index * BlockLog.BLOCK);
                while (left > 0)
                {
                    long started = System.nanoTime();
                    int read = in.read(buffer, 0, (int) Math.min(buffer.length, left));
                    if (read < 0)
                    {
                        return Check.DIFFERENT;
                    }
                    checksum.update(buffer, 0, read);
                    left -= read;
                    if (!gate.go(read, (System.nanoTime() - started) / 1_000_000))
                    {
                        return Check.STOPPED;
                    }
                }
                if (checksum.getValue() != expected[index])
                {
                    return Check.DIFFERENT;
                }
            }
        }
        return Check.SAME;
    }

    /** The name the checked copy can have: a file that already has it keeps it. */
    static File free(File folder, String name)
    {
        int number = 1;
        File target = new File(folder, name);
        while (target.exists())
        {
            number++;
            target = new File(folder, TransferRules.numbered(name, number));
        }
        return target;
    }

    void name(File target) throws IOException
    {
        if (target.exists() || !part.renameTo(target))
        {
            throw new IOException("The copy couldn't be given its name");
        }
        settled(target.getParentFile());
        log.delete();
    }

    /**
     * Writes the folder itself out to the drive, so a name given a moment ago outlives a power cut; false when the
     * drive refused.
     */
    static boolean settled(File folder)
    {
        try (FileChannel names = FileChannel.open(folder.toPath(), StandardOpenOption.READ))
        {
            names.force(true);
            return true;
        }
        catch (IOException refused)
        {
            return false;
        }
    }

    /**
     * The drive is full: gives back the last {@code bytes} of the unfinished copy, so everything else that uses the
     * drive can go on. The rest still counts; the copy goes on from there.
     */
    long giveBack(long bytes) throws IOException
    {
        int blocks = (int) (Math.max(0, already() - bytes) / BlockLog.BLOCK);
        log.cut(blocks);
        try (RandomAccessFile out = new RandomAccessFile(part, "rw"))
        {
            out.setLength(blocks * BlockLog.BLOCK);
        }
        return already();
    }

    /** Starts from nothing next time. */
    void forget()
    {
        part.delete();
        log.delete();
    }
}
