package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.net.Uri;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * BRIEF_0158_D §1 (owner, 4 Dec 2026; RULES §24), from the owner's broken state, with made-up names: one SFTP
 * connection with two folder records, one holding the titles and one empty, and older titles stored under the empty
 * one (they opened to a black screen). The repair finds them again in the other folder, keeping each title (its id,
 * so its history and match), tidies the empty record away once, and sends a title that is nowhere to Missing files.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class SeedboxFoundAgainTest
{
    private static final Uri MEDIA = Uri.parse("sftp://viewer@seedbox.example/home/viewer/files");
    private static final Uri OLD = Uri.parse("sshj://viewer@seedbox.example:22/home/viewer/downloads/");
    private static final String NEW_DEXTER = MEDIA + "/TV/Dexter Resurrection/Dexter Resurrection S01E01.mkv";
    private static final String NEW_FILM = MEDIA + "/Films/The Long Walk (2025)/The Long Walk (2025).mkv";
    private static final String NEW_STICK = MEDIA + "/TV/Stick/Stick S01E01.mkv";

    private final List<Uri> folders = Arrays.asList(MEDIA, OLD);
    /** Stored under the old, empty folder (as on the Shield): Dexter and the film; Stick was added since. */
    private final FolderRelink.Stored dexter = new FolderRelink.Stored(
        11, "sshj://viewer@seedbox.example:22/home/viewer/downloads/TV/Dexter Resurrection/"
            + "Dexter Resurrection S01E01.mkv", 1_400_000_000L);
    private final FolderRelink.Stored film = new FolderRelink.Stored(
        12, "sshj://viewer@seedbox.example:22/home/viewer/downloads/The Long Walk (2025).mkv", 2_900_000_000L);
    private final FolderRelink.Stored gone = new FolderRelink.Stored(
        13, "sshj://viewer@seedbox.example:22/home/viewer/downloads/TV/MobLand/MobLand S02E09.mkv", 1_000_000_000L);
    private final FolderRelink.Stored stick = new FolderRelink.Stored(14, NEW_STICK, 1_200_000_000L);

    private Map<Uri, List<FolderRelink.Found>> listings()
    {
        Map<Uri, List<FolderRelink.Found>> listings = new HashMap<>();
        listings.put(MEDIA, new ArrayList<>(Arrays.asList(
            new FolderRelink.Found(Uri.parse(NEW_DEXTER), 1_400_000_000L),
            new FolderRelink.Found(Uri.parse(NEW_FILM), 2_900_000_000L),
            new FolderRelink.Found(Uri.parse(NEW_STICK), 1_200_000_000L))));
        listings.put(OLD, new ArrayList<>());
        return listings;
    }

    @Test
    public void titlesStoredUnderTheEmptyFolderAreFoundAgainKeepingThemselves()
    {
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings(), Arrays.asList(dexter, film, gone, stick));
        assertEquals(2, plan.moves.size());
        FolderRelink.Move first = plan.moves.get(0);
        assertEquals("the same title moves: its id, so its history, progress and match, stay", 11, first.row().id());
        assertEquals("the same path inside the other folder", NEW_DEXTER, first.file().toString());
        assertEquals(MEDIA, first.to());
        assertEquals("else the same name and size, found once", NEW_FILM, plan.moves.get(1).file().toString());
        assertTrue("a title already under the folder with the files is left as it is",
                   plan.moves.stream().noneMatch(move -> move.row().id() == 14));
    }

    @Test
    public void aTitleThatIsNowhereGoesToMissingFiles()
    {
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings(), Arrays.asList(dexter, film, gone, stick));
        assertEquals(1, plan.missing.size());
        assertEquals(13, plan.missing.get(0).id());
    }

    @Test
    public void theEmptyFolderRecordIsTidiedOnlyWhenNoTitleIsLeftUnderIt()
    {
        FolderRelink.Plan withGone = FolderRelink.plan(folders, listings(), Arrays.asList(dexter, film, gone, stick));
        assertTrue("MobLand is still stored under it, so it stays for now", withGone.tidy.isEmpty());
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings(), Arrays.asList(dexter, film, stick));
        assertEquals(Arrays.asList(OLD), plan.tidy);
        assertEquals("Seedbox: an empty folder was tidied up · 2 titles found again",
                     FolderRelink.careLine("Seedbox", plan.tidy.size(), plan.moves.size()));
    }

    @Test
    public void anEmptyFolderThatNothingSupersedesIsKept()
    {
        Map<Uri, List<FolderRelink.Found>> listings = new HashMap<>();
        listings.put(OLD, new ArrayList<>());
        FolderRelink.Plan plan = FolderRelink.plan(Arrays.asList(OLD), listings, Arrays.asList(stick));
        assertTrue(plan.tidy.isEmpty());
        assertTrue(plan.moves.isEmpty());
        assertTrue(plan.missing.isEmpty());
    }

    @Test
    public void nothingChangesWhileTheConnectionCantBeReached()
    {
        Map<Uri, List<FolderRelink.Found>> listings = new HashMap<>();
        listings.put(MEDIA, null);
        listings.put(OLD, null);
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings, Arrays.asList(dexter, film, gone, stick));
        assertTrue(plan.moves.isEmpty() && plan.missing.isEmpty() && plan.tidy.isEmpty());
    }

    @Test
    public void aFolderThatCouldntBeListedIsKeptWhileTitlesWereStoredUnderIt()
    {
        Map<Uri, List<FolderRelink.Found>> listings = listings();
        listings.put(OLD, null);
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings, Arrays.asList(dexter, film, stick));
        assertEquals(2, plan.moves.size());
        assertTrue(plan.tidy.isEmpty());
        // R14 (0.158.20): once nothing is stored under it (the next run, after the moves), it goes.
        FolderRelink.Plan next = FolderRelink.plan(folders, listings, Arrays.asList(stick));
        assertEquals(Arrays.asList(OLD), next.tidy);
    }

    @Test
    public void aSecondRowAtTheNewAddressIsMergedKeepingTheWatchedOne()
    {
        FolderRelink.Stored copy = new FolderRelink.Stored(20, NEW_DEXTER, 1_400_000_000L);
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings(), Arrays.asList(dexter, film, stick, copy));
        assertEquals(Long.valueOf(20), plan.duplicates.get(11L));
        assertTrue("the stored title, with its history, is kept", FolderRelink.keepStored(1_700_000_000L, 0));
        assertFalse("unless the new row was played more recently", FolderRelink.keepStored(1_700_000_000L,
                                                                                            1_733_000_000L));
    }

    @Test
    public void theTwoSpellingsOfOneServerAreOneConnection()
    {
        Map<String, List<Uri>> grouped = FolderRelink.byConnection(Arrays.asList(MEDIA, OLD,
            Uri.parse("smb://nas.example/share"), Uri.parse("file:///storage/USB/Films")));
        assertEquals(2, grouped.size());
        assertEquals(folders, grouped.get(FolderRelink.connection(MEDIA)));
        assertNull(FolderRelink.folderOf(folders, "sftp://viewer@other.example/home/viewer/files/x.mkv"));
    }

    @Test
    public void openStepsNameTheFolderRecordByARedactedIdNeverTheAddress()
    {
        String id = SelfRepair.redacted(ConnectionIdentity.key(OLD));
        assertEquals(8, id.length());
        assertFalse(id.contains("seedbox"));
        Uri sameFolder = Uri.parse("sftp://seedbox.example/home/viewer/downloads");
        assertEquals(id, SelfRepair.redacted(ConnectionIdentity.key(sameFolder)));
    }

    @Test
    public void testSaysWhichFolderIsEmpty()
    {
        assertEquals("Connected · downloads (2) is empty", ConnectionCheck.answer(folders, Arrays.asList(
            ConnectionCheck.Folder.HOLDS_FILES, ConnectionCheck.Folder.EMPTY)));
        assertEquals("Connected", ConnectionCheck.answer(folders, Arrays.asList(
            ConnectionCheck.Folder.HOLDS_FILES, ConnectionCheck.Folder.HOLDS_FILES)));
        assertTrue(ConnectionCheck.answer(folders, Arrays.asList(
            ConnectionCheck.Folder.UNREACHABLE, ConnectionCheck.Folder.UNREACHABLE)).startsWith("Can't reach it"));
    }
}
