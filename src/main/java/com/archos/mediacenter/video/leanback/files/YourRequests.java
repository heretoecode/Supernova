package com.archos.mediacenter.video.leanback.files;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.requests.Requesting;
import com.archos.mediacenter.video.leanback.requests.TitlePages;
import com.archos.mediacenter.video.leanback.requests.TitleRow;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.requests.RequestedTitles;
import com.archos.mediacenter.video.requests.RequestedTitles.Asked;
import com.archos.mediacenter.video.requests.Seerr;
import com.archos.mediacenter.video.requests.SeerrTitle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * #364: Files › Your Library › Your Requests (DISCOVER_REQUEST.md, `tv/12`): what was asked for through Seerr and is on
 * its way, and what came in the last thirty days; and the row in Your Library that opens it.
 */
final class YourRequests
{
    /** What Seerr last said; null until it has. */
    private static List<Asked> last;

    private final Context context;
    private final FileRows rows;
    private final EveryMinute<Optional<List<Asked>>> clock;
    private boolean silent;

    /** {@code changed}: the tab is to be drawn again. */
    YourRequests(Context context, FileRows rows, Runnable changed)
    {
        this.context = context;
        this.rows = rows;
        Context app = context.getApplicationContext();
        clock = new EveryMinute<>(() -> Optional.ofNullable(RequestedTitles.all(app)), found -> {
            String before = words();
            silent = !found.isPresent();
            last = found.orElse(last);
            if (!words().equals(before))
            {
                changed.run();
            }
        });
    }

    private String words()
    {
        if (last == null)
        {
            return silent ? "silent" : "";
        }
        InLibrary library = InLibrary.now();
        StringBuilder words = new StringBuilder("·");
        for (Asked one : last)
        {
            words.append(one.title.key()).append(one.line()).append(library.state(one.title).words()).append('|');
        }
        return words.toString();
    }

    private static List<Asked> some(boolean arrived)
    {
        List<Asked> some = new ArrayList<>(last == null ? new ArrayList<>() : last);
        some.removeIf(one -> one.arrived != null != arrived);
        return some;
    }

    /** The first row of Your Library, while Seerr is connected. */
    void door(LinearLayout column, Runnable open)
    {
        if (!Seerr.connected(context))
        {
            return;
        }
        int coming = some(false).size();
        int arrived = some(true).size();
        List<String> line = new ArrayList<>();
        if (coming > 0)
        {
            line.add(coming + " on their way");
        }
        if (arrived > 0)
        {
            line.add(arrived + " arrived in the last " + RequestedTitles.ARRIVED_DAYS + " days");
        }
        rows.heading(column, "Requests", "tray", false);
        rows.row(column, "download", "Your Requests",
                 line.isEmpty() ? last == null ? "What you've asked Seerr for" : "Nothing on its way"
                                : String.join(" · ", line), null, open, true);
        column.addView(new Watch(context));
    }

    void page(LinearLayout column)
    {
        List<Asked> coming = some(false);
        List<Asked> arrived = some(true);
        rows.crumb(column, "Your Library", "Your Requests",
                   (coming.isEmpty() ? "" : coming.size() + " on their way · ") + "from Seerr");
        column.addView(new Watch(context));
        if (!coming.isEmpty())
        {
            rows.heading(column, "On Their Way", "download", false);
            titles(column, coming, true);
        }
        if (!arrived.isEmpty())
        {
            rows.heading(column, SupernovaStyle.beside("Arrived", "last " + RequestedTitles.ARRIVED_DAYS + " days"),
                         "check", !coming.isEmpty());
            titles(column, arrived, coming.isEmpty());
        }
        if (coming.isEmpty() && arrived.isEmpty())
        {
            rows.foot(column, last != null ? "Nothing requested in the last while. A film or show that isn't in your "
                + "library has Request on its page." : silent ? "Seerr can't be reached just now" : "Looking…");
        }
    }

    private void titles(LinearLayout column, List<Asked> titles, boolean top)
    {
        InLibrary library = InLibrary.now();
        Activity activity = (Activity) context;
        for (int i = 0; i < titles.size(); i++)
        {
            Asked asked = titles.get(i);
            SeerrTitle title = asked.title;
            TitleRow row = new TitleRow(context);
            row.line(i > 0);
            row.show(title, library.state(title).listed(), asked.line(),
                     () -> TitlePages.open(activity, title.kind, title.id, title.name, title.backdrop));
            if (asked.arrived == null)
            {
                row.button("Cancel request", "close",
                           () -> Requesting.cancel(activity, asked.requests, clock::ask));
            }
            row.setTag(top && i == 0 ? "files.row.first" : FileRows.ROW);
            row.setTag(R.id.files_row, title.key());
            column.addView(row, new LinearLayout.LayoutParams(-1, ProgressBadge.px(context, TitleRow.HEIGHT_PX)));
        }
    }

    /** Seerr is asked only while this is on the screen. */
    private final class Watch extends View
    {
        Watch(Context context)
        {
            super(context);
            setLayoutParams(new LinearLayout.LayoutParams(0, 0));
        }

        @Override
        protected void onWindowVisibilityChanged(int visibility)
        {
            super.onWindowVisibilityChanged(visibility);
            if (visibility == VISIBLE)
            {
                clock.start();
            }
            else
            {
                clock.stop();
            }
        }
    }

    static void forget()
    {
        last = null;
    }
}
