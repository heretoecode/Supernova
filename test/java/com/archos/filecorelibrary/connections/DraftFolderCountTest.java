package com.archos.filecorelibrary.connections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.archos.filecorelibrary.connections.DraftFolderCount.Entry;

import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 0.162.1 (#326): "0 videos" was said when the videos were in the folders below. */
public class DraftFolderCountTest
{
    private static final Map<String, List<Entry>> SERVER = Map.of(
        "/", List.of(new Entry(".", true), new Entry("Films", true), new Entry("TV", true), new Entry("notes.txt", false)),
        "/Films", List.of(new Entry("A.mkv", false), new Entry("B.MP4", false)),
        "/TV", List.of(new Entry("Show", true)),
        "/TV/Show", List.of(new Entry("S1E1.mkv", false), new Entry("S1E1.srt", false)));

    @Test
    public void videosAreCountedAllTheWayDownAndFoldersOnlyHere() throws Exception
    {
        DraftFolderCount count = DraftFolderCount.look("/", (folder, left) -> SERVER.get(folder), () -> { }, 60000);
        assertEquals(2, count.folders);
        assertEquals(3, count.videos);
        assertTrue(count.whole);
    }

    @Test
    public void whenTimeRunsOutItSaysSo() throws Exception
    {
        DraftFolderCount count = DraftFolderCount.look("/", (folder, left) -> SERVER.get(folder), () -> { }, 0);
        assertEquals(2, count.folders);
        assertEquals(0, count.videos);
        assertFalse(count.whole);
    }

    @Test
    public void aFolderThatCannotBeReadIsPassedOverUnlessItIsTheChosenOne() throws Exception
    {
        DraftFolderCount.Lister lister = (folder, left) -> {
            if (folder.equals("/Films"))
                throw new IOException("no permission");
            return SERVER.get(folder);
        };
        DraftFolderCount count = DraftFolderCount.look("/", lister, () -> { }, 60000);
        assertEquals(1, count.videos);
        assertFalse(count.whole);
        assertThrows(IOException.class, () -> DraftFolderCount.look("/Films", lister, () -> { }, 60000));
    }
}
