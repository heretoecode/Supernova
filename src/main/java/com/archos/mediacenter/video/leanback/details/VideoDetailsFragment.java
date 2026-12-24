// Copyright 2017 Archos SA
// Copyright 2020 Courville Software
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

package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import com.archos.mediacenter.video.data.LibraryRowsLoader;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediacenter.video.leanback.Deletion;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewVariants;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.PreviewVersionsDialog;
import com.archos.mediacenter.video.leanback.Removal;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.streaming.StreamingActions;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.transition.Slide;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Toast;

import java.io.File;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.leanback.widget.Action;
import androidx.fragment.app.Fragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.environment.NetworkState;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.NetworkInitialization;
import com.archos.mediacenter.filecoreextension.UriUtils;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.utils.videodb.XmlDb;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.utils.LibrarySortPreferences;
import com.archos.mediacenter.video.browser.BrowserByIndexedVideos.lists.ListDialog;
import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.NonIndexedVideo;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;
import com.archos.mediacenter.video.info.VideoInfoCommonClass;
import com.archos.mediacenter.video.leanback.CompatibleCursorMapperConverter;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.leanback.overlay.Overlay;
import com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediacenter.video.utils.ExternalPlayerResultListener;
import com.archos.mediacenter.video.utils.ExternalPlayerWithResultStarter;
import com.archos.mediacenter.video.utils.PlayUtils;
import com.archos.mediacenter.video.leanback.OnlineSubtitlesList;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStoreImportImpl;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ScraperImage;
import com.archos.mediascraper.ScraperTrailer;

