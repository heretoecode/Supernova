package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.TextUtils;
import android.text.format.Formatter;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.details.PreviewMediaInfo;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.utils.VideoMetadata;
import java.util.*;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import org.json.JSONException;

/** Real indexed measurements only; unknown measurements sort after known values. */
public final class PreviewVariants {
    private static volatile Context policyContext;
    private static volatile PlaybackCompatibility compatibility;

    public static synchronized void initialize(Context context) {
        Context app = context.getApplicationContext();
        if (policyContext != app || compatibility == null) {
            policyContext = app;
            compatibility = PlaybackCompatibility.read(app);
        }
    }

    /** What this TV can show, as far as it says so: it decides which of a title's copies is the best one. */
    static String screen() {
        PlaybackCompatibility known = compatibility;
        return known == null ? "" : known.screen();
    }

    public static final Comparator<Video> BEST_FIRST =
        Comparator.comparingInt(PreviewVariants::availabilityRank)
            .thenComparingInt(video -> compatibility == null || compatibility.compatible(video) ? 0 : 1)
            .thenComparing(Comparator.comparingLong(PreviewVariants::quality).reversed())
            .thenComparing(Comparator
                    .comparingLong(
                        (Video v) -> v.getDurationMs() > 0 ? Math.max(0, v.getSize()) / v.getDurationMs() : 0)
                    .reversed())
            // Files › Transfers: of two copies alike, the one on this device plays, network or no network.
            .thenComparingInt(video -> video.isLocalFile() ? 0 : 1)
            .thenComparingLong(Video::getId);

    private static int availabilityRank(Video video) {
        Context c = policyContext;
        return c != null && LibraryHealth.state(c, video) != LibraryHealth.State.AVAILABLE ? 1 : 0;
    }

    private static long quality(Video video) {
        long pixels = (long) Math.max(0, video.getMeasuredWidth()) * Math.max(0, video.getMeasuredHeight());
        int transfer = video.getMetadata() != null && video.getMetadata().getVideoTrack() != null
            ? video.getMetadata().getVideoTrack().colorTrc
            : 0;
        long resolution = video.getMeasuredWidth() >= 3840 || video.getMeasuredHeight() >= 2160 ? 5
            : video.getMeasuredWidth() >= 1728 || video.getMeasuredHeight() >= 1040 ? 4
            : video.getMeasuredWidth() >= 1200 || video.getMeasuredHeight() >= 720 ? 3
            : pixels > 0 ? 2
                                                                                                : 0;
        String range = measuredRange(video);
        long bonus = compatibility == null ? (range.equals("Dolby Vision") || range.equals("HDR10+") ? 2
                                                     : range.equals("HDR (PQ)") || range.equals("HLG") ? 1
                                                                                                       : 0)
                                           : compatibility.hdrBonus(video, range);
        return (resolution * 3 + bonus) * 100000000L + pixels;
    }

    private static String measuredRange(Video video) {
        return video.getMetadata() != null && video.getMetadata().getVideoTrack() != null
            ? video.getMetadata().getVideoTrack().dynamicRange()
            : video.getPreviewDynamicRange();
    }

    public static String choiceKey(Video video) {
        if (video instanceof Movie && ((Movie) video).getOnlineId() > 0)
            return "movie:" + ((Movie) video).getOnlineId();
        if (video instanceof Episode && ((Episode) video).getOnlineId() > 0)
            return "episode:" + ((Episode) video).getOnlineId() + ":" + ((Episode) video).getSeasonNumber() + ":"
                + ((Episode) video).getEpisodeNumber();
        return "file:" + video.getFilePath();
    }

