package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.localstorage.JavaFile2;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** What may go from a connection once a copy is checked, and what never does (TRANSFERS.md, Behaviour). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = Application.class)
public final class NetworkFileTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private File there;
    private File here;
    private File film;
    private File copy;
    private Transfer transfer;

    /** Android's own list of media, empty: a file here stands in for one on a connection, which it never holds. */
    public static final class NoMedia extends ContentProvider
    {
        @Override public boolean onCreate()
        {
            return true;
        }

        @Override public Cursor query(Uri uri, String[] columns, String where, String[] values, String order)
        {
            return null;
        }

        @Override public String getType(Uri uri)
        {
            return null;
        }

        @Override public Uri insert(Uri uri, ContentValues values)
        {
            return null;
        }

        @Override public int delete(Uri uri, String where, String[] values)
        {
            return 0;
        }

        @Override public int update(Uri uri, ContentValues change, String where, String[] values)
        {
            return 0;
        }
    }

    @Before public void aFinishedCopy() throws IOException
    {
        Robolectric.setupContentProvider(NoMedia.class, "media");
        there = folder.newFolder("nas");
        here = folder.newFolder("Movies");
        film = write(new File(there, "The Salt Road.mkv"), 1000);
        copy = write(new File(here, "The Salt Road (2).mkv"), 1000);
        transfer = new Transfer("1", Uri.fromFile(film).toString(), "The Salt Road", "Backup", false, "",
                                "The Salt Road.mkv", -1, "", false, 1);
        transfer.size = film.length();
        transfer.modified = film.lastModified();
    }

    private static File write(File file, int bytes) throws IOException
    {
        Files.write(file.toPath(), new byte[bytes]);
        return file;
    }

    /** The file as a listing of its folder shows it now. */
    private NetworkFile found()
    {
        List<MetaFile2> beside = new ArrayList<>();
        for (File file : there.listFiles())
        {
            beside.add(new JavaFile2(file));
        }
        return new NetworkFile(RuntimeEnvironment.getApplication(), new JavaFile2(film), beside);
    }

    @Test public void theVeryFileThatWasCopiedGoesWithItsSubtitles() throws Exception
    {
        File subtitles = write(new File(there, "The Salt Road.en.srt"), 20);
        File other = write(new File(there, "The Salt Road 2.mkv"), 30);
        assertTrue(found().bringCompanions(copy));
        assertTrue(found().remove(transfer, copy));
        assertFalse(film.exists());
        assertFalse("its subtitles went with it", subtitles.exists());
        assertTrue("another film stays", other.exists());
        assertEquals(20, new File(here, "The Salt Road (2).en.srt").length());
    }

    /** 0.161.1 (R390): the longer cut's subtitles begin with this film's name too, and went with it. */
    @Test public void anotherVideosSubtitlesStay() throws Exception
    {
        write(new File(there, "The Salt Road.Extended.mkv"), 30);
        File others = write(new File(there, "The Salt Road.Extended.en.srt"), 20);
        assertTrue(found().bringCompanions(copy));
        assertTrue(found().remove(transfer, copy));
        assertFalse(film.exists());
        assertTrue(others.exists());
    }

    @Test public void aFileThatWasReplacedSinceStays() throws Exception
    {
        write(film, 1200);
        assertFalse("another size", found().remove(transfer, copy));
        assertTrue(film.exists());

        write(film, 1000);
        assertTrue(film.setLastModified(transfer.modified + 60_000));
        assertFalse("another date", found().remove(transfer, copy));
        assertTrue(film.exists());
    }

    @Test public void subtitlesThatCameSinceComeAcrossFirst() throws Exception
    {
        File late = write(new File(there, "The Salt Road.de.srt"), 40);
        Files.write(late.toPath(), new byte[] {1, 2, 3});
        assertTrue(found().remove(transfer, copy));
        assertFalse(late.exists());
        assertArrayEquals(new byte[] {1, 2, 3},
            Files.readAllBytes(new File(here, "The Salt Road (2).de.srt").toPath()));
    }

    @Test public void subtitlesThatDifferFromTheOnesHereStay() throws Exception
    {
        File subtitles = write(new File(there, "The Salt Road.en.srt"), 50);
        write(new File(here, "The Salt Road (2).en.srt"), 60);
        assertTrue(found().remove(transfer, copy));
        assertFalse(film.exists());
        assertTrue("no copy of it is here", subtitles.exists());
    }
}
