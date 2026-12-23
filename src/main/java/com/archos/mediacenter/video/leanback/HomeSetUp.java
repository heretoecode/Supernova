package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.leanback.onboarding.Onboarding;
import com.archos.mediacenter.video.leanback.onboarding.OnboardingPage;
import java.util.Collections;
import java.util.List;

/**
 * What Home shows in place of its hero and rows until the first titles are in (ONBOARDING.md): the steps, "Finding
 * your videos", or nothing found. The steps' page is made once and kept while Home is.
 */
final class HomeSetUp
{
    enum Shows
    {
        STEPS,
        FINDING,
        NOTHING_FOUND,
        OVER
    }

    interface Host extends OnboardingPage.Host
    {
        void openFiles();
    }

    /** A scan just asked for takes a moment to say it is running; Home doesn't flicker between the two. */
    private static final long SCAN_BEGINS_MS = 20_000;
    private final Host host;
    private OnboardingPage page;

    HomeSetUp(Host host)
    {
        this.host = host;
    }

    /** {@code nothingYet}: the library has been read and holds no titles. */
    static Shows shows(Context context, boolean nothingYet)
    {
        if (Onboarding.neededOnHome(context))
        {
            return Shows.STEPS;
        }
        if (!nothingYet)
        {
            return Shows.OVER;
        }
        long since = Onboarding.sinceFinished();
        if (PreviewLibraryScan.building() || since >= 0 && since < SCAN_BEGINS_MS)
        {
            return Shows.FINDING;
        }
        return since >= 0 ? Shows.NOTHING_FOUND : Shows.OVER;
    }

    /** True while the steps are on the screen. */
    boolean on()
    {
        return page != null && page.isAttachedToWindow();
    }

    boolean focusFirst()
    {
        return on() && page.focusFirst();
    }

    /** Back goes a step back; false from Welcome, which leaves as Home always does. */
    boolean back()
    {
        return on() && page.back();
    }

    /** "Add your videos" on an empty library page while setting up: that step is what Home shows next. */
    void toAddVideos(Context context)
    {
        if (page == null)
        {
            Onboarding.toAddVideos(context);
            return;
        }
        page.toAddVideos();
    }

    /** True when Up leaves for the top bar. */
    boolean atTop()
    {
        return page == null || page.atTop();
    }

    /** A drive was plugged in or taken out, or its size read. */
    void drives(List<Box> files)
    {
        if (page != null)
        {
            page.setDrives(FilesPageData.devicesNow(files, Collections.emptyList(), page::setDrives));
        }
    }

    /** Fills Home's box, the whole page under the top bar; {@code top} is the space the bar takes. */
    void draw(LinearLayout box, Shows shows, int top, List<Box> files)
    {
        Context context = box.getContext();
        if (shows == Shows.NOTHING_FOUND)
        {
            new EmptyPage("Nothing was found in the folders you chose.", "Add your videos", "plus", host::openFiles)
                .whole("film")
                .draw(box, "No videos yet");
            return;
        }
        if (shows == Shows.FINDING)
        {
            box.addView(OnboardingPage.finding(context, top), new LinearLayout.LayoutParams(-1, -1));
            return;
        }
        if (page == null)
        {
            page = new OnboardingPage(context, top, host);
        }
        if (page.getParent() instanceof ViewGroup)
        {
            ((ViewGroup) page.getParent()).removeView(page);
        }
        drives(files);
        box.addView(page, new LinearLayout.LayoutParams(-1, -1));
    }
}
