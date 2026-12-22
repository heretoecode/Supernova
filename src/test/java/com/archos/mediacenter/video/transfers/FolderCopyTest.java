package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.app.Application;
import android.net.Uri;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.localstorage.JavaFile2;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Copying a whole folder: every video in it, however deep, and nothing else (TRANSFERS.md, frame 01). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class FolderCopyTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static List<MetaFile2> list(Uri at) throws IOException
    {
        File[] files = new File(at.getPath()).listFiles();
        if (files == null)
        {
            throw new IOException("No answer");
        }
        List<MetaFile2> listed = new ArrayList<>();
        for (File file : files)
        {
            listed.add(new JavaFile2(file));
        }
        return listed;
    }

    private File put(String path) throws IOException
    {
        File file = new File(folder.getRoot(), path);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), new byte[] {1, 2, 3});
        return file;
    }

    @Test public void everyVideoInsideHoweverDeepAndNothingElse() throws Exception
    {
        put("Marshals/Season 1/Marshals.S01E01.mkv");
        put("Marshals/Season 1/Marshals.S01E01.srt");
        put("Marshals/Season 2/Marshals.S02E01.mkv");
        put("Marshals/.hidden/Marshals.S09E01.mkv");
        put("Marshals/cover.jpg");
        List<String> names = new ArrayList<>();
        for (MetaFile2 video : FolderCopy.videos(Uri.fromFile(new File(folder.getRoot(), "Marshals")),
                                                 FolderCopyTest::list))
        {
            names.add(video.getName());
        }
        java.util.Collections.sort(names);
        assertEquals(List.of("Marshals.S01E01.mkv", "Marshals.S02E01.mkv"), names);
    }

    @Test public void aFolderInsideThatDoesNotAnswerIsPassedOverTheFolderItselfIsNot() throws Exception
    {
        put("films/one.mkv");
        put("films/closed/two.mkv");
        FolderCopy.Lister half = at -> {
            if (at.getPath().endsWith("closed"))
            {
                throw new IOException("Refused");
            }
            return list(at);
        };
        assertEquals(1, FolderCopy.videos(Uri.fromFile(new File(folder.getRoot(), "films")), half).size());
        try
        {
            FolderCopy.videos(Uri.fromFile(new File(folder.getRoot(), "gone")), half);
            fail("no answer is an answer of its own, not an empty folder");
        }
        catch (IOException expected)
        {
            assertEquals("No answer", expected.getMessage());
        }
    }

    @Test public void aFileAlreadyHereIsNotCopiedAgain() throws Exception
    {
        TransferSettings settings = new TransferSettings(RuntimeEnvironment.getApplication());
        settings.folder(false, folder.getRoot());
        Transfer copy = new Transfer("1", "smb://nas/one.mkv", "One", "nas", false, "", "one.mkv", -1, "", false, 1);
        copy.size = 3;
        assertFalse("not there yet", FolderCopy.here(settings, copy));
        put("one.mkv");
        assertTrue("there, whole", FolderCopy.here(settings, copy));
        copy.size = 4;
        assertFalse("another file with the same name", FolderCopy.here(settings, copy));
    }
}
