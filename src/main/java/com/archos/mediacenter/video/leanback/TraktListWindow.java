package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;
import com.archos.mediacenter.video.leanback.PreviewHomeRows.Row;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.settings.TraktCode;
import com.archos.mediacenter.video.leanback.trakt.TraktLists;
import com.archos.mediacenter.video.leanback.trakt.TraktRows;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Add a Trakt list (page sheet TRAKT_ROW.md; {@code trakt-list-row/tv-v4/02}–{@code 04}): one window in place of
 * Customise Home, with the lists on the left (yours, trending, popular, or what you search for) and the chosen one's
 * row on the right. Long-pressing the row on Home opens the same window to change or delete it.
 */
final class TraktListWindow
{
    /** The window at 1080p: 1656 × 916 px, 132 px from the left, its left column 760 px. */
    static final int WIDTH_DP = 828;
    static final int HEIGHT_DP = 458;
    static final int LISTS_DP = 380;
    static final long TYPING_MS = 500;
    static final float DIM = .55f;

    /** What the caller does with the row. */
    interface Done
    {
        void added(Row row);

        void changed(Row row);

        void deleted(Row row);

        /** The row's titles, or their pictures, have arrived: Home draws it again. */
        void found();

        void closed();
    }

    private interface Ask
    {
        List<TraktLists.Named> lists() throws Exception;
    }

    private final Context context;
    private final Row row;
    private final boolean editing;
    private final Done done;
    private final Dialog dialog;
    private final Columns columns;
    private final LinearLayout left;
    private final LinearLayout right;
    private final TraktRowColumn settings;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newFixedThreadPool(3, task -> {
        Thread thread = new Thread(task, "SupernovaTraktLists");
        thread.setDaemon(true);
        return thread;
    });
    private final Runnable search = this::searchNow;
    private LinearLayout field;
    private KeyboardInput input;
    private PreviewKeyboard keys;
    private FloatingPanel lists;
    private View listsScroll;
    private Group yours;
    private Group trending;
    private Group popular;
    private Group matches;
    private TraktCode code;
    private boolean closed;
    private boolean finished;
    /** The remote has been used, so focus is left where it is when lists arrive. */
    private boolean touched;

    /** One group of lists: its heading, and what is known of it. */
    private final class Group
    {
        final String key;
        String heading;
        final Ask ask;
        List<TraktLists.Named> found;
        boolean failed;

        Group(String key, String heading, Ask ask)
        {
            this.key = key;
            this.heading = heading;
            this.ask = ask;
        }

        void load()
        {
            failed = false;
            found = null;
            read(lists -> {
                found = lists;
                failed = lists == null;
                show();
            });
        }

        /** Asks Trakt on a worker; null when it couldn't be reached. */
        void read(java.util.function.Consumer<List<TraktLists.Named>> answered)
        {
            worker.execute(() -> {
                List<TraktLists.Named> answer = null;
                try
                {
                    answer = ask.lists();
                }
                catch (Exception unread)
                {
                    Diagnostics.event("trakt_lists_unread", "group", key, "reason",
                                      unread.getClass().getSimpleName());
                }
                List<TraktLists.Named> lists = answer;
                main.post(() -> {
                    if (!closed)
                    {
                        answered.accept(lists);
                    }
                });
            });
        }
    }

    private TraktListWindow(Context context, Row row, boolean editing, Snapshot library, Done done)
    {
        this.context = context;
        this.row = row;
        this.editing = editing;
        this.done = done;
        dialog = PreviewDialog.create(context, "trakt.list");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        columns = new Columns(context);
        columns.setTag("trakt.window");
        columns.setBackground(SupernovaStyle.glass(context));
        left = new LinearLayout(context);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setTag("trakt.lists");
        right = new LinearLayout(context);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setTag("trakt.row");
        columns.addView(left, new LinearLayout.LayoutParams(dp(LISTS_DP), -1));
        View line = new View(context);
        line.setBackgroundColor(SupernovaStyle.HEADING_LINE);
        columns.addView(line, new LinearLayout.LayoutParams(Math.max(1, dp(.5f)), -1));
        columns.addView(right, new LinearLayout.LayoutParams(0, -1, 1));
        settings = new TraktRowColumn(context, row, editing, owned(library), right, new TraktRowColumn.Use()
        {
            @Override
            public void changed()
            {
                done.changed(row);
            }

            @Override
            public void add(TraktRows.Found found)
            {
                TraktListWindow.this.add(found);
            }

            @Override
            public void looked(TraktRows.Found found)
            {
                TraktRows.begin(context, row.id, row.list, row.maximum, found, done::found);
            }

            @Override
            public void delete()
            {
                finished = true;
                dialog.dismiss();
                done.deleted(row);
            }
        });
        yours = new Group("yours", "Your Lists", () -> TraktLists.yours(context));
        trending = new Group("trending", "Trending on Trakt", () -> TraktLists.trending(context));
        popular = new Group("popular", "Popular on Trakt", () -> TraktLists.popular(context));
        buildSearch();
        dialog.setContentView(columns);
        dialog.setOnKeyListener((d, key, event) -> key(key, event));
        dialog.setOnDismissListener(gone -> close());
    }

