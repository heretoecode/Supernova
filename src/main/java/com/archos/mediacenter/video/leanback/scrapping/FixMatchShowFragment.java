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

import android.app.Activity;
import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.OperationApplicationException;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.widget.Toast;


import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import com.archos.mediacenter.video.people.Rematch;
import com.archos.mediacenter.video.ui.NovaProgressDialog;
import com.archos.mediacenter.video.utils.DirectShowLookup;
import com.archos.mediacenter.video.utils.backup.MediaMatchManualChanges;
import com.archos.mediaprovider.video.ScraperStore;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.DebugTimer;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.NfoWriter;
import com.archos.mediascraper.ScrapeDetailResult;
import com.archos.mediascraper.ScrapeSearchResult;
import com.archos.mediascraper.ScrapeStatus;
import com.archos.mediascraper.Scraper;
import com.archos.mediascraper.ScraperImage;
import com.archos.mediascraper.SearchResult;
import com.archos.mediascraper.ShowTags;
import com.archos.mediascraper.TagsFactory;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;
import com.archos.mediascraper.preprocess.TvShowSearchInfo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Searches TV show metadata and saves tags for the selected result. */
public class FixMatchShowFragment extends FixMatchFragment {

    private static final Logger log = LoggerFactory.getLogger(FixMatchShowFragment.class);

    private long mShowId;
    private String mShowName;

    /** We keep a map to be able to get back the SearchResult for a given BaseTags result when saving at the end */
    HashMap<BaseTags, SearchResult> mTagsToSearchResultMap = new HashMap<>();
    private EpSaveTask mEpisodeSaveTask;
    private SearchInfo mSearchInfo;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Get input show and init the SearchInfo ASAP
        mShowId = getActivity().getIntent().getLongExtra(FixMatchActivity.EXTRA_TVSHOW_ID, -1);
        mShowName = getActivity().getIntent().getStringExtra(FixMatchActivity.EXTRA_TVSHOW_NAME);
        mSearchInfo = SearchPreprocessor.instance().parseFileBased(Uri.parse("/foo.avi"), Uri.parse("/foo.avi"));

