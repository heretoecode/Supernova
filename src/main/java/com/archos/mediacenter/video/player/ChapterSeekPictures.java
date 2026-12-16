package com.archos.mediacenter.video.player;

import android.graphics.Bitmap;
import android.net.Uri;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * R61 (owner, 11 Dec): with Seek preview set to Chapter pictures, the seek box shows the chapter cards' own pictures
 * (P124's choice: the episode's still on the opening card, a lively frame on the others) at once, with no frame
 * grabbing of its own: it used the slow frame grab and showed nothing.
 */
final class ChapterSeekPictures implements AutoCloseable
{
    /** Loads the episode's still (Picasso on the player; a fixture in tests). */
    interface StillLoader
    {
        void load(Uri still, Consumer<Bitmap> done);
    }

    private final TreeMap<Long, Bitmap> byStart = new TreeMap<>();
    private final String signature;
    private final PartPictures pictures;
    private final Runnable changed;

    ChapterSeekPictures(PlayerPartsStrip.Source source, StillLoader stills, Runnable changed)
    {
        this.changed = changed;
        PlaybackParts parts = source.parts();
        signature = signature(parts);
        Uri still = currentStill(source);
        boolean openingStill = false;
        if (parts != null && still != null)
            for (PlaybackParts.Part part : parts.parts())
                if (PartPictures.opening(part)) {
                    openingStill = true;
                    long start = part.startMs;
                    stills.load(still, bitmap -> store(start, bitmap));
                }
        PartPictures.FrameSource frames = source.frames();
        pictures = parts == null || frames == null ? null
            : new PartPictures(parts, null, openingStill, frames, picture -> store(picture.part.startMs,
                                                                                   picture.bitmap));
    }

    /** The picture of the chapter holding {@code position}, or null while it is not ready. */
    synchronized Bitmap at(long position)
    {
        Map.Entry<Long, Bitmap> chapter = byStart.floorEntry(position);
        return chapter == null ? null : chapter.getValue();
    }

    /** True when these pictures were made for this chapter list (else a new set is needed). */
    boolean madeFor(PlaybackParts parts)
    {
        return signature.equals(signature(parts));
    }

    private void store(long start, Bitmap bitmap)
    {
        if (bitmap == null)
            return;
        synchronized (this) {
            byStart.put(start, bitmap);
        }
        changed.run();
    }

    static String signature(PlaybackParts parts)
    {
        return parts == null ? "" : PlayerPartsStrip.chapterSignature(parts.parts());
    }

    private static Uri currentStill(PlayerPartsStrip.Source source)
    {
        java.util.List<PlaybackEpisodes.Item> episodes = source.episodes();
        if (episodes != null)
            for (PlaybackEpisodes.Item item : episodes)
                if (item.id == source.currentEpisodeId())
                    return item.still;
        return null;
    }

    @Override
    public void close()
    {
        if (pictures != null)
            pictures.close();
    }
}