    /** Opens the window for a new row ({@code row} without a list) or for one on Home. */
    static Dialog show(Context context, Row row, boolean editing, Snapshot library, Done done)
    {
        TraktListWindow window = new TraktListWindow(context, row, editing, library, done);
        window.open();
        return window.dialog;
    }

    /** "movie:603" and "tv:1399" for everything in the library. */
    static Set<String> owned(Snapshot library)
    {
        Set<String> owned = new HashSet<>();
        if (library != null)
        {
            for (Entry movie : library.movies)
            {
                owned.add("movie:" + movie.onlineId);
            }
            for (Entry show : library.shows)
            {
                owned.add("tv:" + show.onlineId);
            }
        }
        return owned;
    }

    private void open()
    {
        if (editing)
        {
            settings.choose(new TraktLists.Named(row.list, row.listName, by(row.listLine), titles(row.listLine),
                                                 row.yours));
        }
        show();
        trending.load();
        popular.load();
        if (TraktCode.signedIn(context))
        {
            yours.load();
        }
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(DIM);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        at.y = TvLayout.heroTop(context);
        at.width = dp(WIDTH_DP);
        at.height = Math.min(dp(HEIGHT_DP),
                             context.getResources().getDisplayMetrics().heightPixels - at.y - dp(16));
        window.setAttributes(at);
        (editing ? settings.focus() : field).requestFocus();
        Diagnostics.event("trakt_window_opened", "editing", editing);
    }

    private static String by(String line)
    {
        int dot = line.lastIndexOf(" · ");
        return line.startsWith("by ") && dot > 3 ? line.substring(3, dot) : "";
    }

    private static int titles(String line)
    {
        String count = line.substring(line.lastIndexOf(' ', Math.max(0, line.lastIndexOf(' ') - 1)) + 1)
                           .replaceAll("[^0-9]", "");
        return count.isEmpty() ? 0 : Integer.parseInt(count);
    }

    private void add(TraktRows.Found found)
    {
        finished = true;
        if (found != null)
        {
            TraktRows.begin(context, row.id, row.list, row.maximum, found, done::found);
        }
        dialog.dismiss();
        done.added(row);
    }

    private void close()
    {
        closed = true;
        main.removeCallbacks(search);
        settings.stop();
        worker.shutdownNow();
        if (code != null)
        {
            code.stop();
        }
        if (!finished)
        {
            done.closed();
        }
    }

    // ---- the lists ----

