package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.net.Uri;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R14 (DIAGNOSTICS_0158_19; BRIEF_0158_E §1.3), from the owner's broken state with made-up names: one seedbox
 * connection with two "media" folder records, one holding the titles and one empty (also in the backup); the repair
 * said "missing 182, tidied 0" every run, though the titles play. Titles stored under the empty record whose stored
 * size was out of date were never found (name and size had to agree), so they stayed "missing" and kept the empty
 * record alive. Fails before (no move, 3 missing, nothing tidied); passes after (one record left, none missing).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class R14SelfRepairTest
{
    private static final Uri MEDIA = Uri.parse("sftp://viewer@box.example/home/viewer/media");
    private static final Uri EMPTY = Uri.parse("sftp://viewer@box.example/media");

    private static FolderRelink.Stored stored(long id, String name, long size)
    {
        return new FolderRelink.Stored(id, EMPTY + "/" + name, size);
    }

    private static Map<Uri, List<FolderRelink.Found>> listings()
    {
        Map<Uri, List<FolderRelink.Found>> listings = new HashMap<>();
        listings.put(MEDIA, new ArrayList<>(Arrays.asList(
            new FolderRelink.Found(Uri.parse(MEDIA + "/TV/Made.Up.Show.S01E01.1080p.mkv"), 1_400_000_000L),
            new FolderRelink.Found(Uri.parse(MEDIA + "/TV/Made.Up.Show.S01E02.1080p.mkv"), 1_300_000_000L),
            new FolderRelink.Found(Uri.parse(MEDIA + "/Films/A.Made.Up.Film.2024.2160p.mkv"), 9_000_000_000L))));
        listings.put(EMPTY, new ArrayList<>());
        return listings;
    }

    /** Stored with sizes the library never learnt (0) or that changed since (a re-download). */
    private static List<FolderRelink.Stored> rows()
    {
        return Arrays.asList(stored(1, "Made.Up.Show.S01E01.1080p.mkv", 0),
                             stored(2, "Made.Up.Show.S01E02.1080p.mkv", 1_299_999_000L),
                             stored(3, "A.Made.Up.Film.2024.2160p.mkv", 0));
    }

    @Test
    public void fromTheBrokenStateOneRecordIsLeftAndNothingIsMissing()
    {
        FolderRelink.Plan plan = FolderRelink.plan(Arrays.asList(MEDIA, EMPTY), listings(), rows());
        assertEquals("every title found again in the folder that holds them", 3, plan.moves.size());
        assertTrue("none missing: they play", plan.missing.isEmpty());
        assertEquals("the empty record is tidied: one record left", Collections.singletonList(EMPTY), plan.tidy);
    }

    @Test
    public void aSecondFolderWithFilesButNoVideosIsTidied()
    {
        // 0.158.21 report: the seedbox's second "media" answered with a few files that aren't videos, so it counted
        // as holding titles and was never tidied; the titles all live in the first.
        Map<Uri, List<FolderRelink.Found>> listings = listings();
        listings.put(EMPTY, new ArrayList<>(Arrays.asList(
            new FolderRelink.Found(Uri.parse(EMPTY + "/readme.txt"), 1_200L),
            new FolderRelink.Found(Uri.parse(EMPTY + "/Old/cover.jpg"), 80_000L))));
        List<FolderRelink.Stored> underMedia = Arrays.asList(
            new FolderRelink.Stored(1, MEDIA + "/TV/Made.Up.Show.S01E01.1080p.mkv", 1_400_000_000L),
            new FolderRelink.Stored(3, MEDIA + "/Films/A.Made.Up.Film.2024.2160p.mkv", 9_000_000_000L));
        FolderRelink.Plan plan = FolderRelink.plan(Arrays.asList(MEDIA, EMPTY), listings, underMedia);
        assertEquals("the folder with no videos is tidied", Collections.singletonList(EMPTY), plan.tidy);
        assertTrue(plan.missing.isEmpty());
        assertTrue("both titles are where they're stored", plan.present.containsAll(Arrays.asList(1L, 3L)));
    }

    @Test
    public void aRecordInsideAnotherOfTheSameConnectionIsMergedIntoIt()
    {
        Uri inner = Uri.parse(MEDIA + "/TV");
        Map<Uri, List<FolderRelink.Found>> listings = listings();
        listings.put(inner, new ArrayList<>(listings.get(MEDIA).subList(0, 2)));
        List<FolderRelink.Stored> rows = Arrays.asList(
            new FolderRelink.Stored(1, MEDIA + "/TV/Made.Up.Show.S01E01.1080p.mkv", 1_400_000_000L));
        FolderRelink.Plan plan = FolderRelink.plan(Arrays.asList(MEDIA, inner), listings, rows);
        assertEquals(Collections.singletonList(inner), plan.tidy);
        assertTrue(plan.moves.isEmpty());
        assertEquals(Collections.singletonList(1L), plan.present);
    }

    @Test
    public void aTitleIsMissingOnlyAfterLookingInEveryFolder()
    {
        List<FolderRelink.Stored> rows = Arrays.asList(stored(9, "Gone.Show.S02E09.mkv", 1_000L));
        FolderRelink.Plan cut = FolderRelink.plan(Arrays.asList(MEDIA, EMPTY), listings(), rows,
                                                  new HashSet<>(Collections.singletonList(MEDIA)));
        assertTrue("the listing stopped short: not counted missing yet", cut.missing.isEmpty());
        assertTrue("and its record is kept", cut.tidy.isEmpty());
        FolderRelink.Plan whole = FolderRelink.plan(Arrays.asList(MEDIA, EMPTY), listings(), rows);
        assertEquals(1, whole.missing.size());
    }

    @Test
    public void oneServerSpeltTwoWaysShowsOneFolder()
    {
        FilesPage.Connection a = new FilesPage.Connection("Seedbox", Uri.parse("sftp://viewer@box.example/"), true, 10,
                                                          0, "viewer", Arrays.asList(MEDIA));
        FilesPage.Connection b = new FilesPage.Connection("Seedbox", Uri.parse("sftp://viewer@box.example/"), true,
                                                          0, 0, "viewer",
                                                          Arrays.asList(Uri.parse(MEDIA + "/")));
        List<FilesPage.Connection> one = FilesPageData.byServer(Arrays.asList(a, b));
        assertEquals(1, one.size());
        assertEquals(1, one.get(0).folders.size());
    }
}
