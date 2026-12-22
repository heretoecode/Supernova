package com.archos.mediacenter.video.transfers;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

/**
 * The pieces of a copy that are safely on the drive, each with its checksum. A piece is written here only once it has
 * been written out to the drive, so after a restart, a power cut or a lost connection the copy goes on from the last
 * one; when the copy is done, the file is read back and every piece is compared.
 */
final class BlockLog
{
    /** 16 MB: little to copy again after a power cut, and few enough pieces for the biggest film. */
    static final long BLOCK = 16L * 1024 * 1024;
    private static final int HEADER = 8 * 4;
    private static final long MAGIC = 0x534e5472_616e7331L;

    private final File file;

    BlockLog(File file)
    {
        this.file = file;
    }

    /** The pieces already done, when they belong to this very source file; none otherwise. */
    int blocks(long size, long modified) throws IOException
    {
        if (!file.isFile())
        {
            return 0;
        }
        try (RandomAccessFile log = new RandomAccessFile(file, "r"))
        {
            if (log.length() < HEADER || log.readLong() != MAGIC || log.readLong() != size
                || log.readLong() != modified || log.readLong() != BLOCK)
            {
                return 0;
            }
            return (int) ((log.length() - HEADER) / 8);
        }
    }

    void begin(long size, long modified) throws IOException
    {
        try (RandomAccessFile log = new RandomAccessFile(file, "rw"))
        {
            log.setLength(0);
            log.writeLong(MAGIC);
            log.writeLong(size);
            log.writeLong(modified);
            log.writeLong(BLOCK);
            log.getFD().sync();
        }
    }

    /** Writes piece {@code index} down; anything after it is from an older try. */
    void add(int index, long checksum) throws IOException
    {
        try (RandomAccessFile log = new RandomAccessFile(file, "rw"))
        {
            log.setLength(HEADER + index * 8L);
            log.seek(HEADER + index * 8L);
            log.writeLong(checksum);
            log.getFD().sync();
        }
    }

    /** Only the first {@code blocks} pieces still count. */
    void cut(int blocks) throws IOException
    {
        try (RandomAccessFile log = new RandomAccessFile(file, "rw"))
        {
            log.setLength(Math.min(log.length(), HEADER + blocks * 8L));
            log.getFD().sync();
        }
    }

    long[] checksums() throws IOException
    {
        try (RandomAccessFile log = new RandomAccessFile(file, "r"))
        {
            long[] all = new long[(int) ((log.length() - HEADER) / 8)];
            log.seek(HEADER);
            for (int index = 0; index < all.length; index++)
            {
                all[index] = log.readLong();
            }
            return all;
        }
    }

    void delete()
    {
        file.delete();
    }
}
