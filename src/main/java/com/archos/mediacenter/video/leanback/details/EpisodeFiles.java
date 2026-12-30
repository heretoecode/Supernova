package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.net.Uri;
import android.text.format.Formatter;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.CopyRows;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.SharedMetadata;
import com.archos.mediacenter.video.leanback.TrackFacts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * A show's or a season's Technical information (DETAILS.md › Details tab; #318, owner, 27 Dec 2026): its episodes'
 * files summed up, the most common first.
 */
final class EpisodeFiles
{
    private static final Pattern SEASON = Pattern.compile("(?i)(season|series|specials)[ ._-]*\\d*");

    private EpisodeFiles()
    {
    }

    /** Every value the files have, the one most of them have first; the earlier first where they are even. Pure. */
    static Map<String, Integer> counted(List<Entry> files, Function<Entry, List<String>> values)
    {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Entry file : files)
        {
            for (String value : new LinkedHashSet<>(values.apply(file)))
            {
                if (!value.isEmpty())
                {
                    counts.merge(value, 1, Integer::sum);
                }
            }
        }
        List<Map.Entry<String, Integer>> ordered = new ArrayList<>(counts.entrySet());
        ordered.sort((a, b) -> b.getValue() - a.getValue());
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> each : ordered)
        {
            result.put(each.getKey(), each.getValue());
        }
        return result;
    }

    /** As the page's other long lists: at most two, then a count. */
    private static String named(Set<String> values)
    {
        return DetailsKindFacts.longList(new ArrayList<>(values));
    }

    static String resolution(List<Entry> files)
    {
        return named(counted(files, file -> List.of(file.resolution)).keySet());
    }

    /** "1080p HEVC · 14 episodes, and 2 more": what most of them are, and how many other kinds there are. */
    static String video(List<Entry> files)
    {
        Map<String, Integer> kinds = counted(files, file -> List.of((file.resolution + " " + codec(file)).trim()));
        if (kinds.isEmpty())
        {
            return "";
        }
        Map.Entry<String, Integer> most = kinds.entrySet().iterator().next();
        String first = most.getKey() + " · " + SharedMetadata.count(most.getValue(), "episode");
        return kinds.size() == 1 ? first : first + ", and " + (kinds.size() - 1) + " more";
    }

    /** "HEVC" of "HEVC/H.265": one name each, so the row holds the rest. */
    private static String codec(Entry file)
    {
        int slash = file.codec.indexOf('/');
        return slash > 0 ? file.codec.substring(0, slash) : file.codec;
    }

    /** A file that has been looked into and has none is SDR; one that hasn't says nothing. */
    static String range(List<Entry> files)
    {
        return named(counted(files, file -> List.of(!file.hdr.isEmpty() ? file.hdr : file.looked() ? "SDR" : ""))
                         .keySet());
    }

    static String frameRate(List<Entry> files)
    {
        String rates = named(counted(files, file -> TrackFacts.part(file.tracks, TrackFacts.FRAME_RATE)).keySet());
        return rates.isEmpty() ? "" : rates + " fps";
    }

    static String languages(List<Entry> files, int part)
    {
        return named(counted(files, file -> {
            List<String> names = new ArrayList<>();
            for (String code : TrackFacts.part(file.tracks, part))
            {
                names.add(SharedMetadata.languageName(code));
            }
            return names;
        }).keySet());
    }

    /** "Average 493 MB · total 9.9 GB"; while some sizes aren't known, only "At least 9.9 GB". */
    static String size(Context context, List<Entry> files)
    {
        Map<Long, Long> sizes = new HashMap<>();
        for (Entry file : files)
        {
            sizes.put(((Episode) file.media).getId(), file.bytes);
        }
        long total = 0;
        for (long size : sizes.values())
        {
            total += size;
        }
        if (total <= 0)
        {
            return "";
        }
        return sizes.containsValue(0L) ? "At least " + Formatter.formatShortFileSize(context, total)
            : "Average " + Formatter.formatShortFileSize(context, total / sizes.size()) + " · total "
                + Formatter.formatShortFileSize(context, total);
    }

    /** A film's or an episode's: "USB drive · Movies". */
    static String location(Context context, Uri file)
    {
        return file == null ? ""
            : SharedMetadata.join(CopyRows.places(context, List.of(file)).get(0), folder(file, true));
    }

    /** "USB drive · Harbour Lights": where each folder of it is, a show by its own folder, a season by the season's. */
    static String location(Context context, List<Entry> files, boolean season)
    {
        Map<String, Uri> folders = new LinkedHashMap<>();
        for (Entry file : files)
        {
            Uri uri = ((Episode) file.media).getFileUri();
            if (uri != null)
            {
                folders.putIfAbsent(CopyRows.drive(uri) + "\n" + folder(uri, season), uri);
            }
        }
        List<Uri> each = new ArrayList<>(folders.values());
        Set<String> places = new LinkedHashSet<>();
        List<String> names = CopyRows.places(context, each);
        for (int i = 0; i < each.size(); i++)
        {
            places.add(SharedMetadata.join(names.get(i), folder(each.get(i), season)));
        }
        return named(places);
    }

    /** The folder that holds a file; for a whole show the one above "Season 01". Pure. */
    static String folder(Uri file, boolean season)
    {
        List<String> path = file.getPathSegments();
        int at = path.size() - 2;
        if (!season && at > 0 && SEASON.matcher(path.get(at)).matches())
        {
            at--;
        }
        return at < 0 ? "" : path.get(at);
    }
}
