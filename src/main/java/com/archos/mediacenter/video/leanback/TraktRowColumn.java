package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewHomeRows.Row;
import com.archos.mediacenter.video.leanback.trakt.TraktLists;
import com.archos.mediacenter.video.leanback.trakt.TraktRows;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The right side of the Add a Trakt list window (TRAKT_ROW.md {@code tv-v4/02}, {@code 04}): the chosen list, how much
 * of it you can stream on your services, and the row's own settings. Grey until a list is chosen.
 */
final class TraktRowColumn
{
    static final String NOTE = "Only titles you can stream on your services; titles in your library are left out. "
                               + "Checked every day; the row hides while nothing is available.";
    static final String CHECKING = "Checking";
    private static final float GREY = .4f;

    /** What the window does with the row: kept as it changes when it is on Home already, or added. */
    interface Use
    {
        void changed();

        void add(TraktRows.Found found);

        /** A row on Home already: what its list holds now. */
        void looked(TraktRows.Found found);

        void delete();
    }

    private final Context context;
    private final Row row;
    /** On Home already: its settings apply as they are made, and it can be deleted. */
    private final boolean editing;
    private final Set<String> owned;
    private final Use use;
    private final LinearLayout place;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaTraktWindow");
        thread.setDaemon(true);
        return thread;
    });
    /** Each list chosen bumps this, so an earlier one's answers are ignored. */
    private final AtomicInteger asked = new AtomicInteger();
    private FloatingPanel rows;
    private TextView value;
    private TextView split;
    private TextView nameValue;
    private View button;
    private boolean nameTyped;
    /** Another list was chosen for a row on Home, and Home doesn't know yet: told once it has been looked through. */
    private boolean unsaved;
    private TraktLists.Named list;
    private TraktRows.Found found;
    private String said;

    TraktRowColumn(Context context, Row row, boolean editing, Set<String> owned, LinearLayout place, Use use)
    {
        this.context = context;
        this.row = row;
        this.editing = editing;
        this.owned = owned;
        this.place = place;
        this.use = use;
        nameTyped = editing && !row.name.equals(shortened(row.listName));
        build();
    }

    /** The list the row shows, and what of it is on your services, looked up while the window stays usable. */
    void choose(TraktLists.Named chosen)
    {
        unsaved |= editing && list != null && list.id() != chosen.id();
        list = chosen;
        found = null;
        said = null;
        row.list = chosen.id();
        row.listName = chosen.name();
        row.listLine = chosen.line();
        row.yours = chosen.yours();
        if (!nameTyped)
        {
            row.name = shortened(chosen.name());
        }
        build();
        look();
    }

    /**
     * The row's name from its list's: at most forty characters, as every row's (Customise Home). A list named like an
     * address, which a backup never holds, starts as "Trakt list".
     */
    static String shortened(String name)
    {
        String whole = name.trim();
        // Never half of an emoji before the dots.
        int end = whole.length() > 40 && Character.isHighSurrogate(whole.charAt(38)) ? 38 : 39;
        String row = whole.length() <= 40 ? whole : whole.substring(0, end).trim() + "…";
        return HomeIntentCodec.allowed(row, 40) ? row : "Trakt list";
    }

    TraktLists.Named list()
    {
        return list;
    }

    View focus()
    {
        return button != null ? button : rows.first();
    }

    void stop()
    {
        asked.incrementAndGet();
        worker.shutdownNow();
        save();
    }

    private void save()
    {
        if (unsaved)
        {
            unsaved = false;
            use.changed();
        }
    }

    private void look()
    {
        int mine = asked.incrementAndGet();
        TraktLists.Named looking = list;
        if (!StreamingRepository.enabled(context) || StreamingRepository.selected(context).isEmpty())
        {
            say("No services chosen", "Choose them in Settings › Services › Your services");
            return;
        }
        say(CHECKING + "…", "");
        worker.execute(() -> {
            try
            {
                TraktLists.Contents contents = TraktLists.contents(context, looking);
                TraktRows.Found held = TraktRows.look(context, contents, owned, List.of(), (at, of) -> {
                    if (at % 5 == 0)
                    {
                        main.post(() -> {
                            if (mine == asked.get())
                            {
                                say(CHECKING + " " + at + " of " + of, "");
                            }
                        });
                    }
                }, () -> mine != asked.get());
                main.post(() -> {
                    if (held != null && mine == asked.get())
                    {
                        found = held;
                        say(held.count(), held.split());
                        if (editing)
                        {
                            use.looked(held);
                            save();
                        }
                    }
                });
            }
            catch (Exception failed)
            {
                if (mine != asked.get())
                {
                    return; // stopped: another list was chosen, or the window was closed
                }
                Diagnostics.event("trakt_list_unread", "reason", failed.getClass().getSimpleName());
                main.post(() -> {
                    if (mine == asked.get())
                    {
                        say("Couldn't be checked", "Supernova tries again every hour");
                        save();
                    }
                });
            }
        });
    }

    private void say(String count, String second)
    {
        said = count;
        value.setText(count);
        split.setText(second);
        // #274: with nothing to say under it, the label is level with its icon and the count.
        split.setVisibility(second.isEmpty() ? View.GONE : View.VISIBLE);
        ((View) value.getParent()).setContentDescription(
            "On your services, " + count + (second.isEmpty() ? "" : ", " + second));
    }

    private void build()
    {
        boolean chosen = list != null;
        place.removeAllViews();
        place.addView(heading(chosen));
        rows = new FloatingPanel(context, "The row");
        value = rows.fact("trakt.services", "cloud", "On your services", chosen ? " " : null,
                          chosen ? said == null ? "" : said : "Choose a list first");
        split = ((View) value.getParent()).findViewWithTag("second");
        if (chosen)
        {
            split.setVisibility(View.GONE);
        }
        else
        {
            value.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        }
        rows.heading("The Row");
        nameValue = rows.opener("trakt.row.name", "letter-t", "Row name", chosen ? row.name : "", this::typeName);
        TextView[] icon = {null};
        icon[0] = rows.opener("trakt.row.icon", "shapes", "Icon", chosen ? iconWord() : "", () ->
            IconPicker.forRow(context, row.icon, (View) icon[0].getParent(), onScreen(place), picked -> {
                row.icon = picked;
                icon[0].setText(iconWord());
                changed();
            }));
        int maximum = 0;
        String[] counts = new String[HomeCustomisePanel.MAXIMUM.length];
        for (int i = 0; i < counts.length; i++)
        {
            counts[i] = String.valueOf(HomeCustomisePanel.MAXIMUM[i]);
            maximum = HomeCustomisePanel.MAXIMUM[i] <= row.maximum ? i : maximum;
        }
        rows.chips("trakt.row.maximum", "hash-count", "Maximum items", counts, maximum, n -> {
            row.maximum = HomeCustomisePanel.MAXIMUM[n];
            changed();
        });
        note();
        button = null;
        if (editing)
        {
            rows.line();
            rows.delete("trakt.row.delete", "Delete this row", "The list on Trakt isn't touched.", use::delete);
        }
        else
        {
            TextView add = TvButton.create(context, "Add row", () -> use.add(found), false);
            PreviewIcon.apply(add, "plus", 16);
            add.setTag("trakt.add");
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.topMargin = dp(6);
            size.leftMargin = dp(2);
            rows.body.addView(add, size);
            button = add;
        }
        if (!chosen)
        {
            grey();
        }
        place.addView(rows.embedded(), new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private View heading(boolean chosen)
    {
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(24), dp(chosen ? 13 : 14), dp(24), 0);
        TextView title = text(chosen ? list.name() : "Choose a list on the left.", chosen ? 17 : 13.5f, Color.WHITE);
        title.setTag("trakt.list.name");
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(title);
        if (chosen)
        {
            title.setTypeface(SupernovaStyle.LABEL);
            TextView by = text(list.line(), 12, SupernovaStyle.TEXT_SECONDARY);
            by.setTag("trakt.list.line");
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.topMargin = dp(3);
            words.addView(by, size);
        }
        return words;
    }

    private void note()
    {
        TextView note = text(NOTE, 12, SupernovaStyle.TEXT_SECONDARY);
        note.setTag("trakt.note");
        note.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.setMargins(dp(10), dp(8), dp(10), dp(4));
        rows.body.addView(note, size);
    }

    /** Before a list is chosen the row's settings are there to see, grey, and the remote passes them by. */
    private void grey()
    {
        for (int i = 0; i < rows.body.getChildCount(); i++)
        {
            View child = rows.body.getChildAt(i);
            boolean words = "trakt.note".equals(child.getTag()) || "menu.heading".equals(child.getTag());
            if (!words)
            {
                child.setAlpha(GREY);
                FloatingPanel.still(child);
            }
        }
    }

    private void typeName()
    {
        View line = (View) nameValue.getParent();
        PreviewTextInput.showLiveOver(context, "Row name", row.name, line, place, typed -> {
            nameValue.setText(typed);
            String name = typed.trim();
            if (name.isEmpty() || name.length() > 40)
            {
                return;
            }
            nameTyped = true;
            row.name = name;
            changed();
        }).setOnDismissListener(closed -> nameValue.setText(row.name));
    }

    private void changed()
    {
        if (editing)
        {
            use.changed();
        }
    }

    private String iconWord()
    {
        return PickerIcons.known(row.icon) ? row.icon : IconPicker.AUTOMATIC;
    }

    static Rect onScreen(View view)
    {
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + view.getWidth(), at[1] + view.getHeight());
    }

    private TextView text(String words, float size, int colour)
    {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setIncludeFontPadding(false);
        return view;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }
}
