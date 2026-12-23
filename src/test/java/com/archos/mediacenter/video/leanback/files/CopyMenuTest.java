package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.localstorage.JavaFile2;
import com.archos.mediacenter.video.leanback.BoostQuestion;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.TransferScenes;
import com.archos.mediacenter.video.transfers.Transfers;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** "Copy to this device" while browsing (TRANSFERS.md, `transfers-v6/tv/01`, `02`) and the Boost question (`06`). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CopyMenuTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private Transfers queue;
    private Activity activity;

    @Before public void begin()
    {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit().clear().commit();
        queue = TransferScenes.empty(RuntimeEnvironment.getApplication(), folder.getRoot());
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
    }

    @After public void end()
    {
        TransferScenes.none();
    }

    /** A file on a connection: only what the menu reads of it is real. */
    static final class Remote extends JavaFile2
    {
        private final Uri address;
        private final boolean directory;
        private final long size;

        Remote(String address, boolean directory, long size)
        {
            super(new File(Uri.parse(address).getPath()));
            this.address = Uri.parse(address);
            this.directory = directory;
            this.size = size;
        }

        @Override public Uri getUri()
        {
            return address;
        }

        @Override public String getName()
        {
            return address.getLastPathSegment();
        }

        @Override public boolean isDirectory()
        {
            return directory;
        }

        @Override public long length()
        {
            return size;
        }
    }

    private static MetaFile2 file(String address, long size)
    {
        return new Remote(address, false, size);
    }

    @Test public void theItemSaysWhereItGoesAndHowBigItIs()
    {
        CopyMenu menu = new CopyMenu(activity);
        MetaFile2 episode = file("smb://nas/tv/Marshals/Marshals.S01E05.mkv", 2_100_000_000L);
        assertEquals("Copy to this device\nTo This device › TV Shows · 2.1 GB",
                     menu.item(episode, null, Collections.emptyList()));
        MetaFile2 film = file("smb://nas/films/The Salt Road (2023).mkv", 14_800_000_000L);
        assertEquals("Copy to this device\nTo This device › Movies · 14.8 GB",
                     menu.item(film, null, Collections.emptyList()));
        assertEquals("a folder nothing is known of may hold either",
                     "Copy to this device\nTo your Movies and TV Shows folders",
                     menu.item(new Remote("smb://nas/films", true, 0), null, Collections.emptyList()));
    }

    @Test public void itIsNotOfferedForWhatIsHereOrOnItsWay()
    {
        CopyMenu menu = new CopyMenu(activity);
        List<com.archos.mediacenter.video.browser.adapters.object.Base> none = Collections.emptyList();
        assertNull("a file on this device", menu.item(new JavaFile2(new File("/storage/emulated/0/Movies/a.mkv")),
                                                      null, none));
        assertNull("not a video", menu.item(file("smb://nas/films/notes.txt", 10), null, none));
        TransferScenes.put(queue, "salt", "The Salt Road", "Seedbox", false, 10);
        assertNull("on its way already", menu.item(file("smb://nas/films/salt.mkv", 10), null, none));
    }

    @Test public void theRowsPillFollowsTheCopy()
    {
        Transfer copy = TransferScenes.put(queue, "salt", "The Salt Road", "Seedbox", false, 1000);
        Uri address = Uri.parse("smb://nas/films/salt.mkv");
        assertEquals("Waiting", CopyMenu.pill(address, false, queue.underWay()));
        copy.state = Transfer.State.COPYING;
        copy.done = 30;
        assertEquals("Copying · 3%", CopyMenu.pill(address, false, queue.underWay()));
        assertEquals("its folder says so too", "Copying", CopyMenu.pill(Uri.parse("smb://nas/films"), true,
                                                                        queue.underWay()));
        assertNull("a folder beside it doesn't", CopyMenu.pill(Uri.parse("smb://nas/fil"), true, queue.underWay()));
        copy.state = Transfer.State.FINISHED;
        assertNull(CopyMenu.pill(address, false, queue.underWay()));
    }

    @Test public void startingACopySaysSoAndUndoTakesItBack() throws Exception
    {
        CopyMenu menu = new CopyMenu(activity);
        menu.start(file("smb://nas/tv/Marshals/Marshals.S01E05.mkv", 2_100_000_000L), null, one -> null);
        assertEquals(1, queue.all().size());
        Dialog dialog = ShadowDialog.getLatestDialog();
        View notice = dialog.getWindow().getDecorView();
        TextView title = notice.findViewWithTag("undo.notice.title");
        assertTrue(title.getText().toString(), title.getText().toString().startsWith("Copying Marshals"));
        assertEquals(" to this device",
                     ((TextView) notice.findViewWithTag("undo.notice.ending")).getText().toString());
        assertEquals("Follow it in Files › Transfers.",
                     ((TextView) notice.findViewWithTag("undo.notice.more")).getText().toString());
        View understood = notice.findViewWithTag("undo.notice.understood");
        assertTrue("an accidental OK never undoes it", understood.isFocused());
        picture(dialog, "transfers-02-notice");
        notice.findViewWithTag("undo.notice.undo").performClick();
        assertTrue("taken back", queue.all().isEmpty());
    }

    @Test public void playDuringABoostAsksOnceAndPlaysEitherWay() throws Exception
    {
        List<String> played = new ArrayList<>();
        assertEquals("nothing is boosted", false, BoostQuestion.asked(activity, () -> played.add("at once")));
        TransferScenes.put(queue, "salt", "The Salt Road", "Seedbox", false, 1000);
        TransferScenes.boosting(queue, "salt");
        assertTrue(BoostQuestion.asked(activity, () -> played.add("slowed")));
        Dialog question = ShadowDialog.getLatestDialog();
        View asked = question.getWindow().getDecorView();
        assertTrue("the gentle answer has the focus", asked.findViewWithTag("boost.slow").isFocused());
        picture(question, "transfers-06-boost");
        assertTrue("nothing plays before the answer", played.isEmpty());
        asked.findViewWithTag("boost.slow").performClick();
        assertTrue(TransferScenes.slowed(queue));
        assertTrue(BoostQuestion.asked(activity, () -> played.add("boosted")));
        ShadowDialog.getLatestDialog().getWindow().getDecorView().findViewWithTag("boost.keep").performClick();
        assertEquals(false, TransferScenes.slowed(queue));
        assertEquals(List.of("slowed", "boosted"), played);
    }

    private static void picture(Dialog dialog, String name) throws Exception
    {
        View view = dialog.getWindow().getDecorView();
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int width = dialog.getWindow().getAttributes().width;
        view.measure(width > 0 ? View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY) : free, free);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        placeWords(view);
        PreviewPagesTest.capture(view, name);
    }

    /** One line of words centred in a button finds its place just before the first drawing. */
    private static void placeWords(View view)
    {
        if (view instanceof TextView)
        {
            ((TextView) view).onPreDraw();
        }
        if (view instanceof ViewGroup)
        {
            for (int index = 0; index < ((ViewGroup) view).getChildCount(); index++)
            {
                placeWords(((ViewGroup) view).getChildAt(index));
            }
        }
    }
}
