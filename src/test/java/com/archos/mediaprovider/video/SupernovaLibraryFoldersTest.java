package com.archos.mediaprovider.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** R382: asked about many files, the library's chosen folders are looked at once each, and the answer is the same. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class SupernovaLibraryFoldersTest
{
    private static final Set<String> ROOTS =
        Set.of("file:///storage/ABCD-1234/Films", "smb://nas/films", "smb://nas/tv/", "sftp://box:22/media/one.mkv",
               "smb://attic");
    private static final Set<String> LEFT_OUT =
        Set.of("smb://nas/films/Kids", "file:///storage/ABCD-1234/Films/Extras/one.mkv", "smb://nas/tv/A%20Show");
    private static final Set<String> OFF = Set.of("smb://attic", "sftp://box:22/media");

    private Context app;
    private SharedPreferences settings;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        settings = PreferenceManager.getDefaultSharedPreferences(app);
        settings.edit().clear().putBoolean("supernova_onboarding_complete", true).commit();
    }

    private void choose(boolean chosen)
    {
        settings.edit()
            .putBoolean("supernova_library_policy_initialized", chosen)
            .putStringSet("supernova_library_roots", ROOTS)
            .putStringSet("supernova_library_exclusions", LEFT_OUT)
            .putStringSet(SupernovaLibraryPolicy.CONNECTIONS_OFF, OFF)
            .commit();
    }

    /** One file by itself, as it was worked out for each file up to 0.161. */
    private boolean alone(Uri file)
    {
        String key = SupernovaLibraryPolicy.canonical(file);
        for (Set<String> out : Arrays.asList(LEFT_OUT, OFF))
        {
            if (out.stream().anyMatch(one -> SupernovaLibraryPolicy.contains(one, key)))
            {
                return true;
            }
        }
        return settings.getBoolean("supernova_library_policy_initialized", false)
            && ROOTS.stream().noneMatch(one -> SupernovaLibraryPolicy.contains(one, key));
    }

    private void same(SupernovaLibraryPolicy.Folders folders, String path)
    {
        Uri file = Uri.parse(path);
        boolean alone = alone(file);
        assertEquals(path, alone, folders.excluded(file));
        assertEquals("asked again: " + path, alone, folders.excluded(file));
        assertEquals("one by one: " + path, alone, SupernovaLibraryPolicy.excluded(app, file));
    }

    @Test
    public void theAnswerForEachFileIsTheOneItHadByItself()
    {
        List<String> files = Arrays.asList(
            "/storage/ABCD-1234/Films/Lantern (2001).mkv", "/storage/ABCD-1234/Films/Extras/one.mkv",
            "/storage/ABCD-1234/Films/Extras/two.mkv", "/storage/ABCD-1234/Films/Extras/one.mkv.mkv",
            "file:///storage/ABCD-1234/Films/Lantern.mkv", "/storage/ABCD-1234/Films 2/Lantern.mkv",
            "/storage/ABCD-1234/Films", "/storage/ABCD-1234/one.mkv", "/one.mkv", "one.mkv", "smb://nas/films/one.mkv",
            "smb://NAS/films/one.mkv", "SMB://nas/films/one.mkv", "smb://nas/films/Kids/one.mkv",
            "smb://nas/films/Kids/Two/one.mkv", "smb://nas/films/Kids.mkv", "smb://nas/films/Kids", "smb://nas/one.mkv",
            "smb://nas/films/a/../Kids/one.mkv", "smb://nas/films/./one.mkv", "smb://nas/tv/A%20Show/one.mkv",
            "smb://nas/tv/A Show/one.mkv", "smb://nas/tv/Another/one.mkv", "smb://nas/tv", "sftp://box:22/media/one.mkv",
            "sftp://box:22/media/two.mkv", "sftp://box:2222/media/one.mkv", "sftp://someone@box:22/media/one.mkv",
            "smb://attic/any/one.mkv", "smb://attic", "http://nas/films/one.mkv?from=smb://nas/films/two.mkv",
            "smb://nas/films/What%2FIf/one.mkv", "smb://nas/films/Kids%2FTwo.mkv", "smb://nas/films/one.mkv#Kids/x",
            "smb://nas/films/one.mkv?a/b", "upnp://1234/0$1/2", "content://media/external/video/7", "");
        for (boolean chosen : new boolean[] {true, false})
        {
            choose(chosen);
            SupernovaLibraryPolicy.Folders folders = new SupernovaLibraryPolicy.Folders(app);
            for (String file : files)
            {
                same(folders, file);
            }
        }
    }

    @Test
    public void soItIsForAddressesOfEveryShape()
    {
        choose(true);
        String[] servers = {"smb://nas", "smb://nas:445", "smb://attic", "sftp://box:22", "file://", "", "SMB://Nas"};
        String[] folderNames = {"films", "tv", "Kids", "A%20Show", "A Show", "media", "storage", "ABCD-1234", "Films",
                                "Extras", "..", ".", "", "x%2Fy", "é", "a?b", "a#b"};
        // No file is ever called "..".
        String[] names = {"one.mkv", "Kids", "Kids%2Fone.mkv", "films", "é.mkv", "one.mkv?a/b", "one#two.mkv"};
        SupernovaLibraryPolicy.Folders folders = new SupernovaLibraryPolicy.Folders(app);
        Random random = new Random(382);
        int out = 0;
        for (int turn = 0; turn < 20_000; turn++)
        {
            StringBuilder path = new StringBuilder(servers[random.nextInt(servers.length)]);
            for (int folder = random.nextInt(5); folder > 0; folder--)
            {
                path.append('/').append(folderNames[random.nextInt(folderNames.length)]);
            }
            path.append('/').append(names[random.nextInt(names.length)]);
            Uri file = Uri.parse(path.toString());
            boolean alone = alone(file);
            out += alone ? 1 : 0;
            assertEquals(path.toString(), alone, folders.excluded(file));
        }
        assertTrue("both answers were seen: " + out, out > 500 && out < 19_500);
    }

    @Test
    public void untilSetUpIsFinishedNothingBelongsToTheLibrary()
    {
        Uri file = Uri.parse("smb://nas/films/one.mkv");
        settings.edit().putBoolean("supernova_onboarding_complete", false).commit();
        assertTrue(new SupernovaLibraryPolicy.Folders(app).excluded(file));
        assertTrue(SupernovaLibraryPolicy.excluded(app, file));
        assertFalse("no file at all", SupernovaLibraryPolicy.excluded(app, null));
        assertFalse(new SupernovaLibraryPolicy.Folders(app).excluded(null));
        settings.edit().putBoolean("supernova_onboarding_complete", true)
            .putStringSet("supernova_library_roots", Collections.emptySet()).commit();
        assertFalse("no folder was chosen yet", new SupernovaLibraryPolicy.Folders(app).excluded(file));
    }
}
