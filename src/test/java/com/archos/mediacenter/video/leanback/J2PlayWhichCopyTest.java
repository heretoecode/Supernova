package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * J2 Play Which Copy, with the rows of #315 (owner, 26 Dec; `versions-315/01`): the facts, then the size and where the
 * copy lives, the one on this device first; then "Always play the one I choose".
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class J2PlayWhichCopyTest
{
    private static final String HERE = "file:///storage/emulated/0/TV Shows/Lantern Street/S01E02.mkv";
    private static final String THERE = "sftp://sftp1.example.net/media/TV/Lantern Street/S01E02.mkv";
    private static final Comparator<Video> BEST_FIRST = Comparator.comparingLong(Video::getId);

    @Test
    public void theCopyOnThisDeviceComesFirst()
    {
        Video better = copy(1, THERE, 900_000_000L);
        Video here = copy(2, HERE, 900_000_000L);
        List<Video> ordered = CopyRows.order(Arrays.asList(better, here), BEST_FIRST);
        assertSame(here, ordered.get(0));
        assertSame(better, ordered.get(1));
        Video drive = copy(3, "file:///storage/1234-ABCD/a.mkv", 5);
        assertSame("a drive is not the device", better, CopyRows.order(Arrays.asList(drive, better), BEST_FIRST).get(0));
    }

    @Test
    public void twoCopiesThatAreAlikeSayWhereEachIs()
    {
        Activity activity = activity();
        List<Video> copies = Arrays.asList(copy(2, HERE, 900_000_000L), copy(1, THERE, 900_000_000L));
        assertEquals(Arrays.asList("720p · H.264 · AAC 5.1\n900 MB · On this Shield",
                                   "720p · H.264 · AAC 5.1\n900 MB · sftp1.example.net"),
                     CopyRows.labels(activity, copies));
        List<Video> together = Arrays.asList(copy(1, THERE, 900_000_000L),
                                             copy(4, "sftp://sftp1.example.net/media2/Old/S01E02.mkv", 900_000_000L));
        List<String> labels = CopyRows.labels(activity, together);
        assertNotEquals("in one place, the folder tells them apart", labels.get(0), labels.get(1));
        assertTrue(labels.get(1), labels.get(1).endsWith("sftp1.example.net · Old"));
    }

    @Test
    public void noTwoRowsHaveTheSameIcon()
    {
        List<Uri> files = new ArrayList<>();
        for (int i = 0; i < 6; i++)
        {
            files.add(Uri.parse(THERE));
        }
        files.add(Uri.parse(HERE));
        files.add(Uri.parse("file:///storage/1234-ABCD/a.mkv"));
        List<String> icons = CopyRows.icons(files);
        assertEquals(icons.toString(), icons.size(), new HashSet<>(icons).size());
        assertEquals("tv", icons.get(6));
        assertEquals("usbdrive", icons.get(7));
        assertEquals("network", icons.get(0));
    }

    @Test
    public void theNoticeWhenTheChosenCopyIsAway()
    {
        assertEquals("Playing the copy on Seedbox: the copy on this device wasn't found. Your place and history "
                     + "carry on.", PlayWhichCopy.fellBackNotice("Seedbox", "this device"));
    }

    @Test
    public void theListAsDrawn() throws Exception
    {
        Activity activity = activity();
        View anchor = new View(activity);
        activity.setContentView(anchor);
        List<Video> copies = Arrays.asList(copy(2, HERE, 1_900_000_000L), copy(1, THERE, 1_900_000_000L));
        List<String> labels = new ArrayList<>(List.of(CopyRows.HEADING));
        labels.addAll(CopyRows.labels(activity, copies));
        labels.set(2, labels.get(2).replace("sftp1.example.net", "SFTP 1"));
        labels.add(PlayWhichCopy.alwaysLabel());
        List<String> icons = new ArrayList<>(List.of(""));
        icons.addAll(CopyRows.icons(CopyRows.files(copies)));
        icons.add("pin");
        Dialog menu = PreviewDialog.menu(activity, anchor, "Choose a Copy", labels.toArray(new String[0]),
                                         icons.toArray(new String[0]), 1, Set.of(1), n -> { });
        View shown = menu.getWindow().getDecorView();
        assertNotNull(PreviewPagesTest.findText(shown, "Choose a Copy"));
        assertNotNull(PreviewPagesTest.findText(shown, "1.9 GB · On this Shield"));
        assertNotNull(PreviewPagesTest.findText(shown, "Always play the one I choose"));
        assertTrue("the first has the remote", shown.findViewWithTag(1).isFocused());
        PreviewPagesTest.captureMenu(menu, "j2-play-which-copy");
    }

    private static Activity activity()
    {
        return Robolectric.buildActivity(Activity.class).setup().visible().get();
    }

    private static Video copy(long id, String file, long bytes)
    {
        Movie video = mock(Movie.class);
        when(video.getId()).thenReturn(id);
        when(video.getFileUri()).thenReturn(Uri.parse(file));
        when(video.getSize()).thenReturn(bytes);
        when(video.getMeasuredWidth()).thenReturn(1280);
        when(video.getMeasuredHeight()).thenReturn(720);
        when(video.getCalculatedVideoFormat()).thenReturn("H.264");
        when(video.getCalculatedBestAudioFormat()).thenReturn("AAC 5.1");
        return video;
    }
}
