package com.archos.mediacenter.video.leanback.scrapping;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.fragment.app.Fragment;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewMatchSearch;
import com.archos.mediacenter.video.leanback.PreviewOperationDialog;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ScrapeSearchResult;
import com.archos.mediascraper.ScrapeStatus;
import com.archos.mediascraper.Scraper;
import com.archos.mediascraper.SearchResult;
import com.archos.mediascraper.ShowTags;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fix match's searching and saving behind {@link PreviewMatchSearch}; a film or episode and a show differ below. */
public abstract class FixMatchFragment extends Fragment {
    private static final Logger log = LoggerFactory.getLogger(FixMatchFragment.class);

    protected static final int SEARCH_RESULT_MAX_ITEMS = 10;

    Scraper mScraper;
    /** Where what was meant is looked for, once the words as typed find nothing. */
    ForgivingMatchSearch.Gateway meantFrom;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<BaseTags> matches = new ArrayList<>();
    private Work fileWork;
    private Work searchWork;
    private Work detailsWork;
    private BaseTags besideFile;
    private PreviewMatchSearch page;
    private String initialQuery = "";

    /** One background job; cancelling it also drops whatever it still had to say. */
    private final class Work {
        private final ExecutorService worker = Executors.newSingleThreadExecutor();
        private volatile boolean cancelled;

        Work start(Runnable task) {
            worker.execute(() -> {
                try {
                    if (!stopped())
                        task.run();
                } catch (RuntimeException failed) {
                    log.error("Fix match work failed", failed);
                } finally {
                    worker.shutdown();
                }
            });
            return this;
        }

        boolean stopped() {
            return cancelled || Thread.currentThread().isInterrupted();
        }

        /** Back on the page's thread, unless the job was cancelled or the page has gone. */
        void show(Runnable result) {
            main.post(() -> {
                if (!cancelled && isAdded() && getView() != null)
                    result.run();
            });
        }

        void cancel() {
            cancelled = true;
            worker.shutdownNow();
        }
    }

    protected void setInitialQuery(String query) {
        initialQuery = query == null ? "" : query;
    }

    public boolean focusPreviewSearch() {
        if (page == null)
            return false;
        page.focusInput();
        return true;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        mScraper = new Scraper(getActivity());
        meantFrom = MeantTitle.online(requireContext());
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        FrameLayout root = new FrameLayout(requireContext());
        page = new PreviewMatchSearch(requireContext(), initialQuery, this::search, this::choose);
        configurePreviewSearch(page);
        // The page sits under the real top bar with Files chosen (fix-match-from-details/v2), as Library Health
        // does; choosing another page in the bar leaves the match unchanged.
        TopNavigation shell = new TopNavigation(requireContext(), page, index -> {
            if (index != 3)
                TopNavigation.leave(requireActivity(), index);
        }, () -> true);
        shell.selectTab(3);
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        return root;
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        Work work = new Work();
        fileWork = work;
        work.start(() -> {
            BaseTags found = getNfoTags();
            if (found == null)
                return;
            work.show(() -> {
                besideFile = found;
                matches.add(0, found);
                publish();
            });
        });
        search(initialQuery);
    }

    protected void configurePreviewSearch(PreviewMatchSearch search) {
    }

    protected void refreshPreviewSearch() {
        if (page != null)
            page.refresh();
    }

    private void publish() {
        if (page != null)
            page.setResults(new ArrayList<>(matches));
    }

    /** Searches for a title or a number; runs on the page's worker. */
    abstract protected ScrapeSearchResult performSearch(String text);

    /** The full details of a search result; runs on the page's worker. */
    abstract protected BaseTags getTagFromSearchResult(SearchResult result);

    /** Saves the chosen match, then closes the page when the save is done. */
    abstract protected void saveTagsAndFinish(BaseTags tags);

    /** The chosen match's row shows the work, in place (#305). */
    protected void working(BaseTags tags) {
        if (page != null)
            page.working(tags);
    }

