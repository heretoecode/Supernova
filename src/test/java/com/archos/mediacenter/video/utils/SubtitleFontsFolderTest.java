package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import androidx.preference.PreferenceManager;
import java.io.File;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Custom fonts folder: chosen with Settings' own folder picker and copied into the app's store. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class SubtitleFontsFolderTest
{
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void onlyTheFoldersOwnFontsAreCopiedAndKeptUpToDate() throws Exception
    {
        Context context = RuntimeEnvironment.getApplication();
        File folder = temporary.newFolder("Fonts");
        Files.writeString(new File(folder, "Handwriting.ttf").toPath(), "font");
        Files.writeString(new File(folder, "Notes.txt").toPath(), "not a font");
        assertTrue(new File(folder, "Old.otf").mkdir());
        assertNull("No folder chosen, no fonts for the player", SubtitleFontsFolderSync.getFontsStorePath(context));
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(VideoPreferencesCommon.KEY_SUBTITLE_FONTS_FOLDER_URI, folder.getPath())
            .commit();
        assertEquals(folder, SubtitleFontsFolderSync.chosenFolder(context));
        assertEquals(1, SubtitleFontsFolderSync.sync(context, folder));
        File store = SubtitleFontsFolderSync.getFontsStoreDir(context);
        File copy = new File(store, "Handwriting.ttf");
        assertEquals("font", Files.readString(copy.toPath()));
        assertEquals(store.getAbsolutePath(), SubtitleFontsFolderSync.getFontsStorePath(context));

        // Nothing changed: nothing is copied again.
        Object before = Files.getAttribute(copy.toPath(), "unix:ino");
        assertEquals(1, SubtitleFontsFolderSync.sync(context, folder));
        assertEquals(before, Files.getAttribute(copy.toPath(), "unix:ino"));

        // A font swapped for another: the store follows.
        assertTrue(new File(folder, "Handwriting.ttf").delete());
        Files.writeString(new File(folder, "Serif.TTC").toPath(), "another font");
        assertEquals(1, SubtitleFontsFolderSync.sync(context, folder));
        assertFalse(copy.exists());
        assertNotEquals(0, new File(store, "Serif.TTC").length());
    }

    @Test
    public void aFolderThatIsAwayLeavesTheCopiedFontsAlone() throws Exception
    {
        Context context = RuntimeEnvironment.getApplication();
        File folder = temporary.newFolder("Fonts");
        Files.writeString(new File(folder, "Sans.ttf").toPath(), "font");
        assertEquals(1, SubtitleFontsFolderSync.sync(context, folder));
        assertEquals(-1, SubtitleFontsFolderSync.sync(context, new File(temporary.getRoot(), "Unplugged")));
        assertTrue(new File(SubtitleFontsFolderSync.getFontsStoreDir(context), "Sans.ttf").isFile());
    }
}
