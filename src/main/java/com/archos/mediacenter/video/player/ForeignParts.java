package com.archos.mediacenter.video.player;

import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.MediaUtils;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The lines in another language that the chosen subtitle leaves out (#191): from a foreign-parts file beside the
 * video, or one Supernova downloaded, or a forced track inside the video. A line the chosen subtitle translates
 * already isn't said a second time. Off the main thread.
 */
final class ForeignParts
{
    /** What the viewer reads now: a file's path, or which of the tracks inside the video, from 0. */
    static final class Chosen
    {
        final String path;
        final int inside;
        final String language;

        Chosen(String path, int inside, String language)
        {
            this.path = path;
            this.inside = inside;
            this.language = language;
        }
    }

    /** "[speaking Spanish]" and "(in French)" say that something is said, not what. */
    private static final Pattern ONLY_A_NOTE = Pattern.compile("(?s)\\s*([\\[(].*[\\])]|♪.*)\\s*");
    private static final int MOST_LINES = 400;

    private ForeignParts()
    {
    }

    /** {@code chosen} null: no subtitle is on, and a foreign-parts file still has its lines, unless all are off. */
    static List<ForeignPartsOverlay.Cue> of(Context context, Uri video, Chosen chosen)
    {
        if (chosen == null && ShowSubtitles.none(PreferenceManager.getDefaultSharedPreferences(context)))
        {
            return List.of();
        }
        boolean local = video.getScheme() == null || "file".equals(video.getScheme());
        File beside = local ? ForeignPartsOverlay.find(new File(video.getPath())) : null;
        File found = beside != null ? beside : downloaded(context, video);
        MatroskaLines inside = chosen == null ? null : inside(context, video);
        try
        {
            if (found != null)
            {
                if (chosen == null)
                {
                    return ForeignPartsOverlay.lines(found);
                }
                if (chosen.path != null && Uri.decode(chosen.path).endsWith(found.getName()))
                {
                    return List.of();
                }
                return leftOut(ForeignPartsOverlay.lines(found), said(inside, chosen));
            }
            return inside == null ? List.of() : inside(inside, chosen);
        }
        catch (IOException | RuntimeException unreadable)
        {
            Diagnostics.error("foreign_parts_unreadable", unreadable);
            return List.of();
        }
    }

    private static File downloaded(Context context, Uri video)
    {
        File own = MediaUtils.getSubsDir(context);
        String name = video.getLastPathSegment();
        return own == null || name == null ? null : ForeignPartsOverlay.find(own, new File(name).getName());
    }

    private static MatroskaLines inside(Context context, Uri video)
    {
        String name = String.valueOf(video.getLastPathSegment()).toLowerCase(java.util.Locale.ROOT);
        if (!name.endsWith(".mkv"))
        {
            return null;
        }
        try
        {
            return MatroskaLines.open(FileWindow.of(context, video));
        }
        catch (IOException | RuntimeException unreadable)
        {
            Diagnostics.error("foreign_parts_index_unreadable", unreadable);
            return null;
        }
    }

    /** The forced track of the language that is being read, where there is one and it isn't the chosen one. */
    static List<ForeignPartsOverlay.Cue> inside(MatroskaLines file, Chosen chosen) throws IOException
    {
        List<MatroskaLines.Track> tracks = file.subtitles();
        MatroskaLines.Track read =
            chosen.inside >= 0 && chosen.inside < tracks.size() ? tracks.get(chosen.inside) : null;
        if (read != null && read.isForeignParts())
        {
            return List.of();
        }
        String language = code(read != null ? read.language : chosen.language);
        for (MatroskaLines.Track track : tracks)
        {
            if (!track.isForeignParts() || !track.isText() || !code(track.language).equals(language))
            {
                continue;
            }
            List<MatroskaLines.Place> places = file.places(track);
            List<ForeignPartsOverlay.Cue> lines = new ArrayList<>();
            for (MatroskaLines.Place place : places.subList(0, Math.min(places.size(), MOST_LINES)))
            {
                String words = file.words(track, place);
                if (!words.isEmpty())
                {
                    lines.add(new ForeignPartsOverlay.Cue(place.start, place.end, words));
                }
            }
            Said said = said(file, chosen);
            // A chosen track that can't be looked at might say them all: better left out than said twice.
            return said == null ? List.of() : leftOut(lines, said);
        }
        return List.of();
    }

    /** What the chosen subtitle says between two moments; "" for nothing. */
    interface Said
    {
        String between(long start, long end) throws IOException;
    }

    /** Null when the chosen subtitle can't be looked at. */
    private static Said said(MatroskaLines inside, Chosen chosen)
    {
        if (chosen.path != null)
        {
            File file = new File(String.valueOf(Uri.parse(chosen.path).getPath()));
            if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".srt") || !file.canRead())
            {
                return null;
            }
            List<ForeignPartsOverlay.Cue> lines = ForeignPartsOverlay.lines(file);
            return (start, end) -> {
                StringBuilder words = new StringBuilder();
                for (ForeignPartsOverlay.Cue line : lines)
                {
                    words.append(covers(line.start, line.end, start, end) ? line.words + "\n" : "");
                }
                return words.toString().trim();
            };
        }
        if (inside == null || chosen.inside < 0 || chosen.inside >= inside.subtitles().size())
        {
            return null;
        }
        MatroskaLines.Track track = inside.subtitles().get(chosen.inside);
        List<MatroskaLines.Place> places = inside.places(track);
        if (places.isEmpty())
        {
            return null;
        }
        return (start, end) -> {
            StringBuilder words = new StringBuilder();
            for (MatroskaLines.Place place : places)
            {
                if (covers(place.start, place.end, start, end))
                {
                    words.append(track.isText() ? inside.words(track, place) : "…").append('\n');
                }
            }
            return words.toString().trim();
        };
    }

    /** {@code said} null: nothing is known of the chosen subtitle, and every line is kept. */
    static List<ForeignPartsOverlay.Cue> leftOut(List<ForeignPartsOverlay.Cue> lines, Said said) throws IOException
    {
        if (said == null)
        {
            return lines;
        }
        List<ForeignPartsOverlay.Cue> kept = new ArrayList<>();
        for (ForeignPartsOverlay.Cue line : lines)
        {
            String already = said.between(line.start, line.end);
            if (already.isEmpty() || ONLY_A_NOTE.matcher(already).matches())
            {
                kept.add(line);
            }
        }
        return kept;
    }

    /** At the same time, for at least half of the shorter of the two. */
    private static boolean covers(long oneStart, long oneEnd, long otherStart, long otherEnd)
    {
        long shared = Math.min(oneEnd, otherEnd) - Math.max(oneStart, otherStart);
        long shorter = Math.min(oneEnd - oneStart, otherEnd - otherStart);
        return shared > 0 && shared * 2 >= shorter;
    }

    private static String code(String language)
    {
        return new TrackPreference(language, "", "", false, false).language;
    }
}
