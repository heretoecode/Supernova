package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A copy that is cut off anywhere goes on from there, and a copy that went wrong never counts as done. */
public final class FileCopierTest
{
    private static final int SIZE = (int) (BlockLog.BLOCK * 2 + 12_345);
    private static final FileCopier.Gate OPEN = (bytes, took) -> true;

    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private byte[] film;
    private File part;
    private File log;

    @Before public void film() throws IOException
    {
        film = new byte[SIZE];
        new Random(7).nextBytes(film);
        part = new File(folder.getRoot(), ".film.copying");
        log = new File(folder.getRoot(), "film.blocks");
    }

    private FileCopier copier(long modified)
    {
        return new FileCopier(part, log, SIZE, modified);
    }

    private InputStream from(long at)
    {
        return new ByteArrayInputStream(film, (int) at, SIZE - (int) at);
    }

    @Test public void aWholeCopyIsTheSameFile() throws Exception
    {
        FileCopier copier = copier(1);
        assertTrue(copier.copy(this::from, OPEN, done -> {
        }));
        assertEquals(FileCopier.Check.SAME, copier.check(OPEN));
        File named = FileCopier.free(folder.getRoot(), "Film.mkv");
        copier.name(named);
        assertArrayEquals(film, Files.readAllBytes(named.toPath()));
        assertFalse(part.exists());
        assertFalse(log.exists());
    }

    @Test public void aLostConnectionCostsOnlyThePieceBeingCopied() throws Exception
    {
        List<Long> asked = new ArrayList<>();
        FileCopier.Source dropping = at -> {
            asked.add(at);
            return new FilterInputStream(from(at))
            {
                private long left = BlockLog.BLOCK + 5_000_000;

                @Override public int read(byte[] into, int offset, int length) throws IOException
                {
                    if (left <= 0)
                    {
                        throw new IOException("Connection reset");
                    }
                    int read = super.read(into, offset, (int) Math.min(length, left));
                    left -= read;
                    return read;
                }
            };
        };
        assertThrows(IOException.class, () -> copier(1).copy(dropping, OPEN, done -> {
        }));
        FileCopier again = copier(1);
        assertEquals(BlockLog.BLOCK, again.already());
        assertTrue(again.copy(at -> {
            asked.add(at);
            return from(at);
        }, OPEN, done -> {
        }));
        assertEquals(List.of(0L, BlockLog.BLOCK), asked);
        assertEquals(FileCopier.Check.SAME, again.check(OPEN));
    }

    @Test public void theGateStopsItAndItGoesOnFromThere() throws Exception
    {
        long[] seen = {0};
        FileCopier.Gate closing = (bytes, took) -> (seen[0] += bytes) < BlockLog.BLOCK * 2;
        assertFalse(copier(1).copy(this::from, closing, done -> {
        }));
        assertTrue(copier(1).already() >= BlockLog.BLOCK);
        assertTrue(copier(1).copy(this::from, OPEN, done -> {
        }));
        assertEquals(FileCopier.Check.SAME, copier(1).check(OPEN));
    }

    @Test public void aPowerCutThatLeftAHalfWrittenPieceIsCutBack() throws Exception
    {
        long[] seen = {0};
        copier(1).copy(this::from, (bytes, took) -> (seen[0] += bytes) < BlockLog.BLOCK + 3_000_000, done -> {
        });
        // What was after the last good piece is rubbish, as after a power cut.
        try (RandomAccessFile file = new RandomAccessFile(part, "rw"))
        {
            file.seek(BlockLog.BLOCK);
            file.write(new byte[4_000_000]);
        }
        assertTrue(copier(1).copy(this::from, OPEN, done -> {
        }));
        assertEquals(FileCopier.Check.SAME, copier(1).check(OPEN));
    }

    @Test public void anotherFileUnderTheSameNameStartsFromNothing() throws Exception
    {
        long[] seen = {0};
        copier(1).copy(this::from, (bytes, took) -> (seen[0] += bytes) < BlockLog.BLOCK * 2, done -> {
        });
        assertEquals("a newer file at the source", 0, copier(2).already());
        assertEquals("another size", 0, new FileCopier(part, log, SIZE + 1, 1).already());
    }

    @Test public void aPartThatWentMissingStartsFromNothing() throws Exception
    {
        copier(1).copy(this::from, OPEN, done -> {
        });
        assertTrue(part.delete());
        assertEquals(0, copier(1).already());
    }

    @Test public void oneWrongByteIsFound() throws Exception
    {
        FileCopier copier = copier(1);
        copier.copy(this::from, OPEN, done -> {
        });
        try (RandomAccessFile file = new RandomAccessFile(part, "rw"))
        {
            file.seek(SIZE - 1);
            file.write(film[SIZE - 1] + 1);
        }
        assertEquals(FileCopier.Check.DIFFERENT, copier.check(OPEN));
    }

    @Test public void aSourceThatEndsEarlyIsNoCopy()
    {
        FileCopier.Source shortened = at -> new ByteArrayInputStream(film, 0, 1000);
        assertThrows(IOException.class, () -> copier(1).copy(shortened, OPEN, done -> {
        }));
    }

    @Test public void aFileThatIsAlreadyThereIsNeverReplaced() throws Exception
    {
        File there = new File(folder.getRoot(), "Film.mkv");
        Files.write(there.toPath(), new byte[] {1, 2, 3});
        FileCopier copier = copier(1);
        copier.copy(this::from, OPEN, done -> {
        });
        assertThrows(IOException.class, () -> copier.name(there));
        File free = FileCopier.free(folder.getRoot(), "Film.mkv");
        assertEquals("Film (2).mkv", free.getName());
        copier.name(free);
        assertArrayEquals(new byte[] {1, 2, 3}, Files.readAllBytes(there.toPath()));
        assertArrayEquals(film, Files.readAllBytes(free.toPath()));
    }

    @Test public void aCopyThatFilledTheDriveGivesSomeRoomBack() throws Exception
    {
        FileCopier copier = copier(1);
        int[] pieces = {0};
        assertFalse(copier.copy(this::from, (bytes, took) -> ++pieces[0] < 33, done -> {
        }));
        assertEquals("two pieces are written down", 2 * BlockLog.BLOCK, copier.already());
        assertTrue("and the start of the third is there", part.length() > 2 * BlockLog.BLOCK);
        assertEquals("the last piece goes back", BlockLog.BLOCK, copier.giveBack(BlockLog.BLOCK));
        assertEquals(BlockLog.BLOCK, part.length());
        assertTrue("the rest goes on from there", copier.copy(this::from, OPEN, done -> {
        }));
        assertEquals(FileCopier.Check.SAME, copier.check(OPEN));
        assertEquals("never more than there is", 0, copier.giveBack(100 * BlockLog.BLOCK));
        assertEquals(0, part.length());
    }

    @Test public void aNameIsWrittenOutToTheDrive()
    {
        assertTrue(FileCopier.settled(folder.getRoot()));
        assertFalse("a drive that isn't there", FileCopier.settled(new File(folder.getRoot(), "gone")));
    }

    @Test public void aDriveThatRefusesIsToldApartFromALostSource() throws Exception
    {
        assertTrue(part.mkdir());
        assertThrows(FileCopier.WriteFailure.class, () -> copier(1).copy(this::from, OPEN, done -> {
        }));
    }
}
