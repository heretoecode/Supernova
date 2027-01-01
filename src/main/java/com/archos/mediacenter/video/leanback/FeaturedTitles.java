package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** The titles Home's big picture takes in turn: new, trending, popular and like what was watched, none of it begun. */
final class FeaturedTitles {
    private final Context context;
    private Snapshot from;
    private PreviewDiscovery with;
    private String chosen = "";
    private long generation = -1;
    private List<Entry> titles = Collections.emptyList();

    FeaturedTitles(Context context) {
        this.context = context;
    }

    /** Something changed that neither the library nor Trakt shows: choose them afresh next time. */
    void again() {
        from = null;
    }

    List<Entry> of(Snapshot library, PreviewDiscovery discovery) {
        if (!SupernovaLibraryPolicy.configured(context))
            return Collections.emptyList();
        boolean because = on("because");
        boolean recent = on("recent");
        boolean trending = on("trending");
        boolean popular = on("popular");
        String choices = because + ":" + recent + ":" + trending + ":" + popular;
        long now = HeroPlaybackEligibility.generation();
        if (from == library && with == discovery && choices.equals(chosen) && now == generation)
            return titles;
        from = library;
        with = discovery;
        chosen = choices;
        generation = now;
        List<Entry> newest = new ArrayList<>(library.movies);
        newest.addAll(library.shows);
        newest.sort(Comparator.comparingLong((Entry entry) -> entry.added)
                        .reversed()
                        .thenComparing(HeroPlaybackEligibility::identity));
        Entry seed = library.played.isEmpty() || !because ? null : library.played.get(0);
        List<List<HeroRotationPolicy.Candidate<Entry>>> sources = Arrays.asList(
            source(recent ? newest : Collections.emptyList()),
            source(trending ? discovery.matches(library, true) : Collections.emptyList()),
            source(popular ? discovery.matches(library, false) : Collections.emptyList()),
            source(seed == null ? Collections.emptyList() : PreviewDiscovery.similar(seed, library)));
        List<Entry> result = new ArrayList<>();
        BegunTitles begun = new BegunTitles(library);
        for (HeroRotationPolicy.Selection<Entry> one :
             HeroRotationPolicy.select(sources, source(newest), candidate -> may(candidate.value, library, begun)))
            result.add(one.candidate.value);
        titles = Collections.unmodifiableList(result);
        return titles;
    }

    private boolean on(String source) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        return preferences.getBoolean("preview_featured_" + source, true);
    }

    private boolean may(Entry entry, Snapshot library, BegunTitles begun) {
        if (!(entry.media instanceof Movie || entry.media instanceof Tvshow) || entry.heroSequential ||
            !entry.heroEligible || HeroPlaybackEligibility.consumed(entry) || begun.has(entry) ||
            HeroExclusions.excluded(context, entry) || !Departures.here(entry, library))
            return false;
        if (entry.media instanceof Video) {
            Video video = (Video)entry.media;
            return LibraryHealth.state(context, video) == LibraryHealth.State.AVAILABLE &&
                !PreviewLibraryLoader.watched(video) && video.getResumeMs() <= 0;
        }
        return true;
    }

    private static List<HeroRotationPolicy.Candidate<Entry>> source(List<Entry> entries) {
        List<HeroRotationPolicy.Candidate<Entry>> result = new ArrayList<>();
        for (Entry entry : entries)
            if (entry.media instanceof Movie || entry.media instanceof Tvshow)
                result.add(new HeroRotationPolicy.Candidate<>(HeroPlaybackEligibility.identity(entry),
                                                              entry.media instanceof Tvshow, entry));
        return result;
    }
}
