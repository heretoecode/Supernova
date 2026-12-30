package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.net.Uri;
import com.archos.mediacenter.video.data.ArtworkMemory;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.squareup.picasso.MemoryPolicy;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Home's hero pictures: the one on screen and two either side of it (its card shows their edges) are kept decoded, the
 * next few only downloaded, and one that is left behind is forgotten (0.160.3 item 6).
 */
final class HeroPictures
{
    /** How many places ahead are looked at. */
    private static final int AHEAD = 8;

    private final Set<Uri> held = new HashSet<>();
    /** Pictures downloaded ahead since the page was made. */
    private final Set<Uri> asked = new HashSet<>();

    static Uri of(Entry hero)
    {
        return hero.backdrop != null ? hero.backdrop : hero.media.getPosterUri();
    }

    /** The card's own request, so the card finds it: the whole file used to be decoded (33 MB in 4K). */
    static void fetch(Context context, Entry hero)
    {
        Uri picture = of(hero);
        if (picture != null)
            PreviewFeaturedCard.heroArtwork(context, picture, hero.backdrop != null).fetch();
    }

    /** The heroes from this one on, with their logos. */
    static void warm(Context context, List<Entry> heroes, int from)
    {
        for (int i = 0; i < Math.min(AHEAD, heroes.size()); i++)
        {
            Entry hero = heroes.get(Math.floorMod(from + i, heroes.size()));
            OfficialTitleArtwork.prefetch(context, hero.media);
            if (ArtworkMemory.keepsHero(i, heroes.size()))
                fetch(context, hero);
            else
                download(context, hero);
        }
    }

    /**
     * #299: the pictures of the heroes the remote is on its way to: the nearest decoded, those after it downloaded,
     * each asked for once.
     */
    void ahead(Context context, List<Entry> heroes, int current, int direction)
    {
        if (heroes.size() < 2)
        {
            return;
        }
        for (int i = 1; i <= ArtworkMemory.HEROES_EITHER_SIDE; i++)
        {
            fetch(context, heroes.get(Math.floorMod(current + i * direction, heroes.size())));
        }
        for (int i = ArtworkMemory.HEROES_EITHER_SIDE + 1; i <= AHEAD; i++)
        {
            Entry hero = heroes.get(Math.floorMod(current + i * direction, heroes.size()));
            if (asked.add(of(hero)))
            {
                OfficialTitleArtwork.prefetch(context, hero.media);
                download(context, hero);
            }
        }
    }

    private static void download(Context context, Entry hero)
    {
        Uri picture = of(hero);
        if (picture == null || picture.getScheme() == null || !picture.getScheme().startsWith("http"))
            return;
        RequestCreator request = PreviewFeaturedCard.heroArtwork(context, picture, hero.backdrop != null);
        request.memoryPolicy(MemoryPolicy.NO_STORE).fetch();
    }

    /** The hero on screen changed: the pictures of those no longer near it leave the memory. */
    void moved(List<Entry> heroes, int current)
    {
        Set<Uri> pictures = new HashSet<>();
        for (int i = -ArtworkMemory.HEROES_EITHER_SIDE; i <= ArtworkMemory.HEROES_EITHER_SIDE; i++)
            pictures.add(of(heroes.get(Math.floorMod(current + i, heroes.size()))));
        for (Uri picture : held)
            if (picture != null && !pictures.contains(picture))
                Picasso.get().invalidate(picture);
        held.clear();
        held.addAll(pictures);
    }
}
