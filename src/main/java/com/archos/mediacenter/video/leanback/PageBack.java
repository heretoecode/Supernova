package com.archos.mediacenter.video.leanback;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import java.util.function.BooleanSupplier;

/**
 * Back, asked of the page first: on Details from among a tab's cards to the tab (DETAILS.md), on a library page out of
 * ticking titles. Where the page has no use for it, the page is left as any other.
 */
public final class PageBack extends OnBackPressedCallback
{
    private final ComponentActivity activity;
    private final BooleanSupplier page;

    private PageBack(ComponentActivity activity, BooleanSupplier page)
    {
        super(true);
        this.activity = activity;
        this.page = page;
    }

    /** {@code page} answers whether it had a use for Back itself. */
    public static void ask(ComponentActivity activity, BooleanSupplier page)
    {
        activity.getOnBackPressedDispatcher().addCallback(activity, new PageBack(activity, page));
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
