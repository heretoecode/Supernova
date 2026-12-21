package com.archos.mediacenter.video.leanback.details;

import android.content.Context;

import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.SharedMetadata;
import com.archos.mediacenter.video.metadata.AgeRatingFallback;

/**
 * R270 (0.159.5): the title's age rating from the kept TMDB files (P103), for the page's own thread. At once when the
 * files are in memory; else they are read in the background, and the page draws its facts again when they are in.
 */
final class KeptRating
{
    private final Runnable arrived;
    private String title = "";
    private boolean known;
    private AgeRatingFallback.Rating rating;

    KeptRating(Runnable arrived)
    {
        this.arrived = arrived;
    }

    /** The rating as far as it is known now; null when there is none, or not {@link #known} yet. */
    AgeRatingFallback.Rating of(Context context, String kind, long onlineId)
    {
        String asked = kind + ":" + onlineId;
        if (SharedMetadata.ratingReady(context, kind, onlineId))
        {
            title = asked;
            known = true;
            rating = SharedMetadata.countryRating(context, kind, onlineId);
            return rating;
        }
        if (asked.equals(title))
            return known ? rating : null;
        title = asked;
        known = false;
        rating = null;
        Context app = context.getApplicationContext();
        BackgroundWork.read(() -> new AgeRatingFallback.Rating[] {SharedMetadata.countryRating(app, kind, onlineId)},
                            found -> {
                                if (!asked.equals(title))
                                    return;
                                known = true;
                                rating = found[0];
                                arrived.run();
                            });
        return null;
    }

    /** False only while the kept files are being read, so nothing older is shown in the meantime. */
    boolean known()
    {
        return known;
    }
}
