package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.KeyEvent;
import android.view.Window;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.files.SpaceChoices;
import com.archos.mediacenter.video.leanback.files.TransferWords;
import com.archos.mediacenter.video.leanback.files.WatchedSpace;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;

import androidx.preference.PreferenceManager;

import java.util.Set;

/** #365: "Ask in a week" was pressed as a film ended, and the week is over: the same question, once, on Home. */
final class SpaceAgain
{
    private static final int SETTLES_MS = 1500;
    private static Dialog open;

    private SpaceAgain()
    {
    }

    /** The main page has come to the front. */
    static void arrived(Activity page)
    {
        if (SpaceChoices.toAsk(page, System.currentTimeMillis()).isEmpty() || !offered(page))
        {
            return;
        }
        page.getWindow().getDecorView().postDelayed(() -> {
            if (PageInFront.now() == page && page.hasWindowFocus() && (open == null || !open.isShowing()))
            {
                ask(page);
            }
        }, SETTLES_MS);
    }

    /** Whether Space Saver asks as a film ends. */
    static boolean offered(Context context)
    {
        return Requests.SPACE_AT_THE_END.equals(PreferenceManager.getDefaultSharedPreferences(context)
                                                    .getString(Requests.SPACE_SAVER, Requests.SPACE_AT_THE_END));
    }

    private static void ask(Activity page)
    {
        Set<String> due = SpaceChoices.toAsk(page, System.currentTimeMillis());
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library == null)
        {
            return;
        }
        for (WatchedSpace.Item item : WatchedSpace.of(library, SpaceChoices.kept(page)))
        {
            if (due.contains(item.title) && item.entry.media instanceof Movie)
            {
                show(page, item);
                return;
            }
        }
    }

    private static void show(Activity page, WatchedSpace.Item item)
    {
        Movie film = (Movie) item.entry.media;
        String name = PreviewPages.displayName(item.entry);
        Dialog dialog = PreviewDialog.create(page, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FinishedCard card = new FinishedCard(page, "You finished this a while ago", name, false,
                                             words(page, item.bytes, CopyRows.place(
                                                 new com.archos.mediacenter.video.leanback.files.PlaceName(page),
                                                 film.getFileUri())),
                                             new FinishedCard.Answers()
        {
            @Override
            public void rated(int rating)
            {
                throw new IllegalStateException("not asked here");
            }

            @Override
            public void remove()
            {
                Deletion.atOnce(page, film, name);
            }

            @Override
            public void keep()
            {
                SpaceChoices.keep(page, item.title, true);
            }

            @Override
            public void askInAWeek()
            {
                SpaceChoices.askInAWeek(page, item.title, System.currentTimeMillis());
            }

            @Override
            public void done()
            {
                dialog.dismiss();
            }
        });
        dialog.setContentView(card);
        dialog.setOnKeyListener((shown, key, event) -> card.handleKey(event));
        // Back leaves it for Library Care: it isn't asked every time Home is opened
        dialog.setOnDismissListener(gone -> SpaceChoices.answered(page, item.title));
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
        window.setLayout(card.widthPx(), -2);
        card.take();
        open = dialog;
    }

    /** "It takes 31 GB on Seedbox. Removing it tells Radarr not to fetch it again." */
    static String words(Context context, long bytes, String place)
    {
        String tell = PreferenceManager.getDefaultSharedPreferences(context).getString(Requests.TELL,
                                                                                       Requests.TELL_STOP);
        boolean here = CopyRows.HERE.equals(place);
        return "It takes " + TransferWords.size(bytes) + (here ? " on this Shield." : " on " + place + ".")
            + (MediaServer.RADARR.connected(context) && Requests.TELL_STOP.equals(tell)
                   ? " Removing it tells Radarr not to fetch it again." : "");
    }
}
