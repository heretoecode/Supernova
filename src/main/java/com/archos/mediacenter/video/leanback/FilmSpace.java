package com.archos.mediacenter.video.leanback;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.leanback.files.SpaceChoices;

import java.util.List;

/** #365: what a film that has just ended takes, in all its copies, and its removal from the player. */
public final class FilmSpace
{
    /** "It takes 31 GB on Seedbox. Removing it tells Radarr not to fetch it again." */
    public final String words;
    private final Entry film;

    private FilmSpace(Entry film, String words)
    {
        this.film = film;
        this.words = words;
    }

    /** Null where nothing is to be asked. Off the main thread. */
    public static FilmSpace of(Context context, long file, String title)
    {
        if (!SpaceAgain.offered(context) || SpaceChoices.kept(context).contains(title))
        {
            return null;
        }
        List<Entry> copies = PreviewLibraryLoader.copies(context, file);
        if (copies == null)
        {
            return null;
        }
        copies.removeIf(copy -> !(copy.media instanceof Movie) || !((Movie) copy.media).locationSupportsDelete());
        long bytes = copies.stream().mapToLong(copy -> Math.max(0, copy.bytes)).sum();
        if (copies.isEmpty() || bytes <= 0)
        {
            return null;
        }
        Entry film = copies.get(0);
        String place = CopyRows.place(new PlaceName(context), ((Movie) film.media).getFileUri());
        return new FilmSpace(film, SpaceAgain.words(context, bytes, place));
    }

    /** The player closes; the page behind it shows the Undo notice, and the film goes once that has run out. */
    public void remove()
    {
        UndoNotice.onThePageBehind(
            page -> Deletion.atOnce(page, (Movie) film.media, PreviewPages.displayName(film)));
    }
}
