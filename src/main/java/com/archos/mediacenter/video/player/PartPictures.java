package com.archos.mediacenter.video.player;

import android.graphics.Bitmap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Non-blocking part pictures for the chapter cards. P124 (owner, 11 Dec), the same whatever the seek preview setting:
 * the opening card keeps the episode's TMDB still when there is one; any other card gets a frame about 10% into its
 * part (10 s to 2 min); a nearly black, nearly white or flat frame (a logo card) is tried again a few seconds later,
 * up to five tries, keeping the best; and no two cards show the same picture unless nothing else was found.
 */
public final class PartPictures implements AutoCloseable
{
    public interface FrameSource
    {
        void frameAt(long positionMs, Consumer<Bitmap> callback);
    }

    /** P124: how many frames are tried for one card before the best is kept. */
    static final int TRIES = 5;
    /** P124: how far on each new try is taken. */
    static final long TRY_STEP_MS = 3000;

    public static final class Picture
    {
        public final PlaybackParts.Part part;
        public final long positionMs;
        public volatile Bitmap bitmap;
        int tries;
        float bestScore = -1;
        Bitmap best;

        private Picture(PlaybackParts.Part part, Bitmap still)
        {
            this.part = part;
            positionMs = pictureAt(part);
            bitmap = still;
        }
    }

    private final List<Picture> pictures;
    private boolean closed;
    private final FrameSource source;
    private final Consumer<Picture> ready;
    private final List<long[]> shownLooks = new ArrayList<>();
    private int next;
    private int inFlight;
    private boolean pumping;

    public PartPictures(PlaybackParts parts, Bitmap episodeStill, FrameSource source, Consumer<Picture> ready)
    {
        this(parts, episodeStill, false, source, ready);
    }

    /** {@code openingHasStill}: the episode has a TMDB still, so the opening card keeps it (P124 rule 1). */
    public PartPictures(PlaybackParts parts, Bitmap episodeStill, boolean openingHasStill, FrameSource source,
                        Consumer<Picture> ready)
    {
        List<Picture> rows = new ArrayList<>();
        for (PlaybackParts.Part part : parts.parts())
        {
            Picture picture = new Picture(part, episodeStill);
            if (openingHasStill && opening(part))
                picture.tries = TRIES;
            rows.add(picture);
        }
        pictures = Collections.unmodifiableList(rows);
        this.source = source;
        this.ready = ready;
        requestMore();
    }

    /** P124 rule 1: the card that starts at 0:00 and is part of the episode itself (not a recap or an intro). */
    static boolean opening(PlaybackParts.Part part)
    {
        return part.startMs == 0
            && (part.kind == PlaybackParts.Kind.EPISODE || part.kind == PlaybackParts.Kind.FILM
                || part.kind == PlaybackParts.Kind.CHAPTER);
    }

    /**
     * P124 rule 2: about 10% into the part, at least 10 s and at most 2 min; a part shorter than 20 s is taken at its
     * middle. A chapter after an intro starts where the intro ends, so this is "just after the intro".
     */
    static long pictureAt(PlaybackParts.Part part)
    {
        long length = part.endMs - part.startMs;
        long into = Math.max(10000, Math.min(120000, length / 10));
        return part.startMs + Math.max(0, Math.min(length / 2, into));
    }

    /** Small batches ensure long timelines do not overflow the thumbnail engine's bounded queue. */
    private synchronized void requestMore()
    {
        if (pumping)
            return;
        pumping = true;
        try {
            while (!closed && inFlight < 4 && next < pictures.size()) {
                Picture picture = pictures.get(next++);
                if (picture.tries >= TRIES)
                    continue;
                inFlight++;
                ask(picture, picture.positionMs);
            }
        } finally {
            pumping = false;
        }
    }

    private void ask(Picture picture, long at)
    {
        picture.tries++;
        source.frameAt(at, bitmap -> {
            synchronized (PartPictures.this) {
                if (closed)
                    return;
                // #293: the first frame is shown at once, however plain; a livelier one takes its place.
                if (bitmap != null && weigh(picture, bitmap)) {
                    picture.bitmap = picture.best;
                    ready.accept(picture);
                }
                long later = Math.min(picture.part.endMs - 1, picture.positionMs + picture.tries * TRY_STEP_MS);
                boolean good = picture.bestScore >= GOOD;
                if (!good && picture.tries < TRIES && later > picture.positionMs) {
                    ask(picture, later);
                    return;
                }
                inFlight--;
                try {
                    if (picture.best != null) {
                        shownLooks.add(look(picture.best));
                    }
                } finally {
                    requestMore();
                }
            }
        });
    }

    /** Keeps the better of this frame and the best so far; a frame another card already shows counts as dull. */
    private boolean weigh(Picture picture, Bitmap bitmap)
    {
        float score = score(bitmap);
        long[] seen = look(bitmap);
        for (long[] other : shownLooks)
            if (java.util.Arrays.equals(other, seen))
                score = Math.min(score, GOOD - 1);
        if (score > picture.bestScore) {
            picture.bestScore = score;
            picture.best = bitmap;
            return true;
        }
        return false;
    }

    /** A score at or above this is a real picture: not nearly black, nearly white or one flat colour. */
    static final float GOOD = 18;

    /**
     * P124 rule 3: how lively a frame is: the spread of its brightness (0 for one flat colour), and 0 when it is
     * nearly black or nearly white overall.
     */
    static float score(Bitmap bitmap)
    {
        if (bitmap == null || bitmap.getWidth() <= 0 || bitmap.getHeight() <= 0)
            return -1;
        int columns = 16;
        int rows = 9;
        double sum = 0;
        double squares = 0;
        int count = 0;
        for (int y = 0; y < rows; y++)
            for (int x = 0; x < columns; x++) {
                int px = bitmap.getPixel((int) ((x + .5f) * bitmap.getWidth() / columns),
                                         (int) ((y + .5f) * bitmap.getHeight() / rows));
                double light = .299 * ((px >> 16) & 0xff) + .587 * ((px >> 8) & 0xff) + .114 * (px & 0xff);
                sum += light;
                squares += light * light;
                count++;
            }
        double mean = sum / count;
        double spread = Math.sqrt(Math.max(0, squares / count - mean * mean));
        if (mean < 22 || mean > 233)
            return 0;
        return (float) spread;
    }

    /** A coarse fingerprint (8 × 4 brightness steps) to tell two cards showing the same picture (rule 4). */
    static long[] look(Bitmap bitmap)
    {
        long[] steps = new long[32];
        for (int y = 0; y < 4; y++)
            for (int x = 0; x < 8; x++) {
                int px = bitmap.getPixel((int) ((x + .5f) * bitmap.getWidth() / 8),
                                         (int) ((y + .5f) * bitmap.getHeight() / 4));
                int light = (((px >> 16) & 0xff) + ((px >> 8) & 0xff) + (px & 0xff)) / 3;
                steps[y * 8 + x] = light / 16;
            }
        return steps;
    }

    public List<Picture> pictures()
    {
        return pictures;
    }

    @Override public synchronized void close()
    {
        closed = true;
    }
}
