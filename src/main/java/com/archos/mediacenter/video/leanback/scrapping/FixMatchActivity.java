package com.archos.mediacenter.video.leanback.scrapping;

import android.os.Bundle;
import android.view.KeyEvent;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import com.archos.mediacenter.video.leanback.PreviewMatchSearch;
import com.archos.mediacenter.video.leanback.ReopenMemory;

/** The Fix match page (Files › Library Care › Fix match) for a film, an episode or a whole show. */
public class FixMatchActivity extends FragmentActivity {

    /** The film, episode or file to match; without it the page matches the whole show named below. */
    public static final String EXTRA_VIDEO = "VIDEO";
    public static final String EXTRA_TVSHOW_ID = "TVSHOW_ID";
    public static final String EXTRA_TVSHOW_NAME = "TVSHOW_NAME";
    /** The show's poster, for the page's "This show" (R108). */
    public static final String EXTRA_TVSHOW_POSTER = "TVSHOW_POSTER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ReopenMemory.homeInstead(this, savedInstanceState);
        // Fix match is one page on Files › Library Care (owner, 16 Nov 2026).
        PreviewMatchSearch.asSidePanel(this);
        if (savedInstanceState == null) {
            Fragment page = getIntent().hasExtra(EXTRA_VIDEO) ? new FixMatchTitleFragment()
                                                              : new FixMatchShowFragment();
            getSupportFragmentManager().beginTransaction().add(android.R.id.content, page).commitNow();
        }
    }

    /** The remote's Search key goes to the page's own search box, not to Android's search. */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_SEARCH) {
            Fragment page = getSupportFragmentManager().findFragmentById(android.R.id.content);
            if (page instanceof FixMatchFragment && ((FixMatchFragment) page).focusPreviewSearch())
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    /** After "Match and stay", Files › Library Care opens in place of the title (fix-match-from-details/v2). */
    @Override
    public void finish() {
        PreviewMatchSearch.finishTo(this);
        super.finish();
    }
}
