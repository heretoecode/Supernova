package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediaprovider.video.LibraryCount;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * #333: one number for all that the library is read from: the database's own count of changes, who is watching, the
 * folders and connections left out, the copies picked by hand, where each show was left, and which files are away. The
 * same number again, and reading the library again would give the same library.
 */
final class LibraryBasis
{
    /** Can't be told: the library is read. */
    static final long UNKNOWN = 0;

    private static final Set<String> SETTINGS = Set.of(
        ViewingHistory.TRACK, ViewingHistory.RESUME, SupernovaLibraryPolicy.CONNECTIONS_OFF,
        "supernova_library_roots", "supernova_library_exclusions", "supernova_library_policy_initialized",
        "supernova_onboarding_complete", "supernova_history_cleared", "supernova_positions_replaced_v2");
    private static final String JOURNEYS = "preview_journey41:";
    /** Kept for the player: no page asks for it. */
    private static final String ATTEMPTS = "preview_journey41:attempt:";
    private static final String PICKED = "preview_version_choice:";

    private LibraryBasis()
    {
    }

    /** Worker only. {@code asked} is how the library is read: its order, and what it leaves out. */
    static long of(Context context, String... asked)
    {
        long count = LibraryCount.of(context);
        if (count == LibraryCount.UNKNOWN)
        {
            return UNKNOWN;
        }
        Map<String, Long> parts = new LinkedHashMap<>();
        long how = 0;
        for (String part : asked)
        {
            how = LibraryMark.with(how, part);
        }
        parts.put("someone else is watching", LibraryMark.with(0, UserSwitch.settle(context)));
        parts.put("a setting, a place left or a copy picked changed",
                  LibraryMark.with(how, settings(PreferenceManager.getDefaultSharedPreferences(context))));
        parts.put("a connection or a file came or went",
                  away(context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0)));
        parts.put("the screen changed", LibraryMark.with(0, PreviewVariants.screen()));
        parts.put(CHANGED, count);
        long basis = BuildConfig.VERSION_CODE;
        for (long part : parts.values())
        {
            basis = LibraryMark.with(basis, part);
        }
        now = parts;
        return basis == UNKNOWN ? 1 : basis;
    }

    private static final String CHANGED = "the library itself changed";
    private static volatile Map<String, Long> now = Map.of();
    private static volatile Map<String, Long> read = Map.of();

    /** #338: what this read is for: whatever is not as it was at the last one, and what was going on. */
    static String trigger()
    {
        Map<String, Long> latest = now;
        Map<String, Long> last = read;
        read = latest;
        if (last.isEmpty())
        {
            return "the first since Supernova started";
        }
        List<String> why = new ArrayList<>();
        for (Map.Entry<String, Long> part : latest.entrySet())
        {
            if (!part.getValue().equals(last.get(part.getKey())))
            {
                why.add(part.getKey());
            }
        }
        if (why.contains(CHANGED) && PreviewLibraryScan.building())
        {
            why.set(why.indexOf(CHANGED), CHANGED + " (a scan was saving)");
        }
        return why.isEmpty() ? "nothing had changed" : String.join(", ", why);
    }

    /** Added up, so the order they come in makes no difference. */
    private static long settings(SharedPreferences settings)
    {
        long all = 0;
        for (Map.Entry<String, ?> one : settings.getAll().entrySet())
        {
            String name = one.getKey();
            boolean journey = name.startsWith(JOURNEYS) && !name.startsWith(ATTEMPTS);
            if (journey || name.startsWith(PICKED) || SETTINGS.contains(name))
            {
                all += LibraryMark.with(LibraryMark.with(0, name), one.getValue());
            }
        }
        return all;
    }

    private static long away(SharedPreferences health)
    {
        long all = 0;
        for (String name : health.getAll().keySet())
        {
            if (name.startsWith("offline:") || name.startsWith("media:"))
            {
                all += LibraryMark.with(0, name);
            }
        }
        return all;
    }
}