        // Start a search using the search suggestion. It makes it easy for the user to edit it for typo if needed
        // Allow often the second or third suggestion is the right one
        setInitialQuery(mShowName);
    }

    /** The show's episodes in the library, by season and number. */
    static List<EpisodeTags> episodesOf(Context context, long showId) {
        ArrayList<EpisodeTags> result = new ArrayList<EpisodeTags>();
        // get EpisodeTags by ShowId
        final Uri uri = VideoStore.Video.Media.EXTERNAL_CONTENT_URI;
        final String selection = VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID + "=?";
        final String[] selectionArgs = new String[] { String.valueOf(showId) };
        final String sortOrder = VideoStore.Video.VideoColumns.SCRAPER_E_SEASON+", "+VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE;
        Cursor c = context.getContentResolver().query(uri, TagsFactory.VIDEO_COLUMNS, selection, selectionArgs, sortOrder);
        List<BaseTags> tagsList = TagsFactory.buildTagsFromVideoCursor(c);
        if (c != null)
            c.close();
        // add every EpisodeTags (should be all) to result list
        if (tagsList != null) {
            result.ensureCapacity(tagsList.size());
            for (BaseTags bTag : tagsList) {
                if (bTag instanceof EpisodeTags) {
                    EpisodeTags epTag = (EpisodeTags) bTag;
                    result.add(epTag);
                }
            }
        }
        return result;
    }

    /**
     * R108 (owner, 12 Dec): from a library page or Details a show matches as a whole show. The left column reads
     * "This show" with its seasons and episodes, and the new match applies to every episode in one go.
     */
    @Override
    protected void configurePreviewSearch(com.archos.mediacenter.video.leanback.PreviewMatchSearch search) {
        search.setFileHints(mShowName);
        final Context app = requireContext().getApplicationContext();
        java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor();
        worker.execute(() -> {
            int episodes = 0;
            java.util.Set<Integer> seasons = new java.util.HashSet<>();
            long online = -1;
            try {
                List<EpisodeTags> list = episodesOf(app, mShowId);
                episodes = list == null ? 0 : list.size();
                if (list != null)
                    for (EpisodeTags episode : list) {
                        seasons.add(episode.getSeason());
                        if (online < 0 && episode.getShowTags() != null)
                            online = episode.getShowTags().getOnlineId();
                    }
            } catch (Exception unread) {
                // The page still works; the counts say nothing.
            } finally {
                worker.shutdown();
            }
            final int count = episodes;
            final int seasonCount = seasons.size();
            final long current = online;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!isAdded())
                    return;
                search.setShowEpisodes(count);
                if (current > 0)
                    search.setCurrentOnlineId(current);
                String inLibrary = count <= 0 ? ""
                    : seasonCount + (seasonCount == 1 ? " season · " : " seasons · ") + count
                        + (count == 1 ? " episode" : " episodes");
                String poster = getActivity() == null ? null
                    : getActivity().getIntent().getStringExtra(FixMatchActivity.EXTRA_TVSHOW_POSTER);
                search.setThisTitle("show", mShowName, poster, mShowName + " · TV show", "In your library",
                                    inLibrary, null);
                search.refresh();
            });
        });
    }

    @Override
    protected BaseTags getNfoTags() {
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
        try {
            ScrapeSearchResult direct = DirectShowLookup.find(requireContext().getApplicationContext(), text);
            if (direct != null) return direct;
        } catch (Exception error) {
            new Handler(Looper.getMainLooper()).post(() -> {
                if (isAdded()) Toast.makeText(requireContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            });
            return new ScrapeSearchResult(new ArrayList<>(), false, ScrapeStatus.ERROR, error);
        }
        mSearchInfo.setUserInput(text+ " S1E1");
        // search for param + " S1E1" so we get show results only, filename is ignored but has to be != null
        ScrapeSearchResult found = mScraper.getAllMatches(mSearchInfo);
        return foundNothing(found) ? meant(text, found) : found;
    }

    /** RULES §15: nothing under the words as typed, so the show that was meant is looked for in the same way. */
    private ScrapeSearchResult meant(String text, ScrapeSearchResult nothing) {
        SearchInfo asked = SearchPreprocessor.instance().reParseInfo(mSearchInfo);
        boolean number = ForgivingMatchSearch.isNumber(text);
        String words = !number && asked instanceof TvShowSearchInfo ? ((TvShowSearchInfo) asked).getShowName() : text;
        MeantTitle meant = MeantTitle.by(words, "tv", meantFrom);
        if (meant == null)
            return nothing;
        if (number) {
            try {
                return DirectShowLookup.find(requireContext().getApplicationContext(), String.valueOf(meant.tmdb));
            } catch (Exception failed) {
                return new ScrapeSearchResult(new ArrayList<>(), false, ScrapeStatus.ERROR, failed);
            }
        }
        mSearchInfo.setUserInput(meant.title + " S1E1");
        return mScraper.getAllMatches(mSearchInfo);
    }

    @Override
    protected BaseTags getTagFromSearchResult(SearchResult result) {
        // Get the details for this match
        Bundle b = new Bundle();
        //b.putBoolean(Scraper.ITEM_REQUEST_BASIC_SHOW, true);
        b.putBoolean(Scraper.ITEM_REQUEST_ALL_EPISODES, true);
        b.putBoolean(Scraper.ITEM_REQUEST_REFRESH_SHOW_METADATA, true);
        //b.putInt(Scraper.ITEM_REQUEST_SEASON, result.getOriginSearchSeason());
        //b.putInt(Scraper.ITEM_REQUEST_SEASON, 1);
        // this is required to get the season poster (episode does not have this information on tmdb)
        //b.putInt(Scraper.ITEM_REQUEST_EPISODE, 1);

        // this is an entire show search not an episode nor a season
        ScrapeDetailResult detail = mScraper.getDetails(result, b);
        BaseTags tags = detail.tag;

        // In theory we should get a ShowTags here but in practice we did a search for Episodes.
        // Hence we need to get the ShowTags from the EpisodeTags
        if (tags instanceof EpisodeTags) {
            // replace episodeTags by showTags
            tags = ((EpisodeTags)tags).getShowTags();
            // but keep title of the result which is a show
            if (tags != null) tags.setTitle(result.getTitle());
        }

        if (tags == null) {
            // 2015: I didn't test this case...
            tags = buildNewShowTags(result.getTitle());
        }

        if (log.isDebugEnabled()) log.debug("put in mTagsToSearchResultMap: {}", tags);
        mTagsToSearchResultMap.put(tags, result);

        return tags;
    }

    private static ShowTags buildNewShowTags(String showTitle) {
        ShowTags showTags = new ShowTags();
        showTags.setTitle(showTitle);
        return showTags;
    }

    @Override
    protected void saveTagsAndFinish(BaseTags newTags) {
        // In theory we should get a ShowTags here but in practice we did a search for Episodes.
        // Hence we need to get the ShowTags from the EpisodeTags
        if (newTags instanceof ShowTags) {
            final ShowTags newShowTags = (ShowTags)newTags;
            // The shared Match Preview already required explicit Use This Match.
            mEpisodeSaveTask = new EpSaveTask();
            mEpisodeSaveTask.execute(newShowTags);
        }
        else {
            if (log.isDebugEnabled()) log.debug("saveTags error should not get a {}", newTags.getClass().getCanonicalName());
            Toast.makeText(getActivity(), R.string.error, Toast.LENGTH_SHORT).show();
        }
    }
    /** Leaving the page (Home, or the screen going to sleep) does not stop a save: it finishes, and shows on return. */
    @Override
    public void onResume() {
        super.onResume();
        if (mEpisodeSaveTask != null)
            mEpisodeSaveTask.showResult();
    }

    @Override
    public void onDestroy() {
        if (mEpisodeSaveTask != null)
            mEpisodeSaveTask.closePanel();
        super.onDestroy();
    }

    private class EpSaveTask {

        final int PROGRESS_ID_MAX = -3;
        final int PROGRESS_ID_FINALIZING = -2;

        final Context mContext;
        NovaProgressDialog mProgressDialog;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private boolean mSaved;
        private ShowTags mNewShow;

        public EpSaveTask() {
            mContext = requireContext().getApplicationContext();
        }

        void execute(ShowTags showTags) {
            // onPreExecute equivalent — runs on main thread before background work
            // TODO with progressBar https://stackoverflow.com/questions/56627616/how-to-show-a-progressbar-example-with-percentage-in-android
            mProgressDialog = new NovaProgressDialog(requireActivity());
            mProgressDialog.setTitle(R.string.scrap_change_title);
            mProgressDialog.setMessage(getString(R.string.scrap_change_initializing));
            mProgressDialog.setProgressStyle(NovaProgressDialog.STYLE_HORIZONTAL);
            mProgressDialog.setIndeterminate(false);
            mProgressDialog.setCancelable(false);
            mProgressDialog.show();

            executor.execute(() -> {
                ShowTags newShow = null;
                int episodeCount = 0;
                try {
                    // step 1: find all episodes in database that belong to the old show
                    List<EpisodeTags> episodeList = getEpisodeList(mShowId);
                    episodeCount = episodeList == null ? 0 : episodeList.size();
                    if (log.isDebugEnabled()) {
                        log.debug("--------------------\nAll episodes in database that belong to the old show:");
                        for (EpisodeTags et : episodeList) {
                            if (log.isDebugEnabled()) log.debug("      S{} E{} {}", et.getSeason(), et.getEpisode(), et.getTitle());
                        }
                        if (log.isDebugEnabled()) log.debug("--------------------");
                    }
                    // step 2: save new show / episode info for those
                    newShow = handleSave(showTags, episodeList);
                    if (log.isDebugEnabled()) log.debug("save finished");
                } catch (Exception e) {
                    log.error("EpSaveTask failed", e);
                } finally {
                    executor.shutdown();
                }
                final ShowTags finalNewShow = newShow;
                // R110: a whole show saved, with how many episodes were refreshed.
                com.archos.mediacenter.video.diagnostics.Diagnostics.event("fix_match_saved", "kind", "show",
                    "saved", finalNewShow != null, "episodes", episodeCount);
                handler.post(() -> {
                    mSaved = true;
                    mNewShow = finalNewShow;
                    if (isResumed())
                        showResult();
                });
            });
        }

        /** Closes the page once the save has ended; while the page is out of sight it waits for the return. */
        void showResult() {
            if (!mSaved)
                return;
            closePanel();
            Activity activity = requireActivity();
            if (mNewShow != null) {
                Intent resultIntent = new Intent();
                resultIntent.putExtra(FixMatchActivity.EXTRA_TVSHOW_ID, mNewShow.getId());
                resultIntent.putExtra(FixMatchActivity.EXTRA_TVSHOW_NAME, mNewShow.getTitle());
                activity.setResult(Activity.RESULT_OK, resultIntent);
            } else {
                Toast.makeText(activity, R.string.error, Toast.LENGTH_SHORT).show();
            }
            activity.finish();
        }

        void closePanel() {
            if (mProgressDialog != null)
                mProgressDialog.dismiss();
            mProgressDialog = null;
        }

        private void updateProgress(int... values) {
            handler.post(() -> {
                if (!isAdded() || mProgressDialog == null) return;
                if (values[0] == PROGRESS_ID_MAX) {
                    mProgressDialog.setMax(values[1]);
                } else if (values[0] == PROGRESS_ID_FINALIZING) {
                    mProgressDialog.setMessage(getString(R.string.scrap_change_finalizing));
                } else {
                    mProgressDialog.setProgress(values[0]);
                    mProgressDialog.setMessage(getString(R.string.episode_identification, values[1], values[2]));
                }
            });
        }

        /**
         * Get the list of episodes in the DB for the given show
         * @param showId
         * @return
         */
        private List<EpisodeTags> getEpisodeList(long showId) {
            return episodesOf(mContext, showId);
        }

        /**
         *
         * @param newShow the new show to save
         * @param targetEpisodesList the list of episode that are in the DB and must be changed from oldShow to newShow
         * @return the new show with its ID set up
         */
        private ShowTags handleSave(ShowTags newShow, List<EpisodeTags> targetEpisodesList) {
            updateProgress(PROGRESS_ID_MAX, targetEpisodesList.size());

            // TODO make this nicer
            NfoWriter.ExportContext exportContext = null;
            if (NfoWriter.isNfoAutoExportEnabled(mContext)) {
                exportContext = new NfoWriter.ExportContext();
            }

            DebugTimer t = new DebugTimer();

            // Get all episodes for the new show
            SearchResult sr = mTagsToSearchResultMap.get(newShow); // Get the searchResult from the map we built for it
            Bundle b = new Bundle();
            // TODO MARC not sure we need all
            b.putBoolean(Scraper.ITEM_REQUEST_ALL_EPISODES, true);
            b.putBoolean(Scraper.ITEM_REQUEST_REFRESH_SHOW_METADATA, true);
            // Only the actual confirmed save needs every season: getTagFromSearchResult()
            // above reuses this same bundle shape for a lightweight preview per candidate
            // in the results list, where fetching all seasons per candidate would be wasteful.
            b.putBoolean(Scraper.ITEM_REQUEST_ALL_SEASONS, true);
            ScrapeDetailResult detail = Scraper.getDetails(sr, b);
            HashMap<String, EpisodeTags> epMap = null;
            if (detail.isOkay()) {
                if (detail.tag instanceof EpisodeTags)
                    newShow = ((EpisodeTags)detail.tag).getShowTags();
                Bundle episodeList = detail.extras;
                epMap = toMap(episodeList);
                if (log.isDebugEnabled()) {
                    log.debug("handleSave: full TMDb refresh returned show onlineId={} original_language={} original_title={} spoken_languages={} episodes={}",
                            newShow == null ? -1 : newShow.getOnlineId(),
                            newShow == null ? null : newShow.getOriginalLanguage(),
                            newShow == null ? null : newShow.getOriginalTitle(),
                            newShow == null ? null : newShow.getSpokenLanguages(),
                            epMap == null ? -1 : epMap.size());
                }
            } else {
                // TODO: if notOkay then epMap is null -> should be handled
                log.warn("handleSave: episode details NOK!");
                // scraping nok thus we assume that this is the wrong tv show selected for manual scraping and trigger abort
                return null;
            }
            if (log.isDebugEnabled()) {
                log.debug("--------------------\nAll episodes for the new show:");
                for (String key : epMap.keySet()) {
                    if (log.isDebugEnabled()) log.debug("epMap {} -> {} {} {}", key, epMap.get(key).getShowTitle(), epMap.get(key).getSeason(), epMap.get(key).getEpisode());
                }
                if (log.isDebugEnabled()) log.debug("--------------------");
            }

            // Update all episodes
            List<Long> manualOwners = new ArrayList<>();
            for (EpisodeTags episode : targetEpisodesList) {
                manualOwners.add(episode.getVideoId());
            }
            try {
                MediaMatchManualChanges.mark(mContext, manualOwners);
            } catch (IOException unavailable) {
                log.warn("Manual matching protection unavailable", unavailable);
                return null;
            }
            Rematch rematch = new Rematch(mContext, manualOwners);
            final long newShowId = newShow.save(mContext, 0); // second argument is not used in case of ShowTags
            if(newShowId<=0)return null;
            newShow.setId(newShowId);
            int size = targetEpisodesList.size();
            int i = 1;
            ArrayList<ContentProviderOperation> opList = new ArrayList<ContentProviderOperation>();
            Map<String, Long> poster2IdMap = createPosterIdMap(mContext, newShowId);
            for (EpisodeTags oldEpisodeTag : targetEpisodesList) {
                log.info("Saving " + (i++) + " of " + size + " episodes.");
                EpisodeTags newEpisodeTag = getEpisode(epMap, oldEpisodeTag.getEpisode(), oldEpisodeTag.getSeason(), newShow);
                newEpisodeTag.setVideoId(oldEpisodeTag.getVideoId());
                newEpisodeTag.setShowId(newShowId);
                newEpisodeTag.setFile(oldEpisodeTag.getFile());
                newEpisodeTag.downloadPicture(mContext); //download before saving
                newEpisodeTag.addSaveOperation(opList, poster2IdMap);
                newEpisodeTag.downloadPoster(mContext);

                if (exportContext != null) {
                    Uri file = newEpisodeTag.getFile();
                    if (file != null) {
                        try {
                            NfoWriter.export(file, newEpisodeTag, exportContext);
                        } catch (IOException e) {
                            // ignored, probably not writable smb share
                        }
                    }
                }
                updateProgress(i, newEpisodeTag.getSeason(), newEpisodeTag.getEpisode());
            }
            if (exportContext != null) {
                // drain the queued NFO exports for this batch before returning
                NfoWriter.awaitPendingExports();
            }
            updateProgress(PROGRESS_ID_FINALIZING);
            log.info("preparations took:" + t.step());
            if (opList.size() > 0) {
                try {
                    mContext.getContentResolver().applyBatch(ScraperStore.AUTHORITY, opList);
                } catch (RemoteException e) {
                    log.error("handleSave failed", e);
                    return null;
                } catch (OperationApplicationException e) {
                    log.error("handleSave failed", e);
                    return null;
                }
            }
            rematch.saved();
            PreviewHomeRows.reconcileShowIdentity(mContext,mShowId,newShowId);
            TraktService.onNewVideo(mContext);
            log.info("saving in the end:" + t.step() + " thats:" + t.total());
            return newShow;
        }

        private final String[] POSTER_ID_PROJ = {
                ScraperStore.ShowPosters.ID,        // 0
                ScraperStore.ShowPosters.LARGE_FILE // 1
        };

        private Map<String, Long> createPosterIdMap(Context context, long showId) {
            HashMap<String, Long> result = new HashMap<String, Long>();
            ContentResolver cr = context.getContentResolver();
            Uri uri = ContentUris.withAppendedId(ScraperStore.ShowPosters.URI.BY_SHOW_ID, showId);
            Cursor c = cr.query(uri, POSTER_ID_PROJ, null, null, null);
            if (c != null) {
                while (c.moveToNext()) {
                    Long id = Long.valueOf(c.getLong(0));
                    String path = c.getString(1);
                    result.put(path, id);
                }
                c.close();
            }
            return result;
        }

        private EpisodeTags getEpisode(Map<String, EpisodeTags> map, int episode, int season, ShowTags show) {
            // TODO: handle map being null to avoid crash
            // Note: map is keyed "showId|season|episode|language" (see ShowIdEpisodes.getEpisodes),
            // not "season|episode", so look it up by matching fields instead of guessing the key.
            EpisodeTags newEpTag = null;
            if (map != null) {
                for (EpisodeTags candidate : map.values()) {
                    if (candidate.getSeason() == season && candidate.getEpisode() == episode) {
                        newEpTag = candidate;
                        break;
                    }
                }
            }
            if (newEpTag == null) {
                newEpTag = new EpisodeTags();
                // assume episode / season of request
                newEpTag.setSeason(season);
                newEpTag.setEpisode(episode);
                newEpTag.setShowTags(show);
                // also check if there is a poster
                List<ScraperImage> posters = show.getPosters();
                if (posters != null) {
                    if (log.isDebugEnabled()) log.debug( "getEpisode: posters not null");
                    for (ScraperImage image : posters) {
                        if (image.getSeason() == season) {
                            if (log.isDebugEnabled()) log.debug( "getEpisode: posters download poster:{}", image.getLargeUrl());
                            newEpTag.setPosters(image.asList());
                            newEpTag.downloadPoster(mContext);
                            break;
                        }
                    }
                } else {
                    if (log.isDebugEnabled()) log.debug( "getEpisode: posters is null!");
                }
            }
            return newEpTag;
        }

        @SuppressWarnings("deprecation") // getParcelable: API 33+ branch uses typed form; else branch suppressed
        private HashMap<String, EpisodeTags> toMap(Bundle b) {
            int size = (b!=null) ? b.size() : 0;
            HashMap<String, EpisodeTags> result = new HashMap<String, EpisodeTags>(size);
            if (b != null) {
                b.setClassLoader(BaseTags.class.getClassLoader());
                for (String key : b.keySet()) {
                    result.put(key, Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ? b.getParcelable(key, EpisodeTags.class)
                            : b.<EpisodeTags>getParcelable(key));
                }
            }
            return result;
        }
    }
}
