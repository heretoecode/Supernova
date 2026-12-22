package com.archos.mediacenter.video.player;

import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;

/**
 * Settings › Subtitles › Subtitles for the hard of hearing (owner, approved 27 Nov 2026; `settings-v3/tv/03`; built in
 * 0.160.2): with several subtitles in your language, take the ones with sounds and speaker names (Prefer), the ones
 * without (Avoid), or whichever comes first (Either, the default). It never leaves a video without subtitles.
 */
public final class HearingSubtitles
{
    public static final String KEY = "supernova_sdh_subtitles";
    public static final String PREFER = "prefer";
    public static final String AVOID = "avoid";
    public static final String EITHER = "either";
    public static final String[] VALUES = {PREFER, AVOID, EITHER};
    public static final String[] LABELS = {"Prefer", "Avoid", "Either"};
    /** A track called "English (SDH)" or "English for the hard of hearing" whose file doesn't mark it. */
    private static final Pattern NAMED =
        Pattern.compile("(?i)\\bSDH\\b|\\(\\s*(HI|CC)\\s*\\)|\\bhard of hearing\\b|\\bhearing[- ]impaired\\b");

    private HearingSubtitles()
    {
    }

    public static String choice(Context context)
    {
        return PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, EITHER);
    }

    /** True for a track with sounds and speaker names: marked so, called so, or a file named so. */
    static boolean hearing(VideoMetadata.SubtitleTrack track)
    {
        if (track == null)
        {
            return false;
        }
        int marks = VideoUtils.AV_DISPOSITION_HEARING_IMPAIRED | VideoUtils.AV_DISPOSITION_CAPTIONS;
        if ((track.disposition & marks) != 0 || track.name != null && NAMED.matcher(track.name).find())
        {
            return true;
        }
        if (!track.isExternal || track.path == null)
        {
            return false;
        }
        String file = track.path.substring(track.path.lastIndexOf('/') + 1);
        int dot = file.lastIndexOf('.');
        String name = dot > 0 ? file.substring(0, dot) : file;
        return SubtitleManager.isSubtitleHearingImpaired(name) || name.matches("(?i).*\\.sdh$");
    }

    /**
     * The track to show: {@code chosen} unless your choice asks for the other kind and one of the {@code others} (the
     * tracks in the same language, in the file's order) is that kind. Pure.
     */
    static Integer pick(String choice, Integer chosen, List<Integer> others, IntPredicate hearing)
    {
        if (chosen == null || !PREFER.equals(choice) && !AVOID.equals(choice))
        {
            return chosen;
        }
        boolean wanted = PREFER.equals(choice);
        if (hearing.test(chosen) == wanted)
        {
            return chosen;
        }
        for (Integer other : others)
        {
            if (hearing.test(other) == wanted)
            {
                return other;
            }
        }
        return chosen;
    }

    /**
     * Subtitles found online in the same order, with the preferred kind first (Prefer) or last (Avoid); one made for
     * this exact file stays at the top. Pure.
     */
    public static List<OpenSubtitlesSearchResult> order(String choice, List<OpenSubtitlesSearchResult> found)
    {
        List<OpenSubtitlesSearchResult> ordered = new ArrayList<>(found);
        if (PREFER.equals(choice) || AVOID.equals(choice))
        {
            boolean wanted = PREFER.equals(choice);
            ordered.sort((a, b) -> Integer.compare(place(a, wanted), place(b, wanted)));
        }
        return ordered;
    }

    private static int place(OpenSubtitlesSearchResult result, boolean wanted)
    {
        if (Boolean.TRUE.equals(result.getMoviehashMatch()))
        {
            return 0;
        }
        return Boolean.TRUE.equals(result.getHearingImpaired()) == wanted ? 1 : 2;
    }
}
