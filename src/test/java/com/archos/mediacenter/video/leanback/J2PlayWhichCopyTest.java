package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * J2 Play Which Copy (owner, 6 Dec; versions-and-folders/tv/01): two-line rows (facts; where it is), the last
 * played first and marked so, then "Always play the one I choose".
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class J2PlayWhichCopyTest
{
    @Test
    public void theLastPlayedCopyComesFirst()
    {
        Video best = copy(1, 0);
        Video played = copy(2, 5_000L);
        Comparator<Video> bestFirst = Comparator.comparingLong(Video::getId);
        List<Video> ordered = PlayWhichCopy.order(Arrays.asList(best, played), bestFirst);
        assertSame(played, ordered.get(0));
        assertSame(best, ordered.get(1));
        List<Video> neverPlayed = PlayWhichCopy.order(Arrays.asList(copy(4, 0), copy(3, 0)), bestFirst);
        assertEquals("never played: best first, as before", 3, neverPlayed.get(0).getId());
    }

    @Test
    public void eachRowSaysWhatTheCopyIsAndWhereItLives()
    {
        assertEquals("4K · HDR10 · Dolby Atmos", PlayWhichCopy.facts(2160, "HDR (PQ)", "Dolby Atmos"));
        assertEquals("1080p · SDR · 5.1", PlayWhichCopy.facts(1080, "", "5.1"));
        assertEquals("Seedbox · /media/Films · 18.4 GB",
                     PlayWhichCopy.place("Seedbox", Uri.parse("sftp://seedbox.example.net/media/Films/a.mkv"),
                                         18_400_000_000L));
        assertEquals("This device · Movies · 6.1 GB",
                     PlayWhichCopy.place("This device", Uri.parse("file:///storage/emulated/0/Movies/a.mkv"),
                                         6_100_000_000L));
        assertEquals("a\nb\tLast played", PlayWhichCopy.label("a", "b", true));
        assertEquals("Playing the copy on Seedbox: the copy on This device wasn't found. Your place and history "
                     + "carry on.", PlayWhichCopy.fellBackNotice("Seedbox", "This device"));
    }

    @Test
    public void theListAsDrawn() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        View anchor = new View(activity);
        activity.setContentView(anchor);
        String[] labels = {
            PlayWhichCopy.label(PlayWhichCopy.facts(2160, "HDR (PQ)", "Dolby Atmos"),
                                "Seedbox · /media/Films · 18.4 GB", true),
            PlayWhichCopy.label(PlayWhichCopy.facts(1080, "", "5.1"), "This device · Movies · 6.1 GB", false),
            PlayWhichCopy.alwaysLabel()};
        android.app.Dialog menu = PreviewDialog.menu(activity, anchor, "Play Which Copy", labels,
                                                     new String[] {"film", "film", "check"}, -1, n -> { });
        assertNotNull(PreviewPagesTest.findText(menu.getWindow().getDecorView(), "Last played"));
        assertNotNull(PreviewPagesTest.findText(menu.getWindow().getDecorView(), "Always play the one I choose"));
        capture(menu, "j2-play-which-copy");
    }

    private static void capture(android.app.Dialog dialog, String name) throws Exception
    {
        PreviewPagesTest.captureMenu(dialog, name);
    }

    private static Video copy(long id, long lastPlayed)
    {
        Video video = mock(Video.class);
        when(video.getId()).thenReturn(id);
        when(video.getLastPlayed()).thenReturn(lastPlayed);
        return video;
    }
}
