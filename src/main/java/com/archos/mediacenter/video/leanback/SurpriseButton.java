package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.View;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.util.function.BiConsumer;

/**
 * "Surprise me" on a library page (#371; `ai-picks-v1/tv/01`, `02`): one title out of that page's library. What was
 * asked for is kept until another page's button is pressed.
 */
final class SurpriseButton {
    private final Context context;
    private final BiConsumer<Entry, View> play;
    private final BiConsumer<Entry, View> open;
    private SurpriseMe surprise;
    private String page = "";

    SurpriseButton(Context context, BiConsumer<Entry, View> play, BiConsumer<Entry, View> open) {
        this.context = context;
        this.play = play;
        this.open = open;
    }

    /** {@code own}: your own page, or null on Movies ({@code tab} 1) and TV Shows. */
    void open(CustomLibraryPage own, int tab, Snapshot library, View button) {
        boolean films = tab == 1;
        String here = own == null ? String.valueOf(tab) : own.scope();
        if (surprise != null && here.equals(page))
            surprise = surprise.again(library);
        else
            surprise = new SurpriseMe(context, library,
                                      all -> own != null ? own.entries(all) : films ? all.movies : all.shows);
        page = here;
        SurpriseMe asked = surprise;
        String name = own != null ? own.name : films ? "Movies" : "TV Shows";
        SurprisePanel.show(context, asked, button, picked ->
            SurprisePick.show(context, asked, picked, name, entry -> play.accept(entry, button),
                              entry -> open.accept(entry, button)));
    }
}
