package com.archos.mediaprovider.video;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.net.Uri;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 0.160.1, garbage data: a share dropping, or answering nonsense, half-way through a scan. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 34)
public class A4ShareDropsTest
{
    /** One folder whose answer can't be read used to end the whole scan: nothing after it was looked at. */
    @Test
    public void anUnreadableFolderIsOnlyItsOwnFailure() throws Exception
    {
        MetaFile2 broken = folder("webdav://box/films/broken", null, new IllegalArgumentException("odd answer"));
        MetaFile2 fine = folder("webdav://box/films/fine", List.of(film("webdav://box/films/fine/Harbour.mkv")), null);
        MetaFile2 root = folder("webdav://box/films", Arrays.asList(broken, fine), null);
        Heard heard = new Heard();
        FileVisitor.visit(root, 8, heard);
        assertEquals(List.of("webdav://box/films/fine/Harbour.mkv"), heard.files);
        assertEquals(List.of("webdav://box/films/broken"), heard.failed);
        assertEquals(1, heard.stops);
    }

    /** Stopping a scan still stops it. */
    @Test(expected = CancellationException.class)
    public void stoppingAScanIsNotAFolderFailure() throws Exception
    {
        FileVisitor.visit(folder("webdav://box/films", null, new CancellationException("stopped")), 8, new Heard());
    }

    private static MetaFile2 film(String address)
    {
        MetaFile2 file = mock(MetaFile2.class);
        when(file.getUri()).thenReturn(Uri.parse(address));
        when(file.isFile()).thenReturn(true);
        return file;
    }

    private static MetaFile2 folder(String address, List<MetaFile2> inside, RuntimeException failure) throws Exception
    {
        RawLister lister = mock(RawLister.class);
        if (failure != null)
            when(lister.getFileList()).thenThrow(failure);
        else
            when(lister.getFileList()).thenReturn(inside);
        MetaFile2 folder = mock(MetaFile2.class);
        when(folder.getUri()).thenReturn(Uri.parse(address));
        when(folder.isDirectory()).thenReturn(true);
        when(folder.getRawListerInstance()).thenReturn(lister);
        return folder;
    }

    private static final class Heard implements FileVisitor.Listener
    {
        final List<String> files = new ArrayList<>();
        final List<String> failed = new ArrayList<>();
        int stops;

        @Override
        public void onStart(MetaFile2 root)
        {
        }

        @Override
        public boolean onDirectory(MetaFile2 directory)
        {
            return true;
        }

        @Override
        public void onFile(MetaFile2 file)
        {
            files.add(file.getUri().toString());
        }

        @Override
        public boolean onFilesList(List<MetaFile2> list)
        {
            return true;
        }

        @Override
        public void onOtherType(MetaFile2 file)
        {
        }

        @Override
        public void onStop(MetaFile2 root)
        {
            stops++;
        }

        @Override
        public void onListingError(MetaFile2 directory, Exception exception)
        {
            failed.add(directory.getUri().toString());
        }
    }
}
