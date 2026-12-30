package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Video;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Versions on Details: which copy the page shows and plays. The rows are {@link CopyRows}, the one shown ticked. */
public final class PreviewVersionsDialog
{
    private PreviewVersionsDialog()
    {
    }

    public static Dialog show(Activity activity, View anchor, List<Video> copies, Video current,
                              Consumer<Video> select)
    {
        PreviewVariants.initialize(activity);
        List<Video> ordered = CopyRows.order(copies, PreviewVariants.BEST_FIRST);
        List<String> labels = new ArrayList<>(List.of(CopyRows.HEADING));
        List<String> icons = new ArrayList<>(List.of(""));
        labels.addAll(CopyRows.labels(activity, ordered));
        icons.addAll(CopyRows.icons(CopyRows.files(ordered)));
        int shown = 1;
        for (int i = 0; i < ordered.size(); i++)
        {
            if (ordered.get(i).getId() == current.getId())
            {
                shown = i + 1;
            }
        }
        return PreviewDialog.menu(activity, anchor, "Choose a Copy", labels.toArray(new String[0]),
                                  icons.toArray(new String[0]), shown, n -> {
                                      Video chosen = ordered.get(n - 1);
                                      PreviewVariants.remember(activity, chosen);
                                      select.accept(chosen);
                                  });
    }
}