    /** Draws the left column's lists again, keeping the remote on the row it was on. */
    private void show()
    {
        View held = listsScroll == null ? null : listsScroll.findFocus();
        Object tag = held == null ? null : held.getTag();
        int scrolled = listsScroll == null ? 0 : listsScroll.getScrollY();
        lists = new FloatingPanel(context, "Lists");
        if (matches != null)
        {
            group(matches);
        }
        else
        {
            if (code != null)
            {
                lists.heading(yours.heading);
                // From the list drawn before, where it still is when lists arrive while the code is shown.
                if (signIn.getParent() != null)
                {
                    ((ViewGroup) signIn.getParent()).removeView(signIn);
                }
                lists.body.addView(signIn);
            }
            else if (TraktCode.signedIn(context))
            {
                group(yours);
            }
            else
            {
                lists.heading(yours.heading);
                lists.door("trakt.signin", "people", "Sign in to Trakt", "To see your own lists here", this::askCode);
            }
            group(trending);
            group(popular);
        }
        View before = listsScroll;
        listsScroll = lists.embedded();
        // The next list takes the remote before the old one goes, so focus never falls to the search box between.
        left.addView(listsScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        View next = tag == null ? null : lists.body.findViewWithTag(tag);
        if (next == null && (held != null || !touched && !editing && field.isFocused()) && trending.found != null
            && !trending.found.isEmpty())
        {
            next = lists.body.findViewWithTag("trakt.list:" + trending.found.get(0).id());
        }
        if (next != null)
        {
            next.requestFocus();
        }
        else if (held != null)
        {
            field.requestFocus();
        }
        if (before != null)
        {
            left.removeView(before);
        }
        if (tag != null)
        {
            listsScroll.post(() -> listsScroll.scrollTo(0, scrolled));
        }
    }

    private void group(Group group)
    {
        lists.heading(group.heading);
        if (group.failed)
        {
            lists.door("trakt.again:" + group.key, "refresh", "Trakt couldn't be reached", "OK tries again", () -> tryAgain(group));
            return;
        }
        if (group.found == null)
        {
            soft("Asking Trakt…");
            return;
        }
        if (group.found.isEmpty())
        {
            soft(group == yours ? "You have no lists on Trakt yet" : "No lists here just now");
            return;
        }
        TraktLists.Named chosen = settings.list();
        for (TraktLists.Named list : group.found)
        {
            String tag = "trakt.list:" + list.id();
            if (lists.body.findViewWithTag(tag) != null)
            {
                continue; // a trending list is often a popular one too: shown once
            }
            lists.choice(tag, "list", list.name(), list.line(), chosen != null && chosen.id() == list.id(),
                         () -> choose(list));
        }
    }

    private void tryAgain(Group group)
    {
        if (group == matches)
        {
            matches = null;
            searchNow();
            return;
        }
        group.load();
        show();
    }

    private void soft(String words)
    {
        TextView line = new TextView(context);
        line.setText(words);
        line.setTag("trakt.soft");
        line.setTextSize(12);
        line.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        line.setPadding(dp(10), dp(6), dp(10), dp(6));
        lists.body.addView(line);
    }

    private void choose(TraktLists.Named list)
    {
        settings.choose(list);
        for (int i = 0; i < lists.body.getChildCount(); i++)
        {
            View each = lists.body.getChildAt(i);
            if (each.findViewWithTag("tick") != null)
            {
                FloatingPanel.tick(each, ("trakt.list:" + list.id()).equals(each.getTag()));
            }
        }
        if (!editing)
        {
            settings.focus().requestFocus();
        }
        Diagnostics.event("trakt_list_chosen", "titles", list.titles(), "yours", list.yours());
    }

    // ---- search ----

    private void buildSearch()
    {
        field = new LinearLayout(context);
        field.setTag("trakt.search");
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setPadding(dp(13), 0, dp(13), 0);
        field.setFocusable(true);
        field.setFocusableInTouchMode(true);
        field.setClickable(true);
        field.setContentDescription("Search lists, or paste a link");
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(new PreviewIcon("search"));
        field.addView(mark, new LinearLayout.LayoutParams(dp(15), dp(15)));
        input = new KeyboardInput(context);
        input.setHint("Search lists, or paste a link");
        input.setTextSize(13.5f);
        input.setBackground(null);
        input.setPadding(dp(11), 0, 0, 0);
        input.setTag("trakt.search.words");
        field.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
        field.setOnFocusChangeListener((v, has) -> paintField());
        field.setOnClickListener(v -> type());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, dp(36));
        size.setMargins(dp(11), dp(9), dp(11), dp(2));
        left.addView(field, size);
        keys = new PreviewKeyboard(context, input, () -> settings.focus().requestFocus());
        keys.setTag("trakt.keyboard");
        keys.setVisibility(View.GONE);
        keys.setBack(this::closeKeys);
        LinearLayout.LayoutParams keysSize = new LinearLayout.LayoutParams(-1, -2);
        keysSize.setMargins(dp(11), 0, dp(11), dp(4));
        left.addView(keys, keysSize);
        input.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after)
            {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count)
            {
                main.removeCallbacks(search);
                main.postDelayed(search, TYPING_MS);
            }

