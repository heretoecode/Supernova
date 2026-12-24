// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.leanback.scrapping;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import android.os.Handler;
import android.os.Looper;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewMatchSearch;
import com.archos.mediacenter.video.leanback.PreviewOperationDialog;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import com.archos.mediacenter.video.people.Rematch;
import com.archos.mediacenter.video.utils.DirectEpisodeLookup;
import com.archos.mediacenter.video.utils.DirectMovieLookup;
import com.archos.mediacenter.video.utils.backup.MediaMatchManualChanges;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.NfoParser;
import com.archos.mediascraper.NfoWriter;
import com.archos.mediascraper.ScrapeDetailResult;
import com.archos.mediascraper.ScrapeSearchResult;
import com.archos.mediascraper.ScrapeStatus;
import com.archos.mediascraper.Scraper;
import com.archos.mediascraper.SearchResult;
import com.archos.mediascraper.ShowTags;
import com.archos.mediascraper.preprocess.MovieSearchInfo;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;
import com.archos.mediascraper.preprocess.TvShowSearchInfo;

import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;

/** Searches video metadata and saves tags for the selected result. */
public class FixMatchTitleFragment extends FixMatchFragment {
    private static final Logger log = LoggerFactory.getLogger(FixMatchTitleFragment.class);

    private Video mVideo;
    private SearchInfo mSearchInfo;
    private boolean previewEpisode, returningFromSeries;
    HashMap<BaseTags, SearchResult> mTagsToSearchResultMap = new HashMap<>();

    @SuppressWarnings("deprecation") // getSerializableExtra: API 33+ branch uses typed form; else branch suppressed
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Get input file and init the SearchInfo ASAP
        mVideo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ? getActivity().getIntent().getSerializableExtra(FixMatchActivity.EXTRA_VIDEO, Video.class)
            : (Video) getActivity().getIntent().getSerializableExtra(FixMatchActivity.EXTRA_VIDEO);
        // The file name and folder identify the video; the stored title is only a fallback (NOVA 2e3baca).
        mSearchInfo = SearchPreprocessor.instance().parseFileBasedWithTitleFallback(mVideo.getUri(), mVideo.getName());
        previewEpisode = mVideo instanceof Episode;

