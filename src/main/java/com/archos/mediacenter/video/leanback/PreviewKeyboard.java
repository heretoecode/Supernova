package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shared TV keyboard (0.156 #31, mock-ups {@code docs/design/proposals/search/01}–{@code 04}). The letters page is a
 * number row, lower-case QWERTY with {@code /} after L and {@code . @} after M, and Shift for capitals; {@code #+=}
 * opens a symbols page with everything a password, address or path needs, and ABC returns. The bottom row is
 * {@code #+=} · Voice · Space · Delete · Clear. No Done · Cancel row (R211, owner, 17 Dec): Back closes the keyboard
 * and keeps the text. Spatial movement is explicit and cannot escape through an empty result pane.
 *
 * <p>R147 + R134 (Brief H item 8; RULES §15): the bottom row is {@code #+=} · Voice (the microphone alone, centred)
 * · Space (the word alone) · Delete (the word) · Clear, with no other icons. The keys sit in the keyboard's own thin
 * white outline (70% white, corners a little rounder than a key's), round the keys only, never the text box, with a
 * clear gap of about 30 px at 1080p above it. The same everywhere; only its size changes.
 */
public final class PreviewKeyboard extends LinearLayout {
    public static final String[] ROWS = {"1234567890", "QWERTYUIOP", "ASDFGHJKL/", "ZXCVBNM.@"};
    public static final String[] SYMBOLS = {"!#$%&*()-_", "=+[]{}\\|~`", ":;,?'\"<>^"};
    static final String SHIFT = "Caps Lock";
    static final String SYMBOLS_KEY = "Symbols";
    static final String LETTERS_KEY = "Letters";
    static final String VOICE = "Voice";
    /** R252: the Shift icon as tall as a capital letter's box at the keys' 15 sp. */
    static final int SHIFT_ICON_DP = 16;
    /** About 30 px at 1080p between the text box above and the keyboard's outline (owner, 13 Dec). */
    static final int GAP_ABOVE_DP = 15;
    /** The outline's corners: a little rounder than a key's (keys use SMALL_BOX_RADIUS_DP). */
    static final float OUTLINE_RADIUS_DP = SupernovaStyle.SMALL_BOX_RADIUS_DP + 4f;
    /** Room between the outline and the keys. */
    static final int OUTLINE_PAD_DP = 8;

    private final EditText input;
    private final Runnable leaveRight;
    private final List<List<TextView>> letters = new ArrayList<>();
    private final List<List<TextView>> symbols = new ArrayList<>();
    private final List<TextView> digits = new ArrayList<>();
    private final List<TextView> bottom = new ArrayList<>();
    private final List<LinearLayout> letterRows = new ArrayList<>();
    private final List<LinearLayout> symbolRows = new ArrayList<>();
    private LinearLayout bottomLine;
    private final SupernovaStyle.Box outline;
    private TextView lastKey;
    private TextView shiftKey;
    private TextView pageKey;
    private TextView voiceKey;
    private Runnable leaveDown;
    private Runnable voice;
    private boolean caps;
    private boolean symbolPage;
    private Runnable confirm;
    private Runnable cancel;
    /** R211: what Back on the keyboard does (keep the text and close); null runs {@link #confirm}. */
    private Runnable back;
    /** R211: false where the keyboard stays up and Back belongs to the page (Search). */
    private boolean closesOnBack = true;

    public PreviewKeyboard(Context context, EditText input, Runnable leaveRight) {
        super(context);
        this.input = input;
        this.leaveRight = leaveRight;
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setWillNotDraw(false);
        outline = new SupernovaStyle.Box(0, SupernovaStyle.ON_ARTWORK_OUTLINE, Math.max(1, dp(1)),
                                         PreviewDialog.dp(context, Math.round(OUTLINE_RADIUS_DP)), 0);
        setPadding(dp(OUTLINE_PAD_DP), dp(OUTLINE_PAD_DP) - dp(4), dp(OUTLINE_PAD_DP), 0);
        LinearLayout numbers = line();
        for (char c : ROWS[0].toCharArray())
            digits.add(character(numbers, String.valueOf(c)));
        for (int r = 1; r < ROWS.length; r++) {
            LinearLayout row = line();
            List<TextView> keys = new ArrayList<>();
            if (r == 3) {
                shiftKey = action(row, SHIFT, "⇧", 1f, this::toggleCaps);
                shiftKey.setContentDescription("Shift");
                // R252 (owner, 18 Dec: small and grey): an icon at the letters' size, white, black on focus.
                ((KeyboardKey) shiftKey).setCentreIcon("shift", SHIFT_ICON_DP);
                keys.add(shiftKey);
            }
            for (char c : ROWS[r].toCharArray())
                keys.add(character(row, String.valueOf(c)));
            letters.add(keys);
            letterRows.add(row);
        }
        for (int r = 0; r < SYMBOLS.length; r++) {
            LinearLayout row = line();
            List<TextView> keys = new ArrayList<>();
            if (r == 2)
                keys.add(action(row, LETTERS_KEY, "ABC", 1f, () -> showSymbols(false)));
            for (char c : SYMBOLS[r].toCharArray())
                keys.add(character(row, String.valueOf(c)));
            symbols.add(keys);
            symbolRows.add(row);
            row.setVisibility(GONE);
        }
        LinearLayout last = line();
        bottomLine = last;
        ((LayoutParams) last.getLayoutParams()).bottomMargin = dp(OUTLINE_PAD_DP);
        pageKey = action(last, SYMBOLS_KEY, "#+=", 1.6f, () -> showSymbols(!symbolPage));
        voiceKey = action(last, VOICE, "", 1.6f, () -> {
            if (voice != null)
                voice.run();
        });
        voiceKey.setContentDescription("Voice search");
        // R147: the microphone alone, centred on the key.
        ((KeyboardKey) voiceKey).setCentreIcon("mic", 16);
        // R256 (owner, 19 Dec): the microphone key on every keyboard, so every keyboard has the same bottom row.
        voice = () -> KeyboardVoice.listen(input);
        // R147: Space and Delete are the word alone (the backspace icon wasn't recognisable).
        TextView space = action(last, "Space", "Space", 3.3f, () -> replace(input, " "));
        TextView delete = action(last, "Backspace", "Delete", 1.6f, this::delete);
        delete.setContentDescription("Delete");
        bottom.add(pageKey);
        bottom.add(voiceKey);
        bottom.add(space);
        bottom.add(delete);
        bottom.add(action(last, "Clear", "Clear", 1.6f, () -> input.setText("")));
        // No Phone key (owner, 25 Nov 2026; RULES §15): every key offers the box's input connection instead.
        // R211 (owner, 17 Dec): no Done and no Cancel keys. What you type is kept as you type; Back closes the
        // keyboard and keeps the text; Clear empties the box.
        applyCase();
        lastKey = letters.get(0).get(4); // T, as specified for first entry.
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // The same clear gap under every text box (RULES §15), whichever page hosts the keyboard.
        if (getLayoutParams() instanceof MarginLayoutParams && sitsUnderSomething()) {
            MarginLayoutParams margins = (MarginLayoutParams) getLayoutParams();
            if (margins.topMargin != dp(GAP_ABOVE_DP)) {
                margins.topMargin = dp(GAP_ABOVE_DP);
                requestLayout();
            }
        }
        scaleTo(MeasureSpec.getSize(widthSpec));
        super.onMeasure(widthSpec, heightSpec);
        if (fitWords())
            super.onMeasure(widthSpec, heightSpec);
    }

    /**
     * R256: a key's word stays on one line inside its key. With the TV's larger text, Delete was wider than its key and
     * wrapped onto a second line that the key cut off; a word too wide for its key is now drawn a little smaller.
     */
    private boolean fitWords() {
        boolean changed = false;
        for (List<TextView> row : rows()) {
            for (TextView key : row) {
                int room = key.getMeasuredWidth() - key.getTotalPaddingLeft() - key.getTotalPaddingRight();
                if (room <= 0 || key.length() == 0)
                    continue;
                android.graphics.Paint paint = new android.graphics.Paint(key.getPaint());
                float full = baseSize(key) * scale;
                paint.setTextSize(full);
                float width = paint.measureText(key.getText().toString());
                float size = width > room ? (float) Math.floor(full * room / width) : full;
                if (Math.abs(size - key.getTextSize()) < 0.5f)
                    continue;
                key.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
                changed = true;
            }
        }
        return changed;
    }

    /** A key's lettering at Search's size, before the keyboard is scaled to its room. */
    private float baseSize(TextView words) {
        Float base = baseSizes.get(words);
        if (base == null) {
            base = words.getTextSize();
            baseSizes.put(words, base);
        }
        return base;
    }

    /** R256: Search's key pitch (68 px at 1080p): a 60 px key and the 8 px gap beside it. */
    static final int PITCH_DP = 34;
    /** R256: Search's key height (64 px at 1080p). */
    static final int KEY_HEIGHT_DP = 32;
    static final int ROW_GAP_DP = 4;
    static final int KEY_GAP_DP = 2;
    private float scale = 1f;
    private final java.util.Map<TextView, Float> baseSizes = new java.util.HashMap<>();

    /**
     * R256 (owner, 19 Dec; RULES §15): one keyboard everywhere, only its size changes, as one piece. The keys take
     * their width from the room given; their height, gaps and lettering keep Search's ratios.
     */
    private void scaleTo(int width) {
        if (width <= 0)
            return;
        float pitch = (width - getPaddingLeft() - getPaddingRight()) / (float) ROWS[0].length();
        float next = pitch / (PITCH_DP * getResources().getDisplayMetrics().density);
        if (Math.abs(next - scale) < 0.01f)
            return;
        scale = next;
        for (int i = 0; i < getChildCount(); i++) {
            View row = getChildAt(i);
            if (!(row instanceof LinearLayout))
                continue;
            LayoutParams line = (LayoutParams) row.getLayoutParams();
            line.height = scaled(KEY_HEIGHT_DP);
            line.topMargin = scaled(ROW_GAP_DP);
            for (int k = 0; k < ((LinearLayout) row).getChildCount(); k++) {
                View key = ((LinearLayout) row).getChildAt(k);
                LayoutParams size = (LayoutParams) key.getLayoutParams();
                size.leftMargin = scaled(KEY_GAP_DP);
                size.rightMargin = scaled(KEY_GAP_DP);
                if (key instanceof TextView) {
                    TextView words = (TextView) key;
                    words.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, baseSize(words) * scale);
                }
            }
        }
    }

    private int scaled(int dp) {
        return Math.max(1, Math.round(dp * scale * getResources().getDisplayMetrics().density));
    }

    /** The keys' scale against Search's (tests). */
    float keyScale() {
        return scale;
    }

    /** True when a visible view sits straight above the keyboard in a column (the text box it types into). */
    private boolean sitsUnderSomething() {
        if (!(getParent() instanceof LinearLayout))
            return false;
        LinearLayout column = (LinearLayout) getParent();
        if (column.getOrientation() != VERTICAL)
            return false;
        for (int i = column.indexOfChild(this) - 1; i >= 0; i--)
            if (column.getChildAt(i).getVisibility() != GONE)
                return true;
        return false;
    }

    /** The outline round the keys only: from the top of the keyboard to just under the bottom row. */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int bottomEdge = bottomLine.getBottom() + dp(OUTLINE_PAD_DP);
        outline.setBounds(0, 0, getWidth(), Math.min(getHeight(), bottomEdge));
        outline.draw(canvas);
    }

    /** The outline's bottom edge, in the keyboard's own pixels (tests). */
    int outlineBottom() {
        return Math.min(getHeight(), bottomLine.getBottom() + dp(OUTLINE_PAD_DP));
    }

    // ---- host API -------------------------------------------------------------------------------------------

    /**
     * {@code select}: the host's "finished typing" (keep the text, go back to the box or accept the value);
     * {@code dismiss}: leave without it, for hosts that offer that elsewhere. R211: the keyboard has no keys for
     * either; Back on the keyboard runs {@code select} (or {@link #setBack}), so the text is always kept.
     */
    public void setActions(Runnable select, Runnable dismiss) {
        confirm = select;
        cancel = dismiss;
    }

    /** R211: Back on the keyboard runs this instead of the host's "finished typing"; the text stays as typed. */
    public void setBack(Runnable closeKeepingText) {
        back = closeKeepingText;
    }

    /**
     * Search keeps the keyboard up while browsing, so Back there belongs to the page (owner keyboard rule). R211:
     * there is no Done · Cancel row anywhere; {@code false} also leaves Back to the page.
     */
    public void setDoneRowVisible(boolean visible) {
        closesOnBack = visible;
    }

    /** R211: Back on a key closes the keyboard and keeps what was typed. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && closesOnBack && (back != null || confirm != null)) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled())
                closeKeepingText();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    /** R211: what Back does on the keyboard; public for hosts and tests. */
    public void closeKeepingText() {
        if (back != null)
            back.run();
        else if (confirm != null)
            confirm.run();
    }

    /** R256: the page's own listening (Search's "Listening…" in the box); null keeps the keyboard's own. */
    public void setVoice(Runnable listen) {
        voice = listen != null ? listen : () -> KeyboardVoice.listen(input);
    }

    public boolean capsLocked() {
        return caps;
    }

    public boolean symbolsShown() {
        return symbolPage;
    }

    public void setLeaveDown(Runnable action) {
        leaveDown = action;
    }

    /**
     * R256 (owner, 19 Dec: the Customise keys were darker than Search's and barely showed): one keyboard, one look.
     * Kept so hosts need no change; the keys keep the look every keyboard has.
     */
    public void useMenuFoundation() {
    }

    public boolean focusLastKey() {
        if (lastKey.getVisibility() != VISIBLE || !isShownInPage(lastKey))
            lastKey = letters.get(0).get(4);
        return lastKey.requestFocus();
    }

    public boolean atTop() {
        return digits.contains(findFocus());
    }

    public String focusedKey() {
        return String.valueOf(lastKey.getTag()).replace("semantic:keyboard:", "");
    }

    public void restoreKey(String label) {
        for (List<TextView> row : rows())
            for (TextView key : row)
                if (key.getText().toString().equals(label) ||
                    String.valueOf(key.getTag()).equals("semantic:keyboard:" + label)) {
                    lastKey = key;
                    return;
                }
    }

    // ---- pages and case -------------------------------------------------------------------------------------

    private void toggleCaps() {
        caps = !caps;
        applyCase();
    }

    private void applyCase() {
        for (List<TextView> row : letters)
            for (TextView key : row) {
                String value = value(key);
                if (value.length() == 1 && Character.isLetter(value.charAt(0)))
                    key.setText(caps ? value : value.toLowerCase(Locale.ROOT));
            }
        shiftKey.setSelected(caps);
        shiftKey.setContentDescription("Shift " + (caps ? "On" : "Off"));
    }

    private void showSymbols(boolean show) {
        symbolPage = show;
        for (LinearLayout row : letterRows)
            row.setVisibility(show ? GONE : VISIBLE);
        for (LinearLayout row : symbolRows)
            row.setVisibility(show ? VISIBLE : GONE);
        pageKey.setText(show ? "ABC" : "#+=");
        pageKey.setContentDescription(show ? "Letters" : "Symbols");
        pageKey.requestFocus();
    }

    /** The rows on the current page, top to bottom, as the remote moves through them. */
    private List<List<TextView>> rows() {
        List<List<TextView>> rows = new ArrayList<>();
        rows.add(digits);
        rows.addAll(symbolPage ? symbols : letters);
        List<TextView> shownBottom = new ArrayList<>();
        for (TextView key : bottom)
            if (key.getVisibility() == VISIBLE)
                shownBottom.add(key);
        rows.add(shownBottom);
        return rows;
    }

    private boolean isShownInPage(TextView key) {
        for (List<TextView> row : rows())
            if (row.contains(key))
                return true;
        return false;
    }

    // ---- keys -----------------------------------------------------------------------------------------------

    private LinearLayout line() {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LayoutParams lp = new LayoutParams(-1, dp(32));
        lp.topMargin = dp(4);
        addView(row, lp);
        return row;
    }

    private TextView character(LinearLayout row, String label) {
        TextView key = key(label, label, 1f, () -> replace(input, typed(label)));
        row.addView(key, key.getLayoutParams());
        return key;
    }

    private TextView action(LinearLayout row, String tag, String label, float weight, Runnable run) {
        TextView key = key(tag, label, weight, run);
        key.setTextSize(12);
        key.setCompoundDrawablePadding(dp(4));
        row.addView(key, key.getLayoutParams());
        return key;
    }

    private String typed(String label) {
        boolean letter = label.length() == 1 && Character.isLetter(label.charAt(0));
        return letter && !caps ? label.toLowerCase(Locale.ROOT) : label;
    }

    private static String value(TextView key) {
        return String.valueOf(key.getTag()).substring("semantic:keyboard:".length());
    }

    private TextView key(String tag, String label, float weight, Runnable run) {
        TextView key = new KeyboardKey(getContext(), input);
        key.setText(label);
        key.setTag("semantic:keyboard:" + tag);
        key.setTextColor(Color.WHITE);
        key.setTextSize(15);
        key.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        key.setGravity(Gravity.CENTER);
        key.setFocusable(true);
        key.setFocusableInTouchMode(true);
        key.setId(View.generateViewId());
        key.setPadding(dp(4), 0, dp(4), 0);
        SupernovaStyle.applyButton(key, SupernovaStyle.Surface.PANEL);
        key.setOnClickListener(v -> run.run());
        key.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                lastKey = (TextView)v;
                offerTextSession(v);
            }
        });
        key.setOnKeyListener((v, code, event) -> move((TextView)v, code, event));
        LayoutParams size = new LayoutParams(0, -1, weight);
        size.leftMargin = dp(2);
        size.rightMargin = dp(2);
        key.setLayoutParams(size);
        return key;
    }

    /**
     * The phone app sees a live text session on the box while a key is focused (no Phone key, RULES §15); Android's
     * own keyboard is kept hidden so only Supernova's keys show.
     */
    private void offerTextSession(View key) {
        android.view.inputmethod.InputMethodManager keyboards =
            getContext().getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (keyboards == null)
            return;
        if (getContext() instanceof android.app.Activity)
            ((android.app.Activity) getContext()).getWindow().setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        keyboards.restartInput(key);
        keyboards.hideSoftInputFromWindow(key.getWindowToken(), 0);
    }

    private boolean move(TextView key, int code, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
            return false;
        List<List<TextView>> rows = rows();
        int r = -1;
        for (int i = 0; i < rows.size(); i++)
            if (rows.get(i).contains(key))
                r = i;
        if (r < 0)
            return false;
        List<TextView> row = rows.get(r);
        int col = row.indexOf(key);
        if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (col > 0)
                row.get(col - 1).requestFocus();
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (col + 1 < row.size())
                row.get(col + 1).requestFocus();
            else if (leaveRight != null)
                leaveRight.run();
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN) {
            int target = r + (code == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
            if (target < 0) {
                // R237 (owner, 18 Dec: Up from the number row landed on the form's first row): Up from the top row
                // goes to the row being typed into, the same as Back, never to another row. Search, where the
                // keyboard stays up and Back belongs to the page, still hands Up to the page.
                if (closesOnBack && (back != null || confirm != null)) {
                    closeKeepingText();
                    return true;
                }
                return false;
            }
            if (target >= rows.size()) {
                if (leaveDown != null)
                    leaveDown.run();
                return true;
            }
            nearest(rows.get(target), key).requestFocus();
            return true;
        }
        return false;
    }

    private TextView nearest(List<TextView> row, View source) {
        float centre = source.getLeft() + source.getWidth() / 2f + ((View)source.getParent()).getLeft();
        TextView result = row.get(0);
        float distance = Float.MAX_VALUE;
        for (TextView candidate : row) {
            float x = candidate.getLeft() + candidate.getWidth() / 2f + ((View)candidate.getParent()).getLeft();
            if (Math.abs(x - centre) < distance) {
                result = candidate;
                distance = Math.abs(x - centre);
            }
        }
        return result;
    }

    private void delete() {
        int start = selection(input);
        int end = Math.max(start, input.getSelectionEnd());
        if (start != end)
            input.getText().delete(start, end);
        else if (start > 0)
            input.getText().delete(input.getText().toString().offsetByCodePoints(start, -1), start);
    }

    private static int selection(EditText input) {
        return input.getSelectionStart() < 0 ? input.length() : input.getSelectionStart();
    }

    private static void replace(EditText input, String value) {
        int start = selection(input);
        int end = Math.max(start, input.getSelectionEnd());
        input.getText().replace(start, end, value);
        input.setSelection(Math.min(input.length(), start + value.length()));
    }

    private int dp(int n) {
        return PreviewDialog.dp(getContext(), n);
    }
}