    protected void worked(int done, int total) {
        if (page != null)
            page.worked(done, total);
    }

    /** The save has ended: back to where the page was opened from, unless it stays (Refresh and stay) or it failed. */
    protected void settled(boolean saved) {
        boolean stays = page != null && page.settled(saved);
        if (saved && !stays)
            requireActivity().finish();
        if (!saved)
            PreviewOperationDialog.notice(requireContext(), "Fix match",
                "The match could not be saved. Check the current match and try again.", () -> {
                });
    }

    /** The match an information file beside the video gives, or null; runs on the page's worker. */
    protected abstract BaseTags getNfoTags();

    /**
     * R105 (owner, 12 Dec): the focused row already shows the match, its buttons and, for an episode, its
     * description, so choosing it saves straight away; no Match Preview pop-up.
     */
    private void choose(BaseTags tags) {
        // R110: the match chosen, so the report can say whether the rescrape worked.
        Diagnostics.event("fix_match_chosen",
            "kind", tags instanceof EpisodeTags ? "episode" : tags instanceof ShowTags ? "show" : "movie",
            "tmdb", tags.getOnlineId());
        if (isAdded())
            saveTagsAndFinish(tags);
    }

    void search(String text) {
        // Clearing or shortening the words also drops every older result still on its way.
        cancel(searchWork);
        cancel(detailsWork);
        searchWork = null;
        detailsWork = null;
        if (page != null)
            page.searching();
        // A single positive digit is a valid TMDB number; other one-character searches are too broad.
        if (text.length() < 2 && !text.matches("[1-9]")) {
            results(null);
            return;
        }
        Work work = new Work();
        searchWork = work;
        work.start(() -> {
            long started = SystemClock.elapsedRealtime();
            ScrapeSearchResult result = null;
            try {
                result = performSearch(text);
            } catch (RuntimeException failed) {
                log.error("Fix match search failed", failed);
            }
            // R110: each Fix match search, how many it found and how long it took (the words stay out).
            Diagnostics.event("fix_match_search",
                "letters", text.length(),
                "results", result == null || result.results == null ? 0 : result.results.size(),
                "ms", SystemClock.elapsedRealtime() - started,
                "outcome", work.cancelled ? "cancelled" : result == null ? "failed" : String.valueOf(result.status));
            ScrapeSearchResult found = result;
            work.show(() -> {
                results(found == null ? null : found.results);
                boolean answered = found != null && (found.isOkay() || found.status == ScrapeStatus.NOT_FOUND);
                if (!answered && page != null)
                    page.unavailable();
            });
        });
    }

    /** TMDB answered, and knows nothing of it: not the same as no answer. */
    static boolean foundNothing(ScrapeSearchResult result) {
        return result != null && (result.isOkay() || result.status == ScrapeStatus.NOT_FOUND)
            && (result.results == null || result.results.isEmpty());
    }

    /** Shows what was found; each match joins the list as its details arrive. */
    private void results(List<SearchResult> found) {
        matches.clear();
        if (besideFile != null)
            matches.add(besideFile);
        publish();
        if (found == null || found.isEmpty())
            return;
        List<SearchResult> wanted = new ArrayList<>(found);
        Work work = new Work();
        detailsWork = work;
        work.start(() -> {
            for (SearchResult result : wanted) {
                if (work.stopped())
                    return;
                BaseTags details = getTagFromSearchResult(result);
                if (details == null)
                    continue;
                work.show(() -> {
                    matches.add(details);
                    publish();
                });
            }
        });
    }

    private static void cancel(Work work) {
        if (work != null)
            work.cancel();
    }

    @Override
    public void onStop() {
        super.onStop();
        cancel(fileWork);
        cancel(searchWork);
        cancel(detailsWork);
    }

    @Override
    public void onDestroyView() {
        page = null;
        super.onDestroyView();
    }
}
