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
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import android.os.Handler;
import android.os.Looper;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewMatchSearch;
import com.archos.mediacenter.video.leanback.PreviewOperationDialog;
import com.archos.mediacenter.video.ui.NovaProgressDialog;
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
public class ManualVideoScrappingSearchFragment extends ManualScrappingSearchFragment {
    private static final Logger log = LoggerFactory.getLogger(ManualVideoScrappingSearchFragment.class);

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
            ? getActivity().getIntent().getSerializableExtra(ManualVideoScrappingActivity.EXTRA_VIDEO, Video.class)
            : (Video) getActivity().getIntent().getSerializableExtra(ManualVideoScrappingActivity.EXTRA_VIDEO);
        // The file name and folder identify the video; the stored title is only a fallback (NOVA 2e3baca).
        mSearchInfo = SearchPreprocessor.instance().parseFileBasedWithTitleFallback(mVideo.getUri(), mVideo.getName());
        previewEpisode = mVideo instanceof Episode;

        // Start a search using the search suggestion. It makes it easy for the user to edit it for typo if needed
        // Allow often the second or third suggestion is the right one
        setInitialQuery(previewEpisode
                ? "S" + ((Episode) mVideo).getSeasonNumber() + " E"
                    + ((Episode) mVideo).getEpisodeNumber()
                : mSearchInfo.getSearchSuggestion());

        setTitle(getString(R.string.leanback_video_info_custom_search_file_hint));
    }

    @Override
    protected void configurePreviewSearch(PreviewMatchSearch search) {
        if (mVideo != null) {
            search.setSubject(mVideo.getFileNameWithExtension());
            android.net.Uri file = mVideo.getFileUri();
            String size = mVideo.getSize() > 0
                ? android.text.format.Formatter.formatShortFileSize(requireContext(), mVideo.getSize()) : "";
            String place = file == null ? "" : com.archos.mediacenter.video.browser.Delete.serverName(file);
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
                startActivity(new Intent(requireContext(), ManualShowScrappingActivity.class)
                        .putExtra(ManualShowScrappingActivity.EXTRA_TVSHOW_ID, parent.getShowId())
                        .putExtra(ManualShowScrappingActivity.EXTRA_TVSHOW_NAME, parent.getShowTitle()));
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

    @Override
    protected String getEmptyText() {
        return getString(R.string.no_results_found) + " " + getString(R.string.no_results_found_show_helper);
    }

    @Override
    protected String getResultsHeaderText() {
        return getString(R.string.leanback_scrap_choose_the_description_for, mVideo.getFilenameNonCryptic());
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
        result = withNumberedTitle(result);
        if (result.isOkay() && result.results != null && result.results.size() > SEARCH_RESULT_MAX_ITEMS) {
            result.results.subList(SEARCH_RESULT_MAX_ITEMS, result.results.size()).clear();
        }
        return result;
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
        if (previewEpisode || fTags instanceof MovieTags) {
            savePreviewMatch(fTags);
            return;
        }

        if (log.isDebugEnabled())
            log.debug("saveTagsAndFinish");

        final NovaProgressDialog progressDialog = new NovaProgressDialog(getActivity());
        progressDialog.setTitle(R.string.scrap_get_title);
        progressDialog.setMessage(getString(R.string.scrap_change_initializing));
        progressDialog.setProgressStyle(NovaProgressDialog.STYLE_HORIZONTAL);
        progressDialog.setIndeterminate(false);
        progressDialog.setCancelable(false);
        progressDialog.setMax(1);
        progressDialog.show();

        // at this point the shows have been displayed and one is selected as fTags

        new Thread() {
            @Override
            public void run() {
                BaseTags tags = fTags;
                Bundle bundle = new Bundle();
                bundle.putBoolean(Scraper.ITEM_REQUEST_REFRESH_SHOW_METADATA, true);
                if (tags instanceof EpisodeTags) {
                    // note that this is for a single episode scraping not the whole show here thus get only the required season
                    // this enables to get the right poster from the show
                    bundle.putInt(Scraper.ITEM_REQUEST_SEASON, ((EpisodeTags) tags).getSeason());
                    // this is required to get the season poster (episode does not have this information on tmdb)
                    bundle.putInt(Scraper.ITEM_REQUEST_EPISODE, ((EpisodeTags) tags).getEpisode());
                    SearchResult sr =
                        mTagsToSearchResultMap.get(tags); // Get the searchResult from the map we built for it
                    ScrapeDetailResult detail = Scraper.getDetails(sr, bundle);
                    if (detail.isOkay())
                        tags = detail.tag;
                }

                if (log.isTraceEnabled())
                    log.trace("saveTagsAndFinish: found this tag {}", tags);
                if (log.isDebugEnabled())
                    log.debug("saveTagsAndFinish: downloadPoster");

                // since poster can be deleted again we refresh it here
                //tags.downloadPoster(getActivity());

                // Nfo export does network access => thread
                if (NfoWriter.isNfoAutoExportEnabled(getActivity())) {
                    // also auto-export all the data
                    try {
                        NfoWriter.export(mVideo.getFileUri(), tags, null);
                    } catch (IOException e) {
                        log.error("IOException ", e);
                    }
                }

                if (getActivity() != null && !getActivity().isFinishing() && !getActivity().isDestroyed()) {
                    getActivity().runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            progressDialog.setProgress(1);
                            progressDialog.setMessage(getString(R.string.scrap_change_finalizing));
                        }
                    });
                }

                // saving will trigger database change notification and reloading in
                // Legacy phone metadata host
                try {
                    MediaMatchManualChanges.mark(
                        getActivity(), mVideo.getId());
                } catch (IOException unavailable) {
                    log.warn("Manual matching protection unavailable", unavailable);
                    if (getActivity() != null)
                        getActivity().runOnUiThread(() -> {
                            progressDialog.dismiss();
                            PreviewOperationDialog.notice(getActivity(),
                                "Find a Match", "The match could not be saved. Check the current match and try again.",
                                () -> {
                                });
                        });
                    return;
                }
                tags.save(getActivity(), mVideo.getId());

                // Update Trakt
                TraktService.onNewVideo(getActivity());

                if (getActivity() != null && !getActivity().isFinishing() && !getActivity().isDestroyed()) {
                    getActivity().runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            progressDialog.dismiss();
                            getActivity().finish();
                        }
                    });
                }
            }
        }.start();
    }

    /** Keep the accepted parent/episode fixed while saving; failures leave the chooser available. */
    private void savePreviewMatch(BaseTags accepted) {
        if (accepted == null || !isAdded() || previewEpisode && !(accepted instanceof EpisodeTags))
            return;
        final BaseTags choice = accepted;
        final Context app = requireContext().getApplicationContext();
        final Dialog progress = PreviewOperationDialog.waiting(
            requireContext(), "Find a Match", "Saving the selected match…");
        ExecutorService worker = Executors.newSingleThreadExecutor();
        worker.execute(() -> {
            boolean saved = false;
            try {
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
                Diagnostics.event("fix_match_saved", "kind", previewEpisode ? "episode" : "movie",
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
        if (tags.save(context, videoId) < 0)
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