    public static void remember(Context context, Video video) {
        initialize(context);
        SharedPreferences prefs =
            PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor edit = prefs.edit().putString(
            "preview_version_choice:" + choiceKey(video),
            video.getId() + "|"
                + BrowserSelection.canonical(video.getFileUri()));
        String pending = prefs.getString(PortablePreferredVersions.PENDING, null);
        if (pending != null) {
            try {
                if (pending.length() > 4 * 1024 * 1024)
                    throw new JSONException("Pending choice exceeds size limit");
                edit.putString(
                    PortablePreferredVersions.PENDING, PortablePreferredVersions.supersede(pending, choiceKey(video)));
            } catch (JSONException invalid) {
                Diagnostics.event("version_pending_invalid");
            }
        }
        edit.apply();
    }

    private static boolean manuallySelected(Video video) {
        Context context = policyContext;
        if (context == null)
            return false;
        String selection = PreferenceManager.getDefaultSharedPreferences(context).getString(
            "preview_version_choice:" + choiceKey(video), "");
        // Hardly ever has a copy been picked by hand; only then is the file's address spelled out (R382).
        return !selection.isEmpty() && availabilityRank(video) == 0
            && selection.equals(video.getId() + "|" + BrowserSelection.canonical(video.getFileUri()));
    }

    /** J2: the copy picked by hand for this title, if it is among {@code variants} (available or not), else null. */
    public static Video pickedByHand(Context context, List<? extends Video> variants) {
        initialize(context);
        String picked = null;
        for (Video candidate : variants) {
            if (picked == null)
                picked = PreferenceManager.getDefaultSharedPreferences(context).getString(
                    "preview_version_choice:" + choiceKey(candidate), "");
            if (picked.equals(candidate.getId() + "|" + BrowserSelection.canonical(candidate.getFileUri())))
                return candidate;
        }
        return null;
    }

    /** J2: false when the library knows this copy's file is not there (or its drive or connection is away). */
    public static boolean reachable(Context context, Video video) {
        initialize(context);
        return availabilityRank(video) == 0;
    }

    public static Video resolve(Context context, Video requested) {
        initialize(context);
        PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
        if (snapshot == null)
            return requested;
        List<Video> variants = new ArrayList<>();
        for (Entry entry : snapshot.technical)
            if (entry.media instanceof Video && choiceKey((Video) entry.media).equals(choiceKey(requested)))
                variants.add((Video) entry.media);
        if (variants.isEmpty())
            return requested;
        return choose(context, variants);
    }

    /** Same persisted selection policy for native Details lists and snapshot entry routes. */
    public static Video choose(Context context, List<? extends Video> variants) {
        initialize(context);
        if (variants.isEmpty())
            return null;
        PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
        if (snapshot != null)
            for (Video video : variants)
                for (Entry entry : snapshot.technical) {
                    if (!(entry.media instanceof Video))
                        continue;
                    Video measured = (Video) entry.media;
                    if (video.getId() == measured.getId() && video.getSize() == entry.bytes
                        && Objects.equals(video.getFilePath(), measured.getFilePath())) {
                        if (measured.getMetadata() != null)
                            video.setMetadata(measured.getMetadata());
                        video.setPreviewDynamicRange(measured.getPreviewDynamicRange());
                        video.setPreviewDolbyVision(
                            measured.getPreviewDolbyVisionProfile(), measured.getPreviewDolbyVisionCompatibility());
                        break;
                    }
                }
        Video chosen = null;
        for (Video candidate : variants)
            if (manuallySelected(candidate)) {
                chosen = candidate;
                break;
            }
        if (chosen == null)
            chosen = Collections.min(variants, BEST_FIRST);
        restoreTitleResume(variants, chosen);
        return chosen;
    }

    public static String label(Video video) {
        int w = video.getMeasuredWidth(), h = video.getMeasuredHeight();
        String resolution = w > 0 && h > 0 ? w + " × " + h : "Resolution unavailable";
        return resolution + " · " + video.getFilenameNonCryptic();
    }

    /** Describe this physical encode using measured metadata, never the title or filename. */
    public static String fileBadge(Context context, Video video) {
        if (video == null)
            return "";
        String resolution = resolution(video);
        String range = dynamicRange(context, video);
        return resolution.isEmpty() ? range : range.isEmpty() ? resolution : resolution + " · " + range;
    }