            @Override
            public void afterTextChanged(Editable text)
            {
            }
        });
        paintField();
    }

    private boolean typing()
    {
        return keys.getVisibility() == View.VISIBLE;
    }

    private void type()
    {
        keys.setVisibility(View.VISIBLE);
        paintField();
        input.setSelection(input.length());
        keys.post(keys::focusLastKey);
        keys.focusLastKey();
    }

    /** RULES §15: Back closes the keyboard and keeps the words. */
    private void closeKeys()
    {
        field.requestFocus();
        keys.setVisibility(View.GONE);
        paintField();
    }

    private void paintField()
    {
        boolean focused = field.isFocused();
        GradientDrawable box = new GradientDrawable();
        box.setCornerRadius(dp(8));
        box.setColor(focused ? SupernovaStyle.FOCUS_FILL : 0xFF2A2D33);
        if (typing() && !focused)
        {
            box.setStroke(Math.max(1, dp(1)), Color.WHITE);
        }
        field.setBackground(box);
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        input.setTextColor(ink);
        input.setHintTextColor(focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : 0xFF8F97A6);
        ((ImageView) field.getChildAt(0)).getDrawable().setColorFilter(
            new android.graphics.PorterDuffColorFilter(ink, android.graphics.PorterDuff.Mode.SRC_IN));
    }

    private void searchNow()
    {
        String typed = input.getText().toString().trim();
        if (typed.length() < 2)
        {
            if (matches != null)
            {
                matches = null;
                show();
            }
            return;
        }
        Group asked = new Group("search", "Looking…", () -> TraktLists.search(context, typed));
        if (matches == null)
        {
            matches = asked;
            show();
        }
        asked.read(answer -> searched(asked, typed, answer));
    }

    private void searched(Group asked, String words, List<TraktLists.Named> answer)
    {
        if (!words.equals(input.getText().toString().trim()))
        {
            return; // more was typed meanwhile, and that is being looked for
        }
        asked.found = answer;
        asked.failed = answer == null;
        int count = answer == null ? 0 : answer.size();
        asked.heading = asked.failed ? "Search" : count == 1 ? "1 List Matches" : count + " Lists Match";
        matches = asked;
        show();
    }

    // ---- signing in, in place ----

    private LinearLayout signIn;

    private void askCode()
    {
        SignInHere here = new SignInHere();
        signIn = here.whole;
        code = new TraktCode(context, here);
        show();
        here.again.requestFocus();
        code.newCode();
    }

    private void cancelCode()
    {
        code.stop();
        code = null;
        show();
        View door = lists.body.findViewWithTag("trakt.signin");
        if (door != null)
        {
            door.requestFocus();
        }
    }

    /** {@code tv-v4/03b}: the two lines, the code beside its QR code, what it is waiting for, and New code. */
    private final class SignInHere implements TraktCode.Face
    {
        final LinearLayout whole = new LinearLayout(context);
        final TextView letters;
        final ImageView qr = new ImageView(context);
        final TextView status;
        final TextView again;

        SignInHere()
        {
            whole.setOrientation(LinearLayout.VERTICAL);
            whole.setTag("trakt.signin.here");
            whole.setPadding(dp(11), dp(10), dp(11), dp(10));
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(dp(9));
            box.setColor(0x0DFFFFFF);
            whole.setBackground(box);
            android.text.SpannableString how = new android.text.SpannableString(
                "On your phone, go to trakt.tv/activate and enter this code, or scan the QR code to open it with the "
                + "code filled in.");
            how.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 21, 38, 0);
            whole.addView(words(how, 12.5f, Color.WHITE));
            LinearLayout pair = new LinearLayout(context);
            pair.setGravity(Gravity.CENTER_VERTICAL);
            letters = words("········", 27, Color.WHITE);
            letters.setTag("trakt.code");
            letters.setTypeface(SupernovaStyle.LABEL);
            letters.setLetterSpacing(.1f);
            letters.setPadding(dp(13), dp(6), dp(13), dp(6));
            GradientDrawable plate = new GradientDrawable();
            plate.setCornerRadius(dp(8));
            plate.setColor(0xFF2A2D33);
            letters.setBackground(plate);
            pair.addView(letters);
            qr.setTag("trakt.qr");
            qr.setContentDescription("QR code to Trakt's activate page with the code filled in");
            qr.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams qrSize = new LinearLayout.LayoutParams(dp(85), dp(85));
            qrSize.leftMargin = dp(20);
            pair.addView(qr, qrSize);
            whole.addView(pair, below(10));
            LinearLayout waiting = new LinearLayout(context);
            waiting.setGravity(Gravity.CENTER_VERTICAL);
            ImageView ring = new ImageView(context);
            DoubleRingDrawable turning = new DoubleRingDrawable();
            ring.setImageDrawable(turning);
            turning.start();
            waiting.addView(ring, new LinearLayout.LayoutParams(dp(15), dp(15)));
            status = words("Getting a code…", 12, Color.WHITE);
            status.setTag("trakt.status");
            status.setPadding(dp(7), 0, 0, 0);
            waiting.addView(status);
            whole.addView(waiting, below(10));
            TextView only = words("This only lets Supernova read your lists. Telling Trakt what you watch stays off; "
                                  + "turn it on in Settings › Services › Trakt.", 12, SupernovaStyle.TEXT_SECONDARY);
            only.setLineSpacing(dp(2), 1f);
            whole.addView(only, below(7));
            again = TvButton.create(context, "New code", () -> code.newCode(), false);
            PreviewIcon.apply(again, "refresh", 15);
            again.setTag("trakt.newcode");
            whole.addView(again, below(7));
        }

        private TextView words(CharSequence text, float size, int colour)
        {
            TextView view = new TextView(context);
            view.setText(text);
            view.setTextSize(size);
            view.setTextColor(colour);
            return view;
        }

        private LinearLayout.LayoutParams below(float gap)
        {
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.topMargin = dp(gap);
            return size;
        }

        private void say(String words)
        {
            status.setText(words);
        }

        @Override
        public void asking()
        {
            say("Getting a code…");
        }

        @Override
        public void code(String made, Bitmap image)
        {
            letters.setText(made);
            letters.setAlpha(1f);
            qr.setAlpha(1f);
            qr.setImageBitmap(image);
            say("Waiting for you to confirm · Back cancels");
        }

        @Override
        public void failed(String why)
        {
            say(why);
        }

        @Override
        public void ranOut()
        {
            say("The code ran out · New code gives you another");
            letters.setAlpha(.3f);
            qr.setAlpha(.3f);
        }

        @Override
        public void signedIn(String user)
        {
            code = null;
            yours.load();
            show();
        }
    }

    // ---- the remote ----

    private boolean key(int key, KeyEvent event)
    {
        touched = true;
        if (key == KeyEvent.KEYCODE_BACK)
        {
            boolean inPlace = code != null || typing();
            if (inPlace && event.getAction() == KeyEvent.ACTION_UP)
            {
                if (typing())
                {
                    closeKeys();
                }
                else
                {
                    cancelCode();
                }
            }
            return inPlace;
        }
        if (typing() && event.getAction() == KeyEvent.ACTION_DOWN
            && (event.getUnicodeChar() != 0 || key == KeyEvent.KEYCODE_DEL || key == KeyEvent.KEYCODE_FORWARD_DEL)
            && key != KeyEvent.KEYCODE_ENTER && key != KeyEvent.KEYCODE_DPAD_CENTER)
        {
            return input.onKeyDown(key, event);
        }
        return false;
    }

    /** The two columns: Up and Down stay in one, Left and Right go to where the remote was in the other. */
    private final class Columns extends LinearLayout
    {
        private View lastLeft;

        Columns(Context context)
        {
            super(context);
        }

        @Override
        public void requestChildFocus(View child, View focused)
        {
            super.requestChildFocus(child, focused);
            if (child == left)
            {
                lastLeft = focused;
            }
        }

        @Override
        public View focusSearch(View focused, int direction)
        {
            boolean here = within(left, focused);
            if (here && direction == View.FOCUS_RIGHT)
            {
                return settings.list() == null ? focused : settings.focus();
            }
            if (!here && direction == View.FOCUS_LEFT)
            {
                return lastLeft != null && within(left, lastLeft) && lastLeft.isShown() ? lastLeft : field;
            }
            View next = super.focusSearch(focused, direction);
            return next != null && within(here ? left : right, next) ? next : focused;
        }
    }

    private static boolean within(View column, View view)
    {
        for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null)
        {
            if (at == column)
            {
                return true;
            }
        }
        return false;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }
}
