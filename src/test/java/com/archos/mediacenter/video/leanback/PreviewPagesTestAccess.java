package com.archos.mediacenter.video.leanback;

import android.view.View;

/** The render helpers of PreviewPagesTest for tests in other packages. */
public final class PreviewPagesTestAccess
{
    private PreviewPagesTestAccess()
    {
    }

    public static void layout(View view)
    {
        PreviewPagesTest.layout(view);
    }

    public static void capture(View view, String name) throws Exception
    {
        PreviewPagesTest.capture(view, name);
    }
}
