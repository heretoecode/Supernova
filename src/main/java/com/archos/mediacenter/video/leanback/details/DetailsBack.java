package com.archos.mediacenter.video.leanback.details;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import java.util.function.BooleanSupplier;

/** Back on Details (DETAILS.md): from among a tab's cards to the tab first; from anywhere else the page is left. */
final class DetailsBack extends OnBackPressedCallback
{
    private final ComponentActivity activity;
    private final BooleanSupplier page;

    private DetailsBack(ComponentActivity activity, BooleanSupplier page)
    {
        super(true);
        this.activity = activity;
        this.page = page;
    }

    /** {@code page} answers whether it had a use for Back itself. */
    static void ask(ComponentActivity activity, BooleanSupplier page)
    {
        activity.getOnBackPressedDispatcher().addCallback(activity, new DetailsBack(activity, page));
    }

    @Override
    public void handleOnBackPressed()
    {
        if (page.getAsBoolean())
        {
            return;
        }
        setEnabled(false);
        try
        {
            activity.getOnBackPressedDispatcher().onBackPressed();
        }
        finally
        {
            setEnabled(true);
        }
    }
}