    private static String resolution(Video video) {
        int width = video.getMeasuredWidth(), height = video.getMeasuredHeight();
        return width <= 0 || height <= 0 ? ""
            : width >= 3840 || height >= 2160 ? "4K"
            : width >= 1728 || height >= 1040 ? "1080p"
            : width >= 1200 || height >= 720 ? "720p"
                                                      : width + " × " + height;
    }

    /**
     * What tells files apart (RULES §7b): the first three this one has of resolution, HDR, sound and video codec, from
     * what the library put on it as it was read.
     */
    static String facts(Video video) {
        List<String> facts = new ArrayList<>(Arrays.asList(
            resolution(video), PlayWhichCopy.rangeName(dynamicRange(null, video, null)),
            PreviewMediaInfo.format(video.getCalculatedBestAudioFormat()),
            PreviewMediaInfo.format(video.getCalculatedVideoFormat())));
        facts.removeIf(String::isEmpty);
        return android.text.TextUtils.join(" · ", facts.subList(0, Math.min(3, facts.size())));
    }

    /** Reconstruct title-level position from persisted file history after any loader refresh.
     * The caller supplies only physical variants of the same title; no database rows are rewritten. */
    public static void restoreTitleResume(List<? extends Video> variants, Video selected) {
        if (selected == null || variants.size() < 2)
            return;
        Video latest = null;
        for (Video candidate : variants)
            if (candidate.getLastPlayed() > 0
                && (latest == null || candidate.getLastPlayed() > latest.getLastPlayed()
                    || candidate.getLastPlayed() == latest.getLastPlayed() && candidate.getId() < latest.getId()))
                latest = candidate;
        if (latest != null) {
            selected.setAutomaticResumeMs(latest.getResumeMs());
            if (latest.getRemoteResumeMs() >= 0)
                selected.setRemoteResumeMs(latest.getRemoteResumeMs());
        }
    }

    /** Cached/indexed facts only: opening Versions never probes a network file. */
    public static String details(Context context, Video video) {
        List<String> facts = new ArrayList<>();
        if (video.getMeasuredWidth() > 0 && video.getMeasuredHeight() > 0)
            facts.add(video.getMeasuredWidth() + " × " + video.getMeasuredHeight());
        String range = dynamicRange(context, video);
        if (!range.isEmpty())
            facts.add(range);
        String codec =
            PreviewMediaInfo.format(video.getCalculatedVideoFormat());
        String audio =
            PreviewMediaInfo.format(video.getCalculatedBestAudioFormat());
        if (video.getMetadata() != null) {
            Set<String> tracks = new LinkedHashSet<>();
            for (int n = 0; n < video.getMetadata().getAudioTrackNb(); n++) {
                VideoMetadata.AudioTrack track =
                    video.getMetadata().getAudioTrack(n);
                if (track != null) {
                    String label = PreviewMediaInfo.audioTrack(
                        track.format, track.channels, 0);
                    if (!label.isEmpty())
                        tracks.add(label);
                }
            }
            if (!tracks.isEmpty())
                audio = TextUtils.join(" / ", tracks);
        }
        if (!codec.isEmpty())
            facts.add(codec);
        if (!audio.isEmpty())
            facts.add(audio);
        if (video.getSize() > 0)
            facts.add(Formatter.formatShortFileSize(context, video.getSize()));
        return video.getFilenameNonCryptic() + (facts.isEmpty() ? "" : "\n" + TextUtils.join(" · ", facts))
            + "\n" + safeLocation(video.getFileUri());
    }

