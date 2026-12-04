package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.net.Uri;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * BRIEF_0158_D §2 (owner, 4 Dec 2026; P59, RULES §24), from the owner's broken state: Only Fools and Horses episodes
 * matched as Surfside 6 and Step by Step. After the matcher fix the repair puts them right with no press (history
 * stays: it lives on the file); what it can't settle stays for Accept all best guesses, whose Undo restores the list
 * exactly.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class MatchRepairTest
{
    private static final String SHOW = "sftp://seedbox.example/media/TV/Only Fools and Horses/";
    private final MatchRepair.Title slowBus = new MatchRepair.Title(31, Uri.parse(SHOW
        + "Season 01/Only Fools and Horses - S01E05 - A Slow Bus to Chingford.mp4"), 901, 12, "Surfside 6");
    private final MatchRepair.Title friday = new MatchRepair.Title(32, Uri.parse(SHOW
        + "Season 03/Only Fools and Horses - S03E03 - Friday the 14th.mp4"), 902, 12, "Step by Step");
    private final MatchRepair.Title right = new MatchRepair.Title(33, Uri.parse(SHOW
        + "Season 01/Only Fools and Horses - S01E01 - Big Brother.mp4"), 903, 12, "Only Fools and Horses");
    private final MatchRepair.Title unmatched = new MatchRepair.Title(34, Uri.parse(
        "sftp://seedbox.example/media/Films/Blue Planet III (2026)/Blue.Planet.III.2026.1080p.mkv"), -1, -1, null);
    private final MatchRepair.Title noGuess = new MatchRepair.Title(35, Uri.parse(
        "sftp://seedbox.example/media/Other/VID_0001.mp4"), -1, -1, null);

    /** A library of matches the fakes change and put back. */
    private final Map<Long, String> library = new HashMap<>();

    private MatchRepair.Lookup fixedMatcher()
    {
        return title -> {
            String name = title.file().getLastPathSegment().startsWith("Only Fools") ? "Only Fools and Horses"
                : title.file().getLastPathSegment().startsWith("Blue") ? "Blue Planet III" : null;
            if (name == null)
                return null;
            return found(title, name);
        };
    }

    private MatchRepair.Found found(MatchRepair.Title title, String name)
    {
        return new MatchRepair.Found()
        {
            @Override public String name()
            {
                return name;
            }

            @Override public boolean save()
            {
                library.put(title.id(), name);
                return true;
            }
        };
    }

    private MatchRepair.Matches matches()
    {
        return new MatchRepair.Matches()
        {
            @Override public Object snapshot(MatchRepair.Title title)
            {
                return library.containsKey(title.id()) ? library.get(title.id()) : "none";
            }

            @Override public boolean restore(MatchRepair.Title title, Object snapshot)
            {
                if ("none".equals(snapshot))
                    library.remove(title.id());
                else
                    library.put(title.id(), (String) snapshot);
                return true;
            }
        };
    }

    @Test
    public void theWronglyMatchedEpisodesAreFoundForRepairAndTheRightOneIsNot()
    {
        List<MatchRepair.Title> found = MatchRepair.toRepair(Arrays.asList(slowBus, friday, right, unmatched),
                                                             Collections.emptySet());
        assertEquals(Arrays.asList(slowBus, friday, unmatched), found);
        assertTrue("It's right keeps a title out",
                   MatchRepair.toRepair(Arrays.asList(slowBus), Collections.singleton("31")).isEmpty());
    }

    @Test
    public void theRepairPutsThemRightWithNoPress()
    {
        library.put(31L, "Surfside 6");
        library.put(32L, "Step by Step");
        List<Long> fixed = MatchRepair.repair(Arrays.asList(slowBus, friday), fixedMatcher());
        assertEquals(Arrays.asList(31L, 32L), fixed);
        assertEquals("Only Fools and Horses", library.get(31L));
        assertEquals("Only Fools and Horses", library.get(32L));
    }

    @Test
    public void aMatchThatDoesntAgreeWithTheNameIsNeverApplied()
    {
        library.put(31L, "Surfside 6");
        List<Long> fixed = MatchRepair.repair(Arrays.asList(slowBus), title -> found(title, "Step by Step"));
        assertTrue(fixed.isEmpty());
        assertEquals("Surfside 6", library.get(31L));
        assertFalse(MatchRepair.agrees(noGuess, "Anything"));
    }

    @Test
    public void acceptAllThenUndoRestoresTheListExactly()
    {
        library.put(31L, "Surfside 6");
        library.put(32L, "Step by Step");
        Map<Long, String> before = new HashMap<>(library);
        List<MatchRepair.Title> listed = new ArrayList<>(Arrays.asList(slowBus, friday, unmatched, noGuess));
        MatchRepair.Accepted accepted = MatchRepair.acceptAll(listed, fixedMatcher(), matches());
        assertEquals(Arrays.asList(31L, 32L, 34L), accepted.matched);
        assertEquals("Blue Planet III", library.get(34L));
        assertFalse("No guess yet stays listed", library.containsKey(35L));
        assertEquals("3 titles matched to their best guess", MatchRepair.notice(accepted.matched.size()));
        assertEquals(3, MatchRepair.undo(accepted, matches()));
        assertEquals(before, library);
    }
}
