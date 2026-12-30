package com.archos.mediacenter.video.leanback;

import android.view.View;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

import java.util.ArrayList;
import java.util.List;

/**
 * A page that sums up its files' tracks ({@link TrackFacts}): it has those that nobody knows yet looked into, and
 * draws itself again as they come, at most once every couple of seconds and only while it is on screen.
 */
public final class TracksWanted
{
    private static final long EVERY_MS = 2000;

    private final View page;
    private final Runnable changed;
    private final Runnable check = this::check;
    private List<Entry> missing = new ArrayList<>();
    private int looks;

    public TracksWanted(View page, Runnable changed)
    {
        this.page = page;
        this.changed = changed;
    }

    public void of(List<Entry> files)
    {
        List<Entry> now = new ArrayList<>();
        for (Entry file : files)
        {
            if (file.tracks == null)
            {
                now.add(file);
            }
        }
        page.removeCallbacks(check);
        if (now.isEmpty())
        {
            return;
        }
        if (!missing.containsAll(now))
        {
            PreviewMetadata.tracks(page.getContext(), now);
        }
        missing = now;
        looks = PreviewMetadata.looks();
        page.postDelayed(check, EVERY_MS);
    }

    private void check()
    {
        if (!page.isAttachedToWindow())
        {
            return;
        }
        if (PreviewMetadata.looks() != looks)
        {
            changed.run();
        }
        else
        {
            page.postDelayed(check, EVERY_MS);
        }
    }
}
