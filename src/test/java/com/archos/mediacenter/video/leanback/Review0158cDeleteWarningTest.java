package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The delete warning (LIBRARY.md › Delete warnings; RULES §7b): one file, two versions of a film, a show's episodes;
 * Keep focused first, the total and the button follow the ticks, "This can't be undone." only beside a focused Delete.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class Review0158cDeleteWarningTest
{
    private static DeleteWarning.File file(String name, String facts, long gb)
    {
        return new DeleteWarning.File(Uri.parse("smb://home-server/Films/" + name), name, facts, "Home server",
                                      gb * 1_000_000_000L);
    }

    private static DeleteWarning.File episode(int season, int number, long gb)
    {
        DeleteWarning.File episode = file("Tidelands.S0" + season + "E" + (number < 10 ? "0" : "") + number + ".mkv",
                                          "1080p", gb);
        episode.season = season;
        episode.episode = "S" + season + " E" + number + " · The Long Tide, part " + number;
        return episode;
    }

    private static DeleteWarning.Question films(boolean trakt, DeleteWarning.File... files)
    {
        return new DeleteWarning.Question("The Glass Orchard", false, Arrays.asList(files), List.of(), trakt, true);
    }

    private static String said(View root, String tag)
    {
        return ((TextView) root.findViewWithTag(tag)).getText().toString();
    }

    @Test
    public void words()
    {
        DeleteWarning.File one = file("The.Glass.Orchard.2025.2160p.mkv", "2160p · HDR10", 58);
        assertEquals("2160p · HDR10 · 58.0 GB · Home server", DeleteWarning.factsLine(one));
        assertEquals("S1 E3 · 1080p · 2.0 GB · Home server", DeleteWarning.factsLine(episode(1, 3, 2)));
        List<DeleteWarning.File> two = Arrays.asList(one, file("The.Glass.Orchard.2025.1080p.mkv", "1080p", 14));
        assertEquals("2 files · 72.0 GB", DeleteWarning.count(two));
        assertEquals("Delete 2 files", DeleteWarning.deleteWords(2, false));
        assertEquals("one of several", "Delete 1 file", DeleteWarning.deleteWords(1, false));
        assertEquals("Delete file", DeleteWarning.deleteWords(1, true));
        assertEquals("", DeleteWarning.size(0));
        assertEquals("700 MB", DeleteWarning.size(700_000_000L));
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void threeKindsRendered() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            FrameLayout page = new FrameLayout(host.get());
            page.setBackgroundColor(0xFF16181C);
            host.get().setContentView(page);
            List<Uri> deleted = new ArrayList<>();
            DeleteWarning.show(host.get(),
                               films(true, file("The.Glass.Orchard.2025.2160p.mkv", "2160p · HDR10 · Atmos", 58)),
                               answer -> answer.files().forEach(file -> deleted.add(file.uri)));
            Review0158Fixture.settle(page);
            Dialog dialog = ShadowDialog.getLatestDialog();
            View root = dialog.getWindow().getDecorView();
            assertTrue("Keep file focused first", root.findViewWithTag("delete.keep").isFocused());
            assertEquals(View.INVISIBLE, root.findViewWithTag("delete.undone").getVisibility());
            assertNotNull("Trakt's Clean Up row when connected", root.findViewWithTag("delete.cleanup.trakt"));
            Review0158Fixture.saveWithDialog(page, "0158c-delete-01-one-file");
            View delete = root.findViewWithTag("delete.confirm");
            delete.requestFocus();
            Review0158Fixture.settle(page);
            assertEquals(View.VISIBLE, root.findViewWithTag("delete.undone").getVisibility());
            Review0158Fixture.saveWithDialog(page, "0158c-delete-02-delete-focused");
            delete.performClick();
            assertEquals(1, deleted.size());

            DeleteWarning.show(host.get(),
                               films(false, file("The.Glass.Orchard.2025.2160p.mkv", "2160p · HDR10 · Atmos", 58),
                                     file("The.Glass.Orchard.2025.1080p.mkv", "1080p · SDR · 5.1", 14)),
                               answer -> {
                               });
            Review0158Fixture.settle(page);
            dialog = ShadowDialog.getLatestDialog();
            root = dialog.getWindow().getDecorView();
            assertEquals("Delete 2 files", ((TextView) root.findViewWithTag("delete.confirm")).getText().toString());
            root.findViewWithTag("delete.file:The.Glass.Orchard.2025.1080p.mkv").performClick();
            Review0158Fixture.settle(page);
            assertEquals("Delete 1 file", ((TextView) root.findViewWithTag("delete.confirm")).getText().toString());
            Review0158Fixture.saveWithDialog(page, "0158c-delete-03-versions");
            dialog.dismiss();

            List<DeleteWarning.File> episodes = new ArrayList<>();
            for (int season = 1; season <= 2; season++)
            {
                for (int number = 1; number <= 4; number++)
                {
                    episodes.add(episode(season, number, 2));
                }
            }
            DeleteWarning.File stranger = file("Tidelands.S02E05.mkv", "Tidelands.S02E05.mkv", 2);
            stranger.inLibrary = false;
            stranger.season = 2;
            stranger.episode = "S2 E5 · Episode 5";
            episodes.add(stranger);
            DeleteWarning.show(host.get(), new DeleteWarning.Question("Tidelands of the Northern Coast", true, episodes,
                                                                      List.of(), false, true),
                               answer -> {
                               });
            Review0158Fixture.settle(page);
            root = ShadowDialog.getLatestDialog().getWindow().getDecorView();
            assertEquals("Delete 9 files", ((TextView) root.findViewWithTag("delete.confirm")).getText().toString());
            assertNotNull("A file the library doesn't know has its pill",
                          root.findViewWithTag("delete.notInLibrary"));
            Review0158Fixture.saveWithDialog(page, "0158c-delete-04-show-episodes");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** `details-v3/tv/21`: the file's name has a line to itself, and no word is left alone on the next. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void oneFileReadsLineByLine() throws Exception
    {
        asked(films(true, file("The.Glass.Orchard.2025.2160p.UHD.BluRay.Remux.HDR.HEVC.Atmos-FIXTURE.mkv",
                               "4K · HDR10 · Dolby Atmos · 7.1", 58)), (page, root) -> {
            for (String line : new String[] {"delete.name", "delete.facts", "delete.companions"})
            {
                assertEquals(line, 1, ((TextView) root.findViewWithTag(line)).getLineCount());
            }
            assertEquals("4K · HDR10 · Dolby Atmos · 7.1 · 58.0 GB · Home server", said(root, "delete.facts"));
            assertEquals("Also remove it from your Trakt history",
                         said(root.findViewWithTag("delete.cleanup.trakt"), "label"));
        });
    }

    /** `details-v3/tv/28`: the earlier episodes that can go with one, stepped with Left and Right. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void earlierEpisodesCanGoWithOne() throws Exception
    {
        List<EarlierEpisodes.Episode> earlier = new ArrayList<>();
        for (int number = 1; number <= 10; number++)
        {
            earlier.add(new EarlierEpisodes.Episode(number, number != 7, List.of(episode(1, number, 2))));
        }
        DeleteWarning.Question question =
            new DeleteWarning.Question("Harbour Lights", false, List.of(episode(1, 11, 2)),
                                       EarlierEpisodes.steps(earlier), true, true);
        asked(question, (page, root) -> {
            assertEquals("Delete Harbour Lights?", said(root, "delete.heading"));
            assertEquals("S1 E11 · 1080p · 2.0 GB · Home server", said(root, "delete.facts"));
            assertTrue("Keep files focused first", root.findViewWithTag("delete.keep").isFocused());
            View row = root.findViewWithTag("delete.earlier");
            row.requestFocus();
            Review0158Fixture.saveWithDialog(page, "r396-delete-earlier-episodes");
            says(root, "Watched only · E1 – E10 except E7", "Deletes 10 files · 20.0 GB.", "Delete 10 files", "them");
            press(row, KeyEvent.KEYCODE_DPAD_RIGHT);
            says(root, "All earlier · E1 – E10", "Deletes 11 files · 22.0 GB.", "Delete 11 files", "them");
            press(row, KeyEvent.KEYCODE_DPAD_RIGHT);
            says(root, "All earlier · E1 – E10", "Deletes 11 files · 22.0 GB.", "Delete 11 files", "them");
            press(row, KeyEvent.KEYCODE_DPAD_LEFT);
            press(row, KeyEvent.KEYCODE_DPAD_LEFT);
            says(root, "None", "Deletes 1 file · 2.0 GB.", "Delete file", "it");
            assertEquals("Keep file", said(root, "delete.keep"));
            root.findViewWithTag("delete.confirm").performClick();
            assertEquals("only the one asked for", 1, answered.files().size());
            assertTrue("the folder's switch starts on", answered.deleteEmptyFolders());
            assertFalse(answered.clearHistory());
            assertFalse(answered.removeFromTrakt());
        });
    }

    private static void says(View root, String step, String total, String delete, String trakt)
    {
        assertEquals("‹  " + step + "  ›", said(root, "delete.earlier.value"));
        assertEquals(total, said(root, "delete.total"));
        assertEquals(delete, said(root, "delete.confirm"));
        assertEquals("Also remove " + trakt + " from your Trakt history",
                     said(root.findViewWithTag("delete.cleanup.trakt"), "label"));
    }

    private static void press(View row, int key)
    {
        assertTrue(row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
        assertTrue(row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key)));
    }

    /** The switch for the folder is only there where one could go. */
    @Test
    public void aFolderThatCannotGoIsNotOffered() throws Exception
    {
        asked(new DeleteWarning.Question("The Glass Orchard", false, List.of(file("The Glass Orchard.mkv", "", 0)),
                                         List.of(), false, false), (page, root) -> {
            assertNull(root.findViewWithTag("delete.cleanup.folder"));
            assertNull(root.findViewWithTag("delete.cleanup.trakt"));
            assertNotNull(root.findViewWithTag("delete.cleanup.history"));
            root.findViewWithTag("delete.confirm").performClick();
            assertFalse(answered.deleteEmptyFolders());
        });
    }

    private DeleteWarning.Answer answered;

    private void asked(DeleteWarning.Question question, BiConsumerThatThrows look) throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            FrameLayout page = new FrameLayout(host.get());
            page.setBackgroundColor(0xFF16181C);
            host.get().setContentView(page);
            DeleteWarning.show(host.get(), question, answer -> answered = answer);
            Review0158Fixture.settle(page);
            look.accept(page, ShadowDialog.getLatestDialog().getWindow().getDecorView());
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private interface BiConsumerThatThrows
    {
        void accept(View page, View warning) throws Exception;
    }
}
