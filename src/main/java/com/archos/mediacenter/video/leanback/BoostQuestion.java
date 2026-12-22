package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;

import com.archos.mediacenter.video.transfers.Transfers;

/**
 * Play pressed while boosted copies run flat out (TRANSFERS.md, `transfers-v6/tv/06`): slow them for as long as this
 * is watched (focused), or keep the boost. Either way it plays; Back plays nothing.
 */
public final class BoostQuestion
{
    private static final int WIDTH_DP = 490;

    private BoostQuestion()
    {
    }

    /** Asks and plays; false when nothing is boosted and there is nothing to ask. */
    public static boolean asked(Context context, Runnable play)
    {
        Transfers copies = Transfers.of(context);
        if (!copies.asksBeforePlaying())
        {
            return false;
        }
        show(context, slow -> {
            copies.slowForThisWatch(slow);
            play.run();
        });
        return true;
    }

    static Dialog show(Context context, java.util.function.Consumer<Boolean> slow)
    {
        return new PlayQuestion(context, "boost.question", "Boost is on",
                                "Copies are running at full speed, so playback may stutter.",
                                "Boost picks up again when you stop watching.")
            .answer("boost.slow", "Slow copies while I watch", "gauge", () -> slow.accept(true))
            .answer("boost.keep", "Keep boost", "bolt", () -> slow.accept(false))
            .show(WIDTH_DP);
    }
}
