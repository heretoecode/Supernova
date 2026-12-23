package com.archos.mediacenter.video.leanback.search;

import android.app.SearchManager;
import android.content.Intent;

/** What Android's own search asks for. */
public final class SearchIntentContract {
    private SearchIntentContract() {}

    public static String query(Intent intent) {
        String query = intent == null ? null : intent.getStringExtra(SearchManager.QUERY);
        return query == null ? "" : query;
    }
}