        // Start a search using the search suggestion. It makes it easy for the user to edit it for typo if needed
        // Allow often the second or third suggestion is the right one
        setInitialQuery(previewEpisode
                ? "S" + ((Episode) mVideo).getSeasonNumber() + " E"
                    + ((Episode) mVideo).getEpisodeNumber()
                : mSearchInfo.getSearchSuggestion());
    }

    @Override
    protected void configurePreviewSearch(PreviewMatchSearch search) {
        if (mVideo != null) {
            search.setSubject(mVideo.getFileNameWithExtension());
            android.net.Uri file = mVideo.getFileUri();
            String size = mVideo.getSize() > 0
                ? android.text.format.Formatter.formatShortFileSize(requireContext(), mVideo.getSize()) : "";
            String place = file == null ? "" : PlaceName.of(requireContext(), file);
            String where = size.isEmpty() ? place : place + " · " + size;
            String matched = mVideo instanceof Episode
                ? "Matched now as " + ((Episode) mVideo).getShowName() + " · TV show"
                : mVideo instanceof com.archos.mediacenter.video.browser.adapters.object.Movie
                    && ((com.archos.mediacenter.video.browser.adapters.object.Movie) mVideo).getOnlineId() > 0
                    ? "Matched now as " + mVideo.getName() + " · Movie" : "Not matched yet";
            boolean episode = mVideo instanceof Episode;
            String name = mVideo.getName();
            if (episode) {
                Episode item = (Episode) mVideo;
                String number = "S" + item.getSeasonNumber() + " E" + item.getEpisodeNumber();
                String title = item.getEpisodeName();
                name = title == null || title.isEmpty() ? number : number + " · " + title;
                matched = item.getShowName();
            }
            android.net.Uri art = episode ? null : mVideo.getPosterUri();
            search.setThisTitle(episode ? "episode" : "movie", name, art == null ? null : art.toString(), matched,
                                "File", mVideo.getFileNameWithExtension(), where);
            // R107: a number or a year in the file or folder name ranks that title first.
            String folder = file == null ? null : file.getPath();
            search.setFileHints(mVideo.getFileNameWithExtension(), folder);
        }
        if (mVideo instanceof com.archos.mediacenter.video.browser.adapters.object.Movie) {
            com.archos.mediacenter.video.browser.adapters.object.Movie movie =
                (com.archos.mediacenter.video.browser.adapters.object.Movie) mVideo;
            search.setCurrentOnlineId(movie.getOnlineId());
        }
        else if (mVideo instanceof Episode)
            search.setCurrentOnlineId(((Episode) mVideo).getOnlineId());
        if (previewEpisode)
            search.parentSeries(((Episode) mVideo).getShowName(),
                this::changeSeriesMatch);
    }

    /**
     * R107 (owner, 12 Dec): a TMDB or IMDb number in a movie's file or folder name fetches that exact title and puts
     * it first, whatever was typed.
     */
    private ScrapeSearchResult withNumberedTitle(ScrapeSearchResult result) {
        if (!(mVideo instanceof Movie) || mVideo.getFileUri() == null)
            return result;
        android.net.Uri file = mVideo.getFileUri();
        String number = com.archos.mediacenter.video.leanback.MatchHints.of(
            mVideo.getFileNameWithExtension(), file.getPath()).number();
        if (number == null)
            return result;
        try {
            ScrapeSearchResult exact = DirectMovieLookup.find(requireContext().getApplicationContext(), number, file);
            if (exact == null || exact.results == null || exact.results.isEmpty())
                return result;
            java.util.List<SearchResult> merged = new java.util.ArrayList<>(exact.results);
            if (result != null && result.results != null)
                for (SearchResult other : result.results)
                    if (other.getId() != exact.results.get(0).getId())
                        merged.add(other);
            return new ScrapeSearchResult(merged, true, ScrapeStatus.OKAY, null);
        } catch (Exception unavailable) {
            return result;
        }
    }

    private void changeSeriesMatch() {
        final Context app = requireContext().getApplicationContext();
        ExecutorService worker = Executors.newSingleThreadExecutor();
        worker.execute(() -> {
            EpisodeTags tags = null;
            try {
                tags = DirectEpisodeLookup.current(app, mVideo.getId());
            } catch (Exception ignored) {
            } finally {
                worker.shutdown();
            }
            final EpisodeTags parent = tags;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded() || getView() == null)
                    return;
                if (parent == null || parent.getShowId() < 0) {
                    PreviewOperationDialog.notice(requireContext(),
                        "Find a Match", "The current series could not be read. Please reopen this title and try again.",
                        () -> {
                        });
                    return;
                }
                returningFromSeries = true;
                startActivity(new Intent(requireContext(), FixMatchActivity.class)
                        .putExtra(FixMatchActivity.EXTRA_TVSHOW_ID, parent.getShowId())
                        .putExtra(FixMatchActivity.EXTRA_TVSHOW_NAME, parent.getShowTitle()));
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (returningFromSeries) {
            returningFromSeries = false;
            refreshPreviewSearch();
        }
    }

    @Override
    protected BaseTags getNfoTags() {
        if (previewEpisode)
            return null; // Local NFO must not bypass the explicit parent-constrained choice.
        if (NfoParser.isNetworkNfoParseEnabled(getActivity())) {
            return NfoParser.getTagForFile(mVideo.getFileUri(), getActivity());
        }
        return null;
    }

    /**
     * Do the actual search
     * @param text to search for
     * @return
     */
    @Override
    protected ScrapeSearchResult performSearch(String text) {
        mTagsToSearchResultMap.clear();
        if (previewEpisode) {
            try {
                EpisodeTags current = DirectEpisodeLookup.current(
                    requireContext().getApplicationContext(), mVideo.getId());
                return DirectEpisodeLookup.find(
                    requireContext().getApplicationContext(), current.getShowTags(), text, mVideo.getFileUri(),
                    SEARCH_RESULT_MAX_ITEMS);
            } catch (Exception failed) {
                return new ScrapeSearchResult(
                    Collections.emptyList(), false, ScrapeStatus.ERROR, failed);
            }
        }
        if (mVideo instanceof Movie
            || !(mVideo instanceof Episode)
                && !(mSearchInfo instanceof TvShowSearchInfo)) {
            try {
                ScrapeSearchResult direct = DirectMovieLookup.find(
                    requireContext().getApplicationContext(), text, mVideo.getFileUri());
                if (direct != null)
                    return direct;
            } catch (Exception failed) {
                return new ScrapeSearchResult(
                    Collections.emptyList(), false, ScrapeStatus.ERROR, failed);
            }
        }
        mSearchInfo.setUserInput(text);
        ScrapeSearchResult result = mScraper.getAllMatches(mSearchInfo);
        if (foundNothing(result))
            result = meant(text, result);
        result = withNumberedTitle(result);
        if (result.isOkay() && result.results != null && result.results.size() > SEARCH_RESULT_MAX_ITEMS) {
            result.results.subList(SEARCH_RESULT_MAX_ITEMS, result.results.size()).clear();
        }
        return result;
    }

    /** RULES §15: nothing under the words as typed, so the title that was meant is looked for in the same way. */
    private ScrapeSearchResult meant(String text, ScrapeSearchResult nothing) {
        SearchInfo asked = SearchPreprocessor.instance().reParseInfo(mSearchInfo);
        TvShowSearchInfo show = asked instanceof TvShowSearchInfo ? (TvShowSearchInfo) asked : null;
        MovieSearchInfo movie = asked instanceof MovieSearchInfo ? (MovieSearchInfo) asked : null;
        boolean number = ForgivingMatchSearch.isNumber(text);
        String words = number ? text : show != null ? show.getShowName() : movie != null ? movie.getName() : text;
        MeantTitle meant = MeantTitle.by(words, show != null ? "tv" : "movie", meantFrom);
        if (meant == null)
            return nothing;
        if (number && show == null) {
            try {
                return DirectMovieLookup.find(
                    requireContext().getApplicationContext(), String.valueOf(meant.tmdb), mVideo.getFileUri());
            } catch (Exception failed) {
                return new ScrapeSearchResult(Collections.emptyList(), false, ScrapeStatus.ERROR, failed);
            }
        }
        String year = movie == null || movie.getYear() == null ? "" : " " + movie.getYear();
        mSearchInfo.setUserInput(meant.title + (show == null ? year : " " + show.getEpisodeCode()));
        return mScraper.getAllMatches(mSearchInfo);
    }

    @Override
    protected BaseTags getTagFromSearchResult(SearchResult result) {
        // Get the details for this match
        Bundle b = new Bundle();
        b.putBoolean(Scraper.ITEM_REQUEST_BASIC_VIDEO, true);
        b.putBoolean(Scraper.ITEM_REQUEST_REFRESH_SHOW_METADATA, true);

        if (result.isTvShow()) {
            b.putInt(Scraper.ITEM_REQUEST_SEASON, result.getOriginSearchSeason());
            b.putInt(Scraper.ITEM_REQUEST_EPISODE, result.getOriginSearchEpisode());
            // For manual single-episode scraping, fetch only the requested episode instead of entire season
            // This improves performance by reducing API response size and processing time
        }
        ScrapeDetailResult detail = mScraper.getDetails(result, b);
        BaseTags tags = detail.tag;
        if (log.isDebugEnabled())
            log.debug("getTagFromSearchResult: found tag {}", tags);
        if (tags instanceof EpisodeTags) {
            if (log.isDebugEnabled())
                log.debug("getTagFromSearchResult: found EpisodeTags");
            if (((EpisodeTags) tags).getShowTags() != null)
                ((EpisodeTags) tags).getShowTags().setTitle(result.getTitle());
        }

        if (tags == null) {
            if (previewEpisode)
                return null; // Failed fetches must never replace known episode metadata with a title-only stub.
            // No tags were found online for this movie/show but we know at least its title
            // => build an empty tags structure containing only the title
            if (detail.isMovie) {
                tags = buildNewMovieTags(result.getTitle());
            } else {
                tags = buildNewEpisodeTags(result.getTitle());
            }
        }

        if (log.isTraceEnabled())
            log.trace("getTagFromSearchResult: put in mTagsToSearchResultMap {}", tags);
        mTagsToSearchResultMap.put(tags, result);

        return tags;
    }

    /**
     * Update MediaDB and ScraperDB when a description is choosen
     * @param tags
     */
    @Override
    protected void saveTagsAndFinish(final BaseTags fTags) {
        savePreviewMatch(fTags);
    }

    /** An episode found by its file's name is asked for once more by season, which brings that season's own poster. */
    private BaseTags withSeason(BaseTags tags) {
        SearchResult result = mTagsToSearchResultMap.get(tags);
        if (previewEpisode || !(tags instanceof EpisodeTags) || result == null)
            return tags;
        Bundle bundle = new Bundle();
        bundle.putBoolean(Scraper.ITEM_REQUEST_REFRESH_SHOW_METADATA, true);
        bundle.putInt(Scraper.ITEM_REQUEST_SEASON, ((EpisodeTags) tags).getSeason());
        bundle.putInt(Scraper.ITEM_REQUEST_EPISODE, ((EpisodeTags) tags).getEpisode());
        ScrapeDetailResult detail = Scraper.getDetails(result, bundle);
        return detail.isOkay() && detail.tag != null ? detail.tag : tags;
    }

    /** Keep the accepted parent/episode fixed while saving; failures leave the chooser available. */
    private void savePreviewMatch(BaseTags accepted) {
        if (accepted == null || !isAdded() || previewEpisode && !(accepted instanceof EpisodeTags))
            return;
        final Context app = requireContext().getApplicationContext();
        final Dialog progress = PreviewOperationDialog.waiting(
            requireContext(), "Find a Match", "Saving the selected match…");
        ExecutorService worker = Executors.newSingleThreadExecutor();
        worker.execute(() -> {
            boolean saved = false;
            try {
                final BaseTags choice = withSeason(accepted);
                if (previewEpisode) {
                    EpisodeTags current =
                        DirectEpisodeLookup.current(app, mVideo.getId());
                    EpisodeTags episode = (EpisodeTags) choice;
                    if (current.getShowTags() == null || episode.getShowTags() == null
                        || current.getShowTags().getOnlineId() != episode.getShowTags().getOnlineId())
                        throw new IOException("The series match changed. Search again before saving.");
                }
                persistAcceptedMatch(app, choice, mVideo.getId());
                saved = true;
                // R110: saved, and what was refreshed.
                Diagnostics.event("fix_match_saved", "kind", choice instanceof EpisodeTags ? "episode" : "movie",
                                  "refreshed", "details,artwork");
                try {
                    TraktService.onNewVideo(app);
                } catch (Exception ignored) {
                }
                if (NfoWriter.isNfoAutoExportEnabled(app))
                    try {
                        NfoWriter.export(mVideo.getFileUri(), choice, null);
                    } catch (IOException ignored) {
                    }
            } catch (Exception failed) {
                Diagnostics.event(
                    "match_save_failed", "category", "metadata_save", "reason",
                    failed.getClass().getSimpleName());
            } finally {
                worker.shutdown();
            }
            final boolean complete = saved;
            new Handler(Looper.getMainLooper()).post(() -> {
                progress.dismiss();
                if (!isAdded() || getActivity() == null || getActivity().isFinishing() || getActivity().isDestroyed())
                    return;
                if (complete)
                    getActivity().finish();
                else
                    PreviewOperationDialog.notice(requireContext(),
                        "Find a Match", "The match could not be saved. Check the current match and try again.",
                        () -> {
                        });
            });
        });
    }

    static void persistAcceptedMatch(Context context, BaseTags tags, long videoId) throws IOException {
        MediaMatchManualChanges.mark(context, videoId);
        if (!Rematch.save(context, videoId, () -> tags.save(context, videoId) >= 0))
            throw new IOException("Metadata persistence failed");
        context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0)
            .edit()
            .remove("incorrect:" + videoId)
            .apply();
    }

    private static MovieTags buildNewMovieTags(String movieTitle) {
        MovieTags movieTags = new MovieTags();
        movieTags.setTitle(movieTitle);
        return movieTags;
    }

    private static EpisodeTags buildNewEpisodeTags(String episodeTitle) {
        EpisodeTags episodeTags = new EpisodeTags();
        ShowTags showTags = new ShowTags();
        showTags.setTitle(episodeTitle);
        episodeTags.setShowTags(showTags);
        return episodeTags;
    }
}
