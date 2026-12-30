package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.utils.VideoMetadata;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What a look into a file says of its tracks, in one short line kept with it: "23.976|en,fr|en" is its frame rate,
 * then the languages of its sound and of its subtitles. A show's Details page sums its episodes up from these (#318).
 */
public final class TrackFacts
{
    public static final int FRAME_RATE = 0;
    public static final int AUDIO = 1;
    public static final int SUBTITLES = 2;

    private TrackFacts()
    {
    }

    static String of(VideoMetadata file)
    {
        VideoMetadata.VideoTrack video = file.getVideoTrack();
        String rate = video == null || video.fpsScale <= 0 || video.fpsRate <= 0 ? ""
            : String.format(Locale.UK, "%.3f", video.fpsRate / (double) video.fpsScale);
        Set<String> sound = new LinkedHashSet<>();
        for (int i = 0; i < file.getAudioTrackNb(); i++)
        {
            VideoMetadata.AudioTrack track = file.getAudioTrack(i);
            add(sound, track == null ? null : track.language);
        }
        Set<String> words = new LinkedHashSet<>();
        for (int i = 0; i < file.getSubtitleTrackNb(); i++)
        {
            VideoMetadata.SubtitleTrack track = file.getSubtitleTrack(i);
            add(words, track == null ? null : track.language);
        }
        return line(rate, sound, words);
    }

    /** Pure. */
    static String line(String rate, Iterable<String> sound, Iterable<String> words)
    {
        return rate + "|" + String.join(",", sound) + "|" + String.join(",", words);
    }

    private static void add(Set<String> languages, String language)
    {
        String clean = language == null ? "" : language.replaceAll("[|,]", " ").trim();
        if (!clean.isEmpty())
        {
            languages.add(clean);
        }
    }

    /** One part of a file's line; empty for a file that hasn't been looked into, or that says nothing of it. Pure. */
    public static List<String> part(String line, int part)
    {
        String[] parts = line == null ? new String[0] : line.split("\\|", -1);
        List<String> values = new ArrayList<>();
        for (String value : parts.length <= part ? new String[0] : parts[part].split(","))
        {
            if (!value.isEmpty())
            {
                values.add(value);
            }
        }
        return values;
    }
}