    /** Never render URI user-info, query credentials or fragments in the picker. */
    /**
     * R5 (owner, 18 Nov 2026; review-0157-2/01 4): a version's short name for Play's menu, e.g. "4K · HDR · 18.2 GB"
     * or "1080p · 6.1 GB"; the parts that are unknown are left out.
     */
    public static String shortName(Context context, Video video) {
        List<String> parts = new ArrayList<>();
        int height = video.getMeasuredHeight();
        if (height >= 2000)
            parts.add("4K");
        else if (height >= 1000)
            parts.add("1080p");
        else if (height >= 700)
            parts.add("720p");
        else if (height > 0)
            parts.add("SD");
        String range = dynamicRange(context, video);
        if (range != null && !range.isEmpty() && !range.equalsIgnoreCase("SDR"))
            parts.add(range.toUpperCase(java.util.Locale.ROOT).contains("DOLBY") ? "Dolby Vision" : "HDR");
        if (video.getSize() > 0)
            parts.add(String.format(java.util.Locale.UK, "%.1f GB", video.getSize() / 1e9));
        return parts.isEmpty() ? video.getName() : android.text.TextUtils.join(" · ", parts);
    }

    public static String dynamicRange(Context context, Video video) {
        return dynamicRange(context, video, PreviewLibraryLoader.memoryCache());
    }

    static String dynamicRange(Context context, Video video, PreviewLibraryLoader.Snapshot snapshot) {
        if (video.getMetadata() != null && video.getMetadata().getVideoTrack() != null) {
            VideoMetadata.VideoTrack track = video.getMetadata().getVideoTrack();
            String measured = track.dynamicRange();
            if (measured != null && !measured.isEmpty() || track.colorTrc > 0)
                return measured == null ? "" : measured;
        }
        String measured = video.getPreviewDynamicRange();
        if (measured != null && !measured.isEmpty())
            return measured;
        if (snapshot != null)
            for (Entry entry : snapshot.technical) {
                if (!(entry.media instanceof Video))
                    continue;
                Video indexed = (Video) entry.media;
                if (indexed.getId() != video.getId() || entry.bytes != Math.max(0, video.getSize())
                    || !Objects.equals(indexed.getFilePath(), video.getFilePath()))
                    continue;
                return Arrays.asList("HDR (PQ)", "HLG", "Dolby Vision", "HDR10+").contains(entry.hdr) ? entry.hdr : "";
            }
        return "";
    }

    public static String safeLocation(Uri uri) {
        if (uri == null)
            return "Location unavailable";
        String scheme = uri.getScheme(), path = uri.getPath();
        if (scheme == null || "file".equalsIgnoreCase(scheme))
            return "Local storage · " + (path == null ? "" : path);
        String host = uri.getHost();
        return scheme.toUpperCase(Locale.ROOT) + " · " + (host == null ? "" : host) + (path == null ? "" : path);
    }

    public static String logicalKey(Entry e) {
        if (e.media instanceof Episode) {
            Episode ep = (Episode) e.media;
            if (ep.getOnlineId() > 0)
                return choiceKey(ep);
            return "episode:" + e.show + ":" + ep.getSeasonNumber() + ":" + ep.getEpisodeNumber();
        }
        if (e.media instanceof Movie && ((Movie) e.media).getOnlineId() > 0)
            return "movie:" + ((Movie) e.media).getOnlineId();
        return e.key();
    }

    public static List<Entry> logicalChoices(List<Entry> source) {
        Map<String, List<Entry>> groups = new LinkedHashMap<>();
        for (Entry e : source)
            groups.computeIfAbsent(logicalKey(e), key -> new ArrayList<>()).add(e);
        List<Entry> result = new ArrayList<>();
        for (List<Entry> group : groups.values()) {
            if (group.size() == 1) {
                result.add(group.get(0));
                continue;
            }
            Entry best =
                group.stream()
                    .filter(e -> manuallySelected((Video) e.media))
                    .findFirst()
                    .orElseGet(
                        () -> Collections.min(group, (a, b) -> BEST_FIRST.compare((Video) a.media, (Video) b.media)));
            Entry history = group.stream()
                                .filter(e -> ((Video) e.media).getResumeMs() != 0 || ((Video) e.media).isWatched())
                                .max(Comparator.comparingLong(e -> ((Video) e.media).getLastPlayed()))
                                .orElse(null);
            if (history != null) {
                Video origin = (Video) history.media, target = (Video) best.media;
                target.setAutomaticResumeMs(PreviewSeriesJourney.completed(origin)
                        ? PlayerActivity.LAST_POSITION_END
                        : origin.getResumeMs());
                target.setRemoteResumeMs(origin.getRemoteResumeMs());
                best.playedAt = Math.max(best.playedAt, history.playedAt);
            }
            result.add(best);
        }
        return result;
    }

