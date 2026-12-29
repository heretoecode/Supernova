package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediaprovider.video.LibraryCount;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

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
        long basis = LibraryMark.with(BuildConfig.VERSION_CODE, count);
        basis = LibraryMark.with(basis, UserSwitch.settle(context));
        for (String part : asked)
        {
            basis = LibraryMark.with(basis, part);
        }
        basis = LibraryMark.with(basis, settings(PreferenceManager.getDefaultSharedPreferences(context)));
        basis = LibraryMark.with(basis, away(context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0)));
        basis = LibraryMark.with(basis, PreviewVariants.screen());
        return basis == UNKNOWN ? 1 : basis;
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