import java.util.Map;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/** The film or episode's Details: fills the page and does what its buttons say. */
public class VideoDetailsFragment extends Fragment
    implements LoaderManager.LoaderCallbacks<Cursor>, XmlDb.ResumeChangeListener, ExternalPlayerWithResultStarter {
    private static final Logger log = LoggerFactory.getLogger(VideoDetailsFragment.class);

    /** The title, a serialized Video: every way in hands it over. */
    public static final String EXTRA_VIDEO = "VIDEO";
    public static final String EXTRA_LIST_ID = "list_id";
    public static final String EXTRA_FORCE_VIDEO_SELECTION = "force_video_selection";

    public static final int PLAY_ACTIVITY_REQUEST_CODE = 990;

    private PreviewMoviePage mPreviewMovie;
    private ScraperImage mPreviewPosterSelection, mPreviewBackdropSelection;
    private ExecutorService mPreviewWorker;
    /** The episodes of the show an episode is of, for its Episodes tab; the long read of the library isn't in its way. */
    private ExecutorService mShowWorker;
    private ShowReading mShowReading;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        FrameLayout container = new FrameLayout(requireContext());
        mPreviewMovie = new PreviewMoviePage(requireActivity(), () -> mActions, action -> {
            act(action);
            if (mVideo != null)
                mPreviewMovie.bind(mVideo);
        });
        mPreviewMovie.setArtworkPanel(this::showArtworkPanel);
        // DETAILS.md › Subtitles: the side panel's Subtitle Files and Find subtitles online.
        mPreviewMovie.setSubtitleActions(this::performSubtitleChoose, this::performSubtitleDownload);
        mPreviewMovie.setSubtitleFiles(this::subtitleFileNames);
        container.addView(mPreviewMovie, new FrameLayout.LayoutParams(-1, -1));
        TopNavigation navigation =
            new TopNavigation(requireContext(), container, tab -> TopNavigation.leave(requireActivity(), tab),
                () -> mPreviewMovie != null && mPreviewMovie.atTop());
        navigation.selectOrigin();
        mPreviewMovie.bind(mVideo);
        mPreviewMovie.focusInFirstFrame();
        return navigation;
    }

    /** Back, asked of the page first ({@link com.archos.mediacenter.video.leanback.PageBack}). */
    boolean back() {
        return mPreviewMovie != null && mPreviewMovie.back();
    }

    /**
     * J2 Play Which Copy (owner, 6 Dec 2026; versions-and-folders/tv/01, 02; replaces R5's one-line menu): Play opens
     * a list beside it, one two-line row per copy (facts; where it is), the last played first and marked so, then
     * "Always play the one I choose". With that on, Play plays the chosen copy straight away; if its file can't be
     * found, the best other copy plays and a notice says so.
     */
    private void playVersionMenu(View anchor) {
        PreviewVariants.initialize(requireContext());
        List<Video> copies = new ArrayList<>(mVideoList);
        Video picked = PreviewVariants.pickedByHand(requireContext(), copies);
        if (PlayWhichCopy.always(requireContext()) && picked != null) {
            if (PreviewVariants.reachable(requireContext(), picked)) {
                playCopy(picked);
                return;
            }
            List<Video> others = new ArrayList<>(copies);
            others.remove(picked);
            others.sort(PreviewVariants.BEST_FIRST);
            if (!others.isEmpty() && PreviewVariants.reachable(requireContext(), others.get(0))) {
                Video other = others.get(0);
                com.archos.mediacenter.video.diagnostics.Diagnostics.event("copy_fell_back", "missing",
                    PreviewVariants.safeLocation(picked.getFileUri()).startsWith("Local") ? "local" : "network");
                PlaceName places = new PlaceName(requireContext());
                PreviewNotice.show(requireContext(), PlayWhichCopy.fellBackNotice(
                    places.within(other.getFileUri()), places.within(picked.getFileUri())), false);
                playCopy(other);
                return;
            }
        }
        List<Video> variants = PlayWhichCopy.order(copies, PreviewVariants.BEST_FIRST);
        Video last = PlayWhichCopy.lastPlayed(variants);
        String[] labels = new String[variants.size() + 1];
        String[] icons = new String[labels.length];
        PlaceName places = new PlaceName(requireContext());
        for (int i = 0; i < variants.size(); i++) {
            Video copy = variants.get(i);
            String sound = PreviewMediaInfo.format(copy.getCalculatedBestAudioFormat());
            labels[i] = PlayWhichCopy.label(
                PlayWhichCopy.facts(copy.getMeasuredHeight(), PreviewVariants.dynamicRange(requireContext(), copy),
                                    sound),
                PlayWhichCopy.place(places.of(copy.getFileUri()), copy.getFileUri(), copy.getSize()),
                copy == last);
            icons[i] = "film";
        }
        int always = variants.size();
        labels[always] = PlayWhichCopy.alwaysLabel();
        icons[always] = "check";
        int ticked = PlayWhichCopy.always(requireContext()) ? always : -1;
        PreviewDialog.menu(requireContext(), anchor, "Play Which Copy", labels, icons, ticked, n -> {
            if (n == always) {
                // The switch row: turning it on or off reopens the list with the new state.
                PlayWhichCopy.setAlways(requireContext(), !PlayWhichCopy.always(requireContext()));
                anchor.post(() -> playVersionMenu(anchor));
                return;
            }
            playCopy(variants.get(n));
        });
    }

    /** Plays one copy, remembering it as the chosen one and carrying the title's place across copies. */
    private void playCopy(Video chosen) {
        PreviewVariants.remember(requireActivity(), chosen);
        if (mVideo != null && chosen.getId() != mVideo.getId()) {
            chosen.setAutomaticResumeMs(mVideo.getResumeMs());
            chosen.setRemoteResumeMs(mVideo.getRemoteResumeMs());
        }
        PlayUtils.startVideo(requireActivity(), chosen, PlayerActivity.RESUME_FROM_LAST_POS, false, -1, null, -1);
    }

    private void showPreviewVersions() {
        List<Video> variants = new ArrayList<>(mVideoList);
        variants.sort(PreviewVariants.BEST_FIRST);
        PreviewVersionsDialog.show(requireActivity(), variants, mVideo, video -> {
            // Switching encode keeps the already selected title's playback position.
            video.setAutomaticResumeMs(mVideo.getResumeMs());
            video.setRemoteResumeMs(mVideo.getRemoteResumeMs());
            mSelectCurrentVideo = true;
            mVideo = video;
            fill(mVideo);
        });
    }

    private void showArtworkPanel() {
        PreviewArtworkPanel.show(requireContext(), mBackdrops, mPreviewBackdropSelection, mPosters,
            mPreviewPosterSelection, uri -> {
                if (mPreviewMovie != null)
                    mPreviewMovie.previewArtwork(uri);
            }, (image, poster, done) -> {
                Consumer<Boolean> complete = saved -> {
                    if (saved) {
                        if (poster)
                            mPreviewPosterSelection = image;
                        else
                            mPreviewBackdropSelection = image;
                    }
                    done.accept(saved);
                };
                if (poster) {
                    mPosterSaverTask = new PosterSaverTask(
                        getActivity(), mVideo instanceof Episode ? ((Episode) mVideo).getSeasonNumber() : -1);
                    mPosterSaverTask.execute(image, complete);
                } else {
                    mBackdropSaverTask = new BackdropSaverTask(getActivity());
                    mBackdropSaverTask.execute(image, complete);
                }
            });
    }

    /** The title on the page; a new object each time the library is read. */
    private Video mVideo;

    /** Back from the player: what changed meanwhile wasn't heard here. */
    private boolean mResumeFromPlayer;

    private boolean mFirstOnResume = true;

    /** The player went on to another title: the page is filled anew. */
    private boolean mPlayerWentOn;

    private Overlay mOverlay;

    /** What can be done with the title: the page's buttons and More menu read it. */
    private VideoActionAdapter mActions;

    private VideoInfoTask mVideoInfoTask;
    private FullScraperTagsTask mFullScraperTagsTask;
    private SubtitleFilesListerTask mSubtitleFilesListerTask;
    private PosterSaverTask mPosterSaverTask;
    private BackdropSaverTask mBackdropSaverTask;

    /** The posters and backdrops there are to choose from (Change artwork). */
    private List<ScraperImage> mPosters = Collections.emptyList();
    private List<ScraperImage> mBackdrops = Collections.emptyList();
    /** The title's picture kept here, for the player to show while the film is made ready. */
    private File mKeptPicture;

    /** the next episode, if there is one */
    private Episode mNextEpisode;
    private boolean mHasRetrievedDetails;
    private Handler mHandler;
    /** Every copy of the title, and how many of them the page was told of. */
    private final ArrayList<Video> mVideoList = new ArrayList<>();
    private int mCopiesShown;
    private boolean giveOldVideo;
    private boolean mSelectCurrentVideo;
    private final HashMap<Uri, List<SubtitleManager.SubtitleFile>> mSubtitleListCache = new HashMap<>();
    private final HashMap<String, VideoMetadata> mVideoMetadateCache = new HashMap<>();
    private Uri mLastIndexed;
    private boolean mShouldUpdateRemoteResume;
    private boolean mShouldDisplayRemoveFromList;

    private final ActivityResultLauncher<Intent> playLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
            result
            -> ExternalPlayerResultListener.getInstance().onActivityResult(
                PLAY_ACTIVITY_REQUEST_CODE, result.getResultCode(), result.getData()));

    /** A subtitle was saved: list the files beside the video again. */
    private void subtitleSaved() {
        if (mSubtitleFilesListerTask != null) {
            mSubtitleFilesListerTask.cancel();
        }
        mSubtitleFilesListerTask = new SubtitleFilesListerTask(getActivity());
        mSubtitleFilesListerTask.execute(mVideo);
    }

    @SuppressWarnings("deprecation")
    // getSerializableExtra: API 33+ branch uses typed form; else branch suppressed
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CustomApplication.resetLastVideoPlayed();
        Intent intent = requireActivity().getIntent();
        mShouldDisplayRemoveFromList = intent.getLongExtra(EXTRA_LIST_ID, -1) != -1;
        mSelectCurrentVideo = intent.getBooleanExtra(EXTRA_FORCE_VIDEO_SELECTION, false);
        mVideo = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ? intent.getSerializableExtra(EXTRA_VIDEO, Video.class)
            : (Video) intent.getSerializableExtra(EXTRA_VIDEO);
        mHandler = new Handler(Looper.getMainLooper());
        XmlDb.getInstance().addResumeChangeListener(this);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);

        // Invalidate subtitle cache when fragment is destroyed to ensure fresh enumeration on next browse
        if (mVideo != null) {
            SubtitleManager.invalidateCache(mVideo.getFileUri());
        }
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mOverlay = new Overlay(this);
        PreviewMoviePage page = mPreviewMovie;
        mPreviewWorker = Executors.newSingleThreadExecutor();
        PreviewLibraryLoader.whole(requireContext(), mPreviewWorker, library -> {
            if (mPreviewMovie == page)
                page.setSnapshot(library);
        });
        if (mVideo instanceof Episode) {
            Context app = requireContext().getApplicationContext();
            mShowWorker = Executors.newSingleThreadExecutor();
            mShowReading = new ShowReading(app, mShowWorker, () -> episodesAround(app), page::setEpisodes);
        }
        // From what the card already knew, at once; the library's own answer follows (onLoadFinished).
        fill(mVideo);
    }

    /** The show of the episode on the page, which may be another one after the player. On the reading's own thread. */
    private ShowFiles episodesAround(Context app) {
        Video now = mVideo;
        return now == null ? null : ShowFiles.around(app, now.getId());
    }

    @Override
    public void onDestroyView() {
        mPreviewWorker.shutdownNow();
        if (mShowWorker != null)
            mShowWorker.shutdownNow();
        mShowReading = null;
        mPreviewMovie = null;
        if (mActions != null)
            StreamingActions.cancel(mActions);
        mOverlay.destroy();
        super.onDestroyView();
    }

    @Override
    public void onStop() {
        // Cancel all the async tasks
        // please be aware that even after stopping, the async task continues until background task has finished
        if (mVideoInfoTask != null)
            mVideoInfoTask.cancel();
        if (mFullScraperTagsTask != null)
            mFullScraperTagsTask.cancel();
        if (mSubtitleFilesListerTask != null)
            mSubtitleFilesListerTask.cancel();
        if (mPosterSaverTask != null)
            mPosterSaverTask.cancel();
        if (mBackdropSaverTask != null)
            mBackdropSaverTask.cancel();
        XmlDb.getInstance().removeParseListener(mRemoteDbObserver);
        XmlDb.getInstance().removeResumeChangeListener(this);
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mActions != null)
            StreamingActions.refresh(mActions);
        mShouldUpdateRemoteResume = true;
        mOverlay.resume();
        followThePlayer();
        // The first read of the library, or one more after the player: what it changed wasn't heard meanwhile.
        if (mFirstOnResume || mResumeFromPlayer)
            LoaderManager.getInstance(this).restartLoader(1, null, this);
        if (!mFirstOnResume && mResumeFromPlayer)
            listSubtitles(mVideo);
        mResumeFromPlayer = false;
        mFirstOnResume = false;
        if (mShowReading != null)
            mShowReading.start();
    }

    /** The player went on to another title (the next episode, say): the page is about that one now. */
    private void followThePlayer() {
        long playedId = CustomApplication.getLastVideoPlayedId();
        Uri played = CustomApplication.getLastVideoPlayedUri();
        boolean another = playedId >= 0 && mVideo.getId() != playedId
            || played != null && !mVideo.getFileUri().equals(played);
        if (!another)
            return;
        LibraryRead copies = played != null ? LibraryRows.copies(played.toString()) : LibraryRows.copies(playedId);
        try (Cursor c = copies.read(getActivity())) {
            Video found = findPlayedVideoInCursor(c, playedId, played);
            if (found != null) {
                mVideo = found;
                mPlayerWentOn = true;
            }
        }
        mFirstOnResume = true;
    }

    private Video findPlayedVideoInCursor(Cursor cursor, long playerVideoId, Uri playerVideoUri) {
        if (cursor == null || !cursor.moveToFirst())
            return null;
        CompatibleCursorMapperConverter mapper = new CompatibleCursorMapperConverter(new VideoCursorMapper());
        Video fallback = null;
        do {
            Video video = (Video) mapper.convert(cursor);
            if (fallback == null)
                fallback = video;
            if (isPlayedVideo(video, playerVideoId, playerVideoUri))
                return video;
        } while (cursor.moveToNext());
        return fallback;
    }

    private boolean isPlayedVideo(Video video, long playerVideoId, Uri playerVideoUri) {
        if (video == null)
            return false;
        if (playerVideoId >= 0 && video.getId() == playerVideoId)
            return true;
        Uri videoUri = video.getFileUri();
        return playerVideoUri != null && videoUri != null
            && (playerVideoUri.equals(videoUri) || playerVideoUri.toString().equals(videoUri.toString()));
    }

    @Override
    public void onPause() {
        super.onPause();
        mOverlay.pause();
        if (mShowReading != null)
            mShowReading.stop();
    }

    /** What was read of the file says there is nothing in it to play; not read yet, it is taken as playable. */
    private boolean isFilePlayable() {
        VideoMetadata facts = mVideo.getMetadata();
        return facts == null || facts.getFileSize() != 0 || facts.getVideoTrack() != null
            || facts.getAudioTrackNb() != 0;
    }

    private void play(int resume, int position) {
        if (!isFilePlayable()) {
            Toast.makeText(getActivity(), R.string.player_err_cantplayvideo, Toast.LENGTH_SHORT).show();
            return;
        }
        startPlayer(resume, position);
    }

    private void startPlayer(int resume, int position) {
        mResumeFromPlayer = true;
        PlayUtils.startVideo(getActivity(), mVideo, resume, false, position, this,
            getActivity().getIntent().getLongExtra(EXTRA_LIST_ID, -1));
    }

    /** Does what a button of the page, or a row of its More menu, says. */
    private void act(Action action) {
        if (mVideo != null && mKeptPicture != null)
            mVideo.setPreviewBackdrop(Uri.fromFile(mKeptPicture).toString());
        if (StreamingActions.onClick(action))
            return;
        switch ((int) action.getId()) {
            case VideoActionAdapter.ACTION_LOCAL_RESUME:
                play(PlayerActivity.RESUME_FROM_LOCAL_POS, mVideo.getResumeMs());
                break;
            case VideoActionAdapter.ACTION_RESUME:
                play(PlayerActivity.RESUME_FROM_LAST_POS, mVideo.getResumeMs());
                break;
            case VideoActionAdapter.ACTION_REMOTE_RESUME:
                startPlayer(PlayerActivity.RESUME_FROM_REMOTE_POS, mVideo.getRemoteResumeMs());
                break;
            case VideoActionAdapter.ACTION_PLAY_FROM_BEGIN:
            case VideoActionAdapter.ACTION_PLAY:
                play(PlayerActivity.RESUME_NO, -1);
                break;
            case VideoActionAdapter.ACTION_LIST_EPISODES:
                if (mVideo instanceof Episode)
                    openTheShow();
                break;
            case VideoActionAdapter.ACTION_NEXT_EPISODE:
                if (mNextEpisode != null)
                    goOnTo(mNextEpisode);
                break;
            case VideoActionAdapter.ACTION_INDEX:
                VideoStore.requestIndexing(mVideo.getFileUri(), getActivity());
                break;
            case VideoActionAdapter.ACTION_UNINDEX:
                Removal.andClose(requireActivity(), mVideo);
                break;
            case VideoActionAdapter.ACTION_SCRAP:
                if (!NetworkState.isNetworkConnected(getActivity()))
                    Toast.makeText(getActivity(), R.string.scrap_no_network, Toast.LENGTH_SHORT).show();
                else
                    startActivity(new Intent(getActivity(), FixMatchActivity.class)
                                      .putExtra(FixMatchActivity.EXTRA_VIDEO, mVideo));
                break;
            case VideoActionAdapter.ACTION_ADD_TO_LIST:
                Bundle bundle = new Bundle();
                bundle.putSerializable(ListDialog.EXTRA_VIDEO, mVideo);
                ListDialog dialog = new ListDialog();
                dialog.setArguments(bundle);
                dialog.show(getParentFragmentManager(), "list_dialog");
                break;
            case VideoActionAdapter.ACTION_REMOVE_FROM_LIST:
                removeFromList();
                break;
            case VideoActionAdapter.ACTION_MARK_AS_WATCHED:
                DbUtils.markAsRead(getActivity(), mVideo);
                getActivity().setResult(Activity.RESULT_OK);
                break;
            case VideoActionAdapter.ACTION_MARK_AS_NOT_WATCHED:
                DbUtils.markAsNotRead(getActivity(), mVideo);
                getActivity().setResult(Activity.RESULT_OK);
                break;
            default:
                break;
        }
    }

    private void openTheShow() {
        // ShowId is obtained via EpisodeTags
        EpisodeTags tagsE = (EpisodeTags) mVideo.getFullScraperTags(getActivity());
        // 0.159.1 item 5: Supernova's own show Details, which reads the show itself.
        Intent intent = PreviewShowActivity.intent(getActivity(), tagsE.getShowId());
        leaveFor(intent);
    }

    /** Another page takes this one's place; this one closes once it is covered, else it breaks the animation. */
    private void leaveFor(Intent page) {
        mOverlay.hide(); // hide the top-right overlay else it slides across the screen!
        startActivity(page, ActivityOptions.makeSceneTransitionAnimation(getActivity()).toBundle());
        mHandler.postDelayed(() -> {
            Activity activity = getActivity();
            if (activity != null)
                activity.finish(); // better safe than sorry
        }, 1000);
    }

    /** The next episode, on this same page. */
    private void goOnTo(Episode next) {
        if (mSubtitleFilesListerTask != null)
            mSubtitleFilesListerTask.cancel();
        if (mVideoInfoTask != null)
            mVideoInfoTask.cancel();
        mVideo = next;
        mShouldUpdateRemoteResume = true;
        mNextEpisode = null;
        fill(next);
        if (isAdded())
            LoaderManager.getInstance(this).restartLoader(1, null, this);
    }

    private void removeFromList() {
        BaseTags metadata = mVideo.getFullScraperTags(getActivity());
        boolean isEpisode = metadata instanceof EpisodeTags;
        VideoStore.VideoList.VideoItem videoItem =
            new VideoStore.VideoList.VideoItem(-1, !isEpisode ? (int) metadata.getOnlineId() : -1,
                isEpisode ? (int) metadata.getOnlineId() : -1, VideoStore.List.SyncStatus.STATUS_DELETED);
        getActivity().getContentResolver().update(
            VideoStore.List.getListUri(getActivity().getIntent().getLongExtra(EXTRA_LIST_ID, -1)),
            videoItem.toContentValues(), videoItem.getDBWhereString(), videoItem.getDBWhereArgs());
        mShouldDisplayRemoveFromList = false;
        mActions = new VideoActionAdapter(getActivity(), mVideo, false, mNextEpisode, mVideo instanceof Episode);
        TraktService.sync(ArchosUtils.getGlobalContext(), TraktService.FLAG_SYNC_AUTO);
    }

    //--------------------------------------------------------------------
    // Implements LoaderCallbacks<Cursor>
    // A loader keeps it updated from the DB using the Loader framework
    //--------------------------------------------------------------------
    @Override
    public Loader<Cursor> onCreateLoader(int i, Bundle bundle) {
        return new LibraryRowsLoader(getActivity(), mVideo.isIndexed() ? LibraryRows.copies(mVideo.getId())
                                                                       : LibraryRows.copies(mVideo.getFilePath()));
    }

    private XmlDb.ParseListener mRemoteDbObserver = new XmlDb.ParseListener() {
        @Override
        public void onParseFail(XmlDb.ParseResult parseResult) {
            XmlDb.getInstance().removeParseListener(this);
        }

        @Override
        public void onParseOk(XmlDb.ParseResult result) {
            if (getActivity() == null || !result.success)
                return;
            VideoDbInfo videoInfo = XmlDb.getInstance().getEntry(mVideo.getFileUri());
            if (videoInfo == null)
                return;
            mVideo.setRemoteResumeMs(videoInfo.resume);
            // Update the actions if there is a network resume
            if (mActions != null)
                mActions.updateRemoteResume(getActivity(), mVideo);
        }
    };

    @Override
    public void onLoadFinished(Loader<Cursor> cursorLoader, Cursor cursor) {
        if (getActivity() == null)
            return;
        if (cursor.getCount() < 1 && goesOnWithoutItsFile())
            return;
        Video oldVideoObject = mVideo;
        mVideoList.clear();

        // Getting an empty cursor here means that the video is not indexed
        if (cursor.getCount() < 1) {
            // Not in the library any more, perhaps: the same file, by the address and name it had.
            mVideo = new NonIndexedVideo(oldVideoObject.getStreamingUri(), oldVideoObject.getFileUri(),
                oldVideoObject.getName(), oldVideoObject.getPosterUri());
            // It was looked up by its number, which it no longer has; from now on by its path, to hear of it again.
            if (oldVideoObject.isIndexed())
                LoaderManager.getInstance(this).restartLoader(1, null, this);
        } else {
            cursor.moveToFirst();
            mVideo = null;
            VideoCursorMapper cursorMapper = new VideoCursorMapper();
            cursorMapper.publicBindColumns(cursor);
            do {
                Video video = (Video) cursorMapper.publicBind(cursor);
                mVideoList.add(video);
                if (!mSelectCurrentVideo) {
                    // get most advanced video
                    if (video.getLastPlayed() > 0 && mVideo == null
                        || mVideo != null && video.getLastPlayed() > mVideo.getLastPlayed()) {
                        mVideo = video;
                    }
                } else if (oldVideoObject != null && video.getFileUri().equals(oldVideoObject.getFileUri())) {
                    mVideo = video;
                }
            } while (cursor.moveToNext());
            Video history = mVideo;
            Collections.sort(mVideoList, PreviewVariants.BEST_FIRST);
            mVideo = PreviewVariants.choose(requireContext(), mVideoList);
            if (history != null && history.getResumeMs() > 0) {
                mVideo.setAutomaticResumeMs(history.getResumeMs());
                mVideo.setRemoteResumeMs(history.getRemoteResumeMs());
            }

            mSelectCurrentVideo = true;
            if (mVideo == null)
                mVideo = mVideoList.get(0);
            PreviewVariants.restoreTitleResume(mVideoList, mVideo);
        }

        // Keep the video decoder metadata if we already have it (we don't want to compute it again, it can be long)
        VideoMetadata alreadyRead = mVideoMetadateCache.get(mVideo.getFilePath());
        if (alreadyRead != null)
            mVideo.setMetadata(alreadyRead);

        Video before = giveOldVideo ? oldVideoObject : null;
        boolean changed = mPlayerWentOn || foundDifferencesRequiringDetailsUpdate(before, mVideo);
        mPlayerWentOn = false;
        if (changed)
            requestIndexAndScrap();
        askRemoteResume();
        mHasRetrievedDetails = true;
        // R436: straight away; it used to wait for a poster made ready for a page nobody could see.
        if (changed || mVideoList.size() > 1 && mCopiesShown != mVideoList.size())
            fill(mVideo);
        giveOldVideo = true;
    }

    /**
     * The library no longer has the file this page is about. While files are being deleted from here the page stays as
     * it is, until {@link #goesWith}; otherwise the title goes on with its next copy, when it has one.
     */
    private boolean goesOnWithoutItsFile() {
        if (mVideo == null || !mVideo.isIndexed())
            return false;
        if (Deletion.underWay(getActivity()))
            return true;
        mVideoList.removeIf(copy -> copy.getId() == mVideo.getId());
        if (mVideoList.isEmpty())
            return false;
        mVideo = PreviewVariants.choose(requireContext(), mVideoList);
        // Another file: the page is filled anew, not compared with itself
        giveOldVideo = false;
        LoaderManager.getInstance(this).restartLoader(1, null, this);
        return true;
    }

    /** Files were deleted from this page; these are the ones whose whole title went. */
    boolean goesWith(Set<Long> files) {
        if (mVideo != null && files.contains(mVideo.getId()))
            return true;
        if (isAdded())
            LoaderManager.getInstance(this).restartLoader(1, null, this);
        return false;
    }

    public void requestIndexAndScrap() {
        if (!PrivateMode.isActive()) {
            if (mVideo.getId() == -1 && mVideo.getFileUri() != null && !mVideo.getFileUri().equals(mLastIndexed)) {
                mLastIndexed = mVideo.getFileUri();
                if (UriUtils.isIndexable(mVideo.getFileUri())) {
                    final Uri uri = mVideo.getFileUri();
                    new Thread() {
                        @Override
                        public void run() {
                            if (!VideoStoreImportImpl.isNoMediaPath(uri))
                                VideoStore.requestIndexing(uri, getActivity(), false);
                        }
                    }.start();
                }
            }
        }
    }

    /** Where the title was left on another device, which its server keeps beside the file. */
    private void askRemoteResume() {
        if (!mShouldUpdateRemoteResume)
            return;
        mShouldUpdateRemoteResume = false;
        mVideo.setRemoteResumeMs(-1);
        if (FileUtils.isLocal(mVideo.getFileUri()) || !UriUtils.isCompatibleWithRemoteDB(mVideo.getFileUri()))
            return;
        XmlDb.getInstance().addParseListener(mRemoteDbObserver);
        XmlDb.getInstance().parseXmlLocation(mVideo.getFileUri());
    }

    private static boolean foundDifferencesRequiringDetailsUpdate(Video v1, Video v2) {
        return v1 == null || v2 == null || v1.getClass() != v2.getClass() || v1.getId() != v2.getId()
            || v1.hasScraperData() != v2.hasScraperData() || v1.getResumeMs() != v2.getResumeMs()
            || v1.isWatched() != v2.isWatched() || v1.isUserHidden() != v2.isUserHidden();
    }

    @Override
    public void onLoaderReset(Loader<Cursor> cursorLoader) {
    }

    @Override
    public void onResumeChange(Uri videoFile, int resumePercent) {
        if (!mHasRetrievedDetails || !isAdded() || isDetached() || !videoFile.equals(mVideo.getFileUri()))
            return;
        VideoDbInfo info = XmlDb.getEntry(videoFile);
        if (info == null)
            return;
        mVideo.setRemoteResumeMs(info.resume);
        mHandler.post(this::updateActions);
    }

    private void updateActions() {
        if (getActivity() == null)
            return;
        boolean episode = mVideo instanceof Episode;
        if (mActions == null)
            mActions =
                new VideoActionAdapter(getActivity(), mVideo, mShouldDisplayRemoveFromList, mNextEpisode, episode);
        else
            mActions.update(mVideo, mShouldDisplayRemoveFromList, mNextEpisode, episode);
    }

    @Override
    public void startActivityWithResultListener(Intent intent) {
        if (isAdded()) {
            playLauncher.launch(intent);
        } else {
            log.error("startActivityWithResultListener: fragment not added");
        }
    }

    /** The page filled with this title: what is known at once, the rest as each part has been read. */
    private void fill(Video video) {
        VideoMetadata alreadyRead = mVideoMetadateCache.get(video.getFilePath());
        if (alreadyRead != null)
            video.setMetadata(alreadyRead);
        updateActions();
        mCopiesShown = mVideoList.size();
        if (mPreviewMovie != null) {
            mPreviewMovie.bind(video);
            mPreviewMovie.setVersions(mVideoList.size(), this::showPreviewVersions);
            mPreviewMovie.setPlayVersions(this::playVersionMenu);
        }
        if (mFullScraperTagsTask != null)
            mFullScraperTagsTask.cancel();
        mFullScraperTagsTask = null;
        if (video.hasScraperData()) {
            mFullScraperTagsTask = new FullScraperTagsTask(getActivity());
            mFullScraperTagsTask.execute(video);
        }
        // Better before the file is read: this should be quicker.
        if (mSubtitleListCache.get(video.getFileUri()) == null
            && (mSubtitleFilesListerTask == null || !mSubtitleFilesListerTask.isLoading(video)))
            listSubtitles(video);
        if (mVideoInfoTask == null || !mVideoInfoTask.isLoading(video)) {
            if (mVideoInfoTask != null)
                mVideoInfoTask.cancel();
            mVideoInfoTask = new VideoInfoTask();
            mVideoInfoTask.execute(video);
        }
    }

    private class VideoInfoTask {
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private volatile boolean isCancelled = false;
        // Accessed only on the main thread, including the completion callback.
        private String startingPath;
        private boolean isFinished;

        boolean isLoading(Video video) {
            return !isCancelled && !isFinished && Objects.equals(startingPath, video.getFilePath());
        }

        void execute(Video video) {
            startingPath = video.getFilePath();
            final Activity activity = getActivity();
            if (activity == null) {
                cancel();
                return;
            }
            final Context context = activity.getApplicationContext();
            // Keep fragment cache access on the main thread.
            final VideoMetadata cachedMetadata = mVideoMetadateCache.get(startingPath);
            final Bundle headersBundle = activity.getIntent().getBundleExtra("headers");
            executor.execute(() -> {
                VideoMetadata result = null;
                try {
                    if (isCancelled || Thread.currentThread().isInterrupted())
                        return;
                    if (cachedMetadata != null) {
                        if (log.isDebugEnabled())
                            log.debug("metadata retrieved from cache {}", startingPath);
                        result = cachedMetadata;
                    } else {
                        // Pick up any HTTP headers forwarded from the external player intent (e.g. Stremio/debrid)
                        Map<String, String> headers = null;
                        if (headersBundle != null && !headersBundle.isEmpty()) {
                            headers = new HashMap<>();
                            for (String key : headersBundle.keySet()) {
                                String val = headersBundle.getString(key);
                                if (val != null)
                                    headers.put(key, val);
                            }
                            if (log.isDebugEnabled())
                                log.debug("VideoInfoTask: using {} HTTP headers from intent", headers.size());
                        } else {
                            if (log.isDebugEnabled())
                                log.debug("VideoInfoTask: no HTTP headers in activity intent");
                        }
                        NetworkInitialization.awaitReadyForSmb(video.getFileUri(), context);
                        if (isCancelled || Thread.currentThread().isInterrupted())
                            return;
                        VideoMetadata videoMetaData = VideoInfoCommonClass.retrieveMetadata(video, context, headers);
                        // Cancellation may have happened during SMB I/O. Discard its result
                        // before writing metadata back to the database or the fragment cache.
                        if (isCancelled || Thread.currentThread().isInterrupted())
                            return;
                        if (videoMetaData != null && video.isIndexed())
                            videoMetaData.save(context, startingPath);
                        result = videoMetaData;
                    }
                } catch (Exception e) {
                    log.error("VideoInfoTask failed", e);
                } finally {
                    executor.shutdown();
                }
                if (isCancelled)
                    return;
                final VideoMetadata finalResult = result;
                handler.post(() -> {
                    isFinished = true;
                    if (isCancelled || mVideoInfoTask != this || mVideo == null
                        || !Objects.equals(startingPath, mVideo.getFilePath()))
                        return;
                    if (finalResult != null)
                        mVideoMetadateCache.put(startingPath, finalResult);
                    // Update the video object with the computed metadata
                    // An initialization failure is retryable: show the existing file error,
                    // but do not cache or persist empty metadata as a successful result.
                    mVideo.setMetadata(finalResult != null ? finalResult : new VideoMetadata());

                    // R124: episodes re-bind too, so their technical facts fill in once the file has been read.
                    if (mPreviewMovie != null)
                        mPreviewMovie.bind(mVideo);
                });
            });
        }

        void cancel() {
            isCancelled = true;
            // SMB transports are shared. Let in-flight I/O finish and discard its result.
            executor.shutdown();
        }
    }

    /** What the library knows of the title beyond its card: its people, trailers and pictures, and the next episode. */
    private class FullScraperTagsTask {
        private final Activity mActivity;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private volatile boolean isCancelled = false;

        FullScraperTagsTask(Activity activity) {
            mActivity = activity;
        }

        void execute(Video video) {
            mKeptPicture = null;
            executor.execute(() -> {
                try {
                    read(video);
                } catch (Exception e) {
                    log.error("FullScraperTagsTask failed", e);
                } finally {
                    executor.shutdown();
                }
            });
        }

        private void read(Video video) {
            if (isCancelled)
                return;
            BaseTags tags = video.getFullScraperTags(mActivity);
            List<ScraperImage> posters = tags == null ? null : tags.getAllPostersInDb(mActivity);
            List<ScraperImage> backdrops = tags == null ? null : tags.getAllBackdropsInDb(mActivity);
            List<ScraperTrailer> trailers = tags == null ? null : tags.getAllTrailersInDb(mActivity);
            Episode next = tags instanceof EpisodeTags ? next((EpisodeTags) tags) : null;
            Uri picture = PreviewMoviePage.backdrop(tags, backdrops);
            handler.post(() -> {
                if (!isCancelled && !mActivity.isDestroyed())
                    show(tags, posters, backdrops, trailers, next, picture);
            });
            if (tags == null || isCancelled)
                return;
            // Kept here from now on, fetched if it wasn't: for the player, and for when there is no network.
            File kept = tags.downloadGetDefaultBackdropFile(mActivity);
            handler.post(() -> {
                if (!isCancelled)
                    mKeptPicture = kept;
            });
        }

        private Episode next(EpisodeTags tags) {
            // R19: a plain database read, never a screen loader, off the main thread.
            try (Cursor c = LibraryRows.nextEpisode(tags).read(mActivity)) {
                if (c == null || !c.moveToFirst())
                    return null;
                return (Episode) new CompatibleCursorMapperConverter(new VideoCursorMapper()).convert(c);
            }
        }

        private void show(BaseTags tags, List<ScraperImage> posters, List<ScraperImage> backdrops,
            List<ScraperTrailer> trailers, Episode next, Uri picture) {
            mNextEpisode = next;
            mPosters = posters == null ? Collections.emptyList() : posters;
            mBackdrops = backdrops == null ? Collections.emptyList() : backdrops;
            mPreviewPosterSelection = tags == null ? null : tags.getDefaultPoster();
            mPreviewBackdropSelection = tags == null ? null : tags.getDefaultBackdrop();
            mActions.setNextEpisodeStatus(next != null);
            if (mPreviewMovie != null)
                mPreviewMovie.setTags(tags, trailers, picture);
        }

        void cancel() {
            isCancelled = true;
            executor.shutdownNow();
        }
    }

    private void listSubtitles(Video video) {
        if (mSubtitleFilesListerTask != null)
            mSubtitleFilesListerTask.cancel();
        mSubtitleFilesListerTask = new SubtitleFilesListerTask(getActivity());
        mSubtitleFilesListerTask.execute(video);
    }

    private class SubtitleFilesListerTask {
        private final Activity mActivity;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private volatile boolean isCancelled = false;
        private Uri fileUri;
        private boolean isFinished;

        boolean isLoading(Video video) {
            return !isCancelled && !isFinished && Objects.equals(fileUri, video.getFileUri());
        }

        public SubtitleFilesListerTask(Activity activity) {
            mActivity = activity;
        }

        private Activity getActivity() {
            return mActivity;
        }

        void execute(Video video) {
            fileUri = video.getFileUri();
            executor.execute(() -> {
                List<SubtitleManager.SubtitleFile> result = null;
                try {
                    if (isCancelled || Thread.currentThread().isInterrupted())
                        return;
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask:doInBackground starting for: {}", video.getFileUri());
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask:doInBackground file name: {}",
                            FileUtils.getName(video.getFileUri()));
                    NetworkInitialization.awaitReadyForSmb(fileUri, mActivity.getApplicationContext());
                    if (isCancelled || Thread.currentThread().isInterrupted())
                        return;
                    SubtitleManager lister = new SubtitleManager(getActivity(), null);
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask:doInBackground calling listLocalAndRemotesSubtitles");
                    List<SubtitleManager.SubtitleFile> list =
                        lister.listLocalAndRemotesSubtitles(video.getFileUri(), true);
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask:doInBackground completed, found {} subtitles",
                            (list != null ? list.size() : 0));
                    result = list;
                } catch (Exception e) {
                    log.error("SubtitleFilesListerTask:doInBackground exception", e);
                    result = new ArrayList<>();
                } finally {
                    executor.shutdown();
                }
                if (isCancelled) {
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask: cancelled before post");
                    return;
                }
                final List<SubtitleManager.SubtitleFile> finalResult = result;
                handler.post(() -> {
                    isFinished = true;
                    if (isCancelled || mSubtitleFilesListerTask != this || mVideo == null
                        || !Objects.equals(fileUri, mVideo.getFileUri()))
                        return;
                    mSubtitleListCache.put(fileUri, finalResult);
                    if (log.isDebugEnabled())
                        log.debug("SubtitleFilesListerTask: onPostExecute with {} subtitles",
                            (finalResult != null ? finalResult.size() : 0));
                    // Cache the subtitle files for this video to avoid re-enumeration on playback
                    // Only cache for local files - remote files (SMB, FTP, etc.) require local copying during playback
                    // Cache is invalidated when exiting this fragment
                    // See: https://github.com/nova-video-player/aos-AVP/issues/1605
                    if (finalResult != null && mVideo != null && FileUtils.isLocal(mVideo.getFileUri())) {
                        SubtitleManager.cacheSubtitleFiles(mVideo.getFileUri(), finalResult);
                        if (log.isDebugEnabled())
                            log.debug("SubtitleFilesListerTask: cached {} subtitles for local file {}",
                                finalResult.size(), mVideo.getFileUri());
                    } else if (finalResult != null && mVideo != null) {
                        if (log.isDebugEnabled())
                            log.debug(
                                "SubtitleFilesListerTask: skipping cache for remote file (requires local copy): {}",
                                mVideo.getFileUri());
                    }
                });
            });
        }

        void cancel() {
            isCancelled = true;
            // Listing may be using the same SMB connection as metadata or playback.
            executor.shutdown();
        }
    }

    /** R115: the subtitle files beside the video, "English · Film.en.srt"; null while still being listed. */
    private List<String> subtitleFileNames() {
        List<SubtitleManager.SubtitleFile> files = mSubtitleListCache.get(mVideo.getFileUri());
        if (files == null)
            return null;
        List<String> names = new ArrayList<>();
        for (SubtitleManager.SubtitleFile file : files) {
            String fileName = file.mFile == null ? "" : file.mFile.getName();
            String language = file.mName == null ? "" : file.mName;
            names.add(language.isEmpty() || language.equals(fileName) ? fileName : language + " · " + fileName);
        }
        return names;
    }

    private void performSubtitleDownload() {
        performSubtitleDownload(null, null);
    }

    /**
     * R214 (0.159.4): the one Download subtitles list (the player's), at {@code anchor} on top of the Subtitles
     * panel, searching inside itself; never NOVA's old downloader screen or its dialogs.
     */
    void performSubtitleDownload(android.graphics.Rect anchor, Runnable done) {
        if (mVideo == null || getActivity() == null) {
            return;
        }
        OnlineSubtitlesList.open(getActivity(), mVideo.getFilePath(), mVideo.getName(), anchor, path -> {
            if (done != null) {
                done.run();
            }
            subtitleSaved();
        });
    }

    /** Details' own Subtitles panel (NOVA's subtitle wizard is gone). */
    private void performSubtitleChoose() {
        if (mPreviewMovie != null)
            mPreviewMovie.showSubtitles();
    }

    /** Makes one of the title's posters its poster. */
    private class PosterSaverTask {
        private final int mSeason;
        private final Activity mActivity;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private volatile boolean isCancelled = false;

        PosterSaverTask(Activity activity, int season) {
            mActivity = activity;
            mSeason = season;
        }

        void execute(ScraperImage poster, Consumer<Boolean> completed) {
            executor.execute(() -> {
                boolean applied = false;
                try {
                    if (isCancelled || Thread.currentThread().isInterrupted())
                        return;
                    if (mVideo instanceof Movie)
                        poster.setOnlineId(((Movie) mVideo).getOnlineId());
                    else if (mVideo instanceof Episode)
                        poster.setOnlineId(((Episode) mVideo).getOnlineId());
                    // Save in DB and download
                    applied = poster.download(mActivity) && poster.setAsDefault(mActivity, mSeason);
                } catch (Exception e) {
                    log.error("PosterSaverTask failed", e);
                } finally {
                    executor.shutdown();
                }
                boolean saved = applied;
                handler.post(() -> {
                    if (!isCancelled)
                        completed.accept(saved);
                });
            });
        }

        void cancel() {
            isCancelled = true;
            executor.shutdownNow();
        }
    }

    /** Makes one of the title's backdrops its backdrop, and shows it on the page. */
    private class BackdropSaverTask {
        private final Activity mActivity;
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler handler = new Handler(Looper.getMainLooper());
        private volatile boolean isCancelled = false;

        BackdropSaverTask(Activity activity) {
            mActivity = activity;
        }

        void execute(ScraperImage backdrop, Consumer<Boolean> completed) {
            executor.execute(() -> {
                boolean applied = false;
                try {
                    if (isCancelled || Thread.currentThread().isInterrupted())
                        return;
                    // Save in DB and download
                    applied = backdrop.download(mActivity) && backdrop.setAsDefault(mActivity);
                } catch (Exception e) {
                    log.error("BackdropSaverTask failed", e);
                } finally {
                    executor.shutdown();
                }
                boolean saved = applied;
                handler.post(() -> {
                    if (isCancelled)
                        return;
                    File file = saved ? backdrop.getLargeFileF() : null;
                    if (file != null && file.isFile() && mPreviewMovie != null) {
                        mKeptPicture = file;
                        mVideo.setPreviewBackdrop(Uri.fromFile(file).toString());
                        mPreviewMovie.bind(mVideo);
                    }
                    completed.accept(saved);
                    mActivity.setResult(Activity.RESULT_OK);
                });
            });
        }

        void cancel() {
            isCancelled = true;
            executor.shutdownNow();
        }
    }

    /** The remote's own play and skip keys: play this title, or go to the one before or after it. */
    public void onKeyDown(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                play(PlayerActivity.RESUME_FROM_LAST_POS, mVideo.getResumeMs());
                break;
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
                goToNeighbour(1);
                break;
            case KeyEvent.KEYCODE_MEDIA_REWIND:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                goToNeighbour(-1);
                break;
            default:
                break;
        }
    }

    private void goToNeighbour(int step) {
        LibraryRead titles = null;
        if (mVideo instanceof Movie) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getActivity());
            String sortOrder = prefs.getString(LibrarySortPreferences.MOVIES_SORT_KEY, LibraryRows.TITLE_SORT);
            boolean showWatched = prefs.getBoolean(LibrarySortPreferences.MOVIES_SHOW_WATCHED_KEY, LibrarySortPreferences.SHOW_WATCHED_DEFAULT);
            titles = LibraryRows.films(getActivity(), sortOrder, showWatched);
        } else if (mVideo instanceof Episode) {
            EpisodeTags tags = (EpisodeTags) mVideo.getFullScraperTags(getActivity());
            titles = LibraryRows.episodesOnce(tags.getShowId());
        }
        if (titles == null)
            return;
        Video neighbour = null;
        try (Cursor c = titles.read(getActivity())) {
            CompatibleCursorMapperConverter mapper = new CompatibleCursorMapperConverter(new VideoCursorMapper());
            for (int i = 0; c != null && neighbour == null && i < c.getCount(); i++) {
                c.moveToPosition(i);
                if (((Video) mapper.convert(c)).getId() != mVideo.getId())
                    continue;
                c.moveToPosition(Math.floorMod(i + step, c.getCount()));
                neighbour = (Video) mapper.convert(c);
            }
        }
        if (neighbour == null || neighbour.getId() == mVideo.getId())
            return;
        int direction = step > 0 ? Gravity.END : Gravity.START;
        getActivity().getWindow().setExitTransition(new Slide(step > 0 ? Gravity.START : Gravity.END));
        leaveFor(new Intent(getActivity(), VideoDetailsActivity.class)
                     .putExtra(EXTRA_VIDEO, neighbour)
                     .putExtra(VideoDetailsActivity.SLIDE_TRANSITION_EXTRA, true)
                     .putExtra(VideoDetailsActivity.SLIDE_DIRECTION_EXTRA, direction));
    }
}