    /** Navigate distinct episodes, then select the deterministic best physical file. */
    public static Episode adjacentEpisode(List<Entry> source, long currentId, int direction) {
        Entry current = null;
        for (Entry entry : source)
            if (((Video) entry.media).getId() == currentId) {
                current = entry;
                break;
            }
        if (current == null || !(current.media instanceof Episode) || direction == 0)
            return null;
        Episode now = (Episode) current.media;
        Comparator<Episode> order =
            Comparator.comparingInt(Episode::getSeasonNumber).thenComparingInt(Episode::getEpisodeNumber);
        Episode selected = null;
        for (Entry entry : source) {
            if (entry.show != current.show || !(entry.media instanceof Episode))
                continue;
            Episode candidate = (Episode) entry.media;
            int relative = order.compare(candidate, now);
            if (direction > 0 ? relative <= 0 : relative >= 0)
                continue;
            int comparison = selected == null ? 0 : order.compare(candidate, selected);
            if (selected == null || (direction > 0 ? comparison < 0 : comparison > 0)
                || comparison == 0 && copyFirst(candidate, selected, now) < 0)
                selected = candidate;
        }
        return selected;
    }

    /**
     * Which of two copies of one episode plays: the copy chosen by hand first (J2), then the copy in the folder that
     * just played (NOVA 6.6.10, 49039740: the next episode prefers the same folder's copy), then the best. Negative
     * when {@code a} goes first.
     */
    static int copyFirst(Episode a, Episode b, Video playing) {
        if (manuallySelected(a) != manuallySelected(b))
            return manuallySelected(a) ? -1 : 1;
        boolean aHere = sameFolder(a, playing);
        if (aHere != sameFolder(b, playing))
            return aHere ? -1 : 1;
        return BEST_FIRST.compare(a, b);
    }

    /** True when the two files sit in the same folder. Pure apart from the videos' paths. */
    static boolean sameFolder(Video a, Video b) {
        String left = folderOf(a == null ? null : a.getFilePath());
        return left != null && left.equals(folderOf(b == null ? null : b.getFilePath()));
    }

    static String folderOf(String path) {
        if (path == null)
            return null;
        int slash = path.lastIndexOf('/');
        return slash <= 0 ? null : path.substring(0, slash);
    }

    /**
     * The other copies of an episode, in the order to try them when one can't be played (NOVA 6.6.10, b8d59b7c): the
     * same folder as the failed one first, then the best. The failed copy itself is left out.
     */
    public static List<Episode> otherCopies(List<Entry> source, long failedId) {
        List<Episode> copies = new ArrayList<>();
        Entry failed = null;
        for (Entry entry : source)
            if (entry.media instanceof Episode && ((Video) entry.media).getId() == failedId)
                failed = entry;
        if (failed == null)
            return copies;
        Episode was = (Episode) failed.media;
        for (Entry entry : source) {
            if (!(entry.media instanceof Episode) || entry.show != failed.show)
                continue;
            Episode copy = (Episode) entry.media;
            if (copy.getId() == failedId || copy.isUserHidden() || copy.getFileUri() == null)
                continue;
            if (copy.getSeasonNumber() == was.getSeasonNumber() && copy.getEpisodeNumber() == was.getEpisodeNumber())
                copies.add(copy);
        }
        copies.sort((a, b) -> copyFirst(a, b, was));
        return copies;
    }

    private PreviewVariants() {
    }
}
