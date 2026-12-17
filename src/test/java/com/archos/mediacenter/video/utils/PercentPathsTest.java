package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;

import android.net.Uri;

import com.archos.filecorelibrary.FileUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Brief H step 5 (NOVA 0c8651d): a file whose name holds a % sign still plays, resumes and keeps its details. */
@RunWith(RobolectricTestRunner.class)
public class PercentPathsTest
{
    @Test
    public void aLocalNameWithAPercentSignRoundTripsToTheLibraryPath()
    {
        String path = "/storage/films/Lantern Bay 100% Uncut #2.mkv";
        Uri uri = VideoUtils.getFileUriFromMediaLibPath(path);
        assertEquals("the library row is found again", path, FileUtils.getMediaDbPath(uri));
    }

    @Test
    public void anOrdinaryNameKeepsItsExactText()
    {
        String path = "/storage/films/Amélie [1080p].mkv";
        Uri uri = VideoUtils.getFileUriFromMediaLibPath(path);
        assertEquals(path, FileUtils.getMediaDbPath(uri));
    }
}
