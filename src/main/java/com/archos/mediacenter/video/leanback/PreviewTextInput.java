package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.text.InputFilter;
import android.text.method.PasswordTransformationMethod;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.util.function.Consumer;
import java.util.function.Function;

/** Small remote-operated keyboard; hardware keyboard editing remains available. */
public final class PreviewTextInput {
    public static void show(Context c, String title, String previous, int limit, Consumer<String> accept) {
        showValidated(c, title, previous, limit, value -> value.isEmpty() ? "Enter a name" : null, accept);
    }

    public static void showFoundation(Context c, String title, String previous, int limit, Consumer<String> accept) {
        showInput(c, title, previous, limit, value -> value.isEmpty() ? "Enter a name" : null, accept, false, true);
    }

    public static void showValidated(Context c, String title, String previous, int limit,
                                     Function<String, String> validate, Consumer<String> accept) {
        showInput(c, title, previous, limit, validate, accept, false);
    }

    public static void showSecret(Context c, String title, String previous, Consumer<String> accept) {
        showInput(c, title, previous, 512, value -> null, accept, true);
    }

    private static void showInput(Context c, String title, String previous, int limit,
                                  Function<String, String> validate, Consumer<String> accept,
                                  boolean secret) {
        showInput(c, title, previous, limit, validate, accept, secret, false);
    }

    private static void showInput(Context c, String title, String previous, int limit,
                                  Function<String, String> validate, Consumer<String> accept,
                                  boolean secret, boolean foundation) {
        Dialog d = PreviewDialog.create(c);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = foundation ? new MenuFoundation.WindowPanel(c) : new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        if (secret)
            Diagnostics.semantic(panel, "private.credential");
        panel.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
        // R80 (owner, 11 Dec): the keyboard's panel has §11's outline and shadow, like every other panel.
        panel.setBackground(foundation ? SupernovaStyle.glass(c) : PreviewDialog.dialogSurface(c));
        TextView heading = new TextView(c);
        heading.setText(title.equalsIgnoreCase("Page name") ? "Page Name" : title);
        heading.setGravity(Gravity.CENTER);
        heading.setTextColor(-1);
        heading.setTextSize(20);
        panel.addView(heading);
        EditText input = new KeyboardInput(c);
        input.setSingleLine(true);
        input.setShowSoftInputOnFocus(false);
        input.setText(previous);
        if (secret) {
            input.setTransformationMethod(PasswordTransformationMethod.getInstance());
            Diagnostics.semantic(input, "private.credential");
        }
        input.setTextSize(16);
        SupernovaStyle.applyButton(input, SupernovaStyle.Surface.STANDARD);
        input.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        if (title.equalsIgnoreCase("Row Name")) {
            input.setHint("Enter a name for your row…");
            input.setHintTextColor(0xff8197a8);
        }
        if (title.equalsIgnoreCase("Page name")) {
            input.setHint("Name your library page");
            input.setHintTextColor(0xff8197a8);
        }
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        if (secret) {
            panel.addView(withEye(c, input), new LinearLayout.LayoutParams(-1, KeyboardInput.compactHeight(c)));
        } else {
            panel.addView(input, new LinearLayout.LayoutParams(-1, KeyboardInput.compactHeight(c)));
        }
        input.setSelection(input.length());
        PreviewKeyboard keyboard = new PreviewKeyboard(c, input, null);
        panel.addView(keyboard);
        if (foundation)
            keyboard.useMenuFoundation();
        keyboard.setActions(() -> {
            String value = secret ? input.getText().toString() : input.getText().toString().trim();
            String error = validate.apply(value);
            if (error != null) {
                input.setError(error);
                return;
            }
            d.dismiss();
            accept.accept(value);
        }, d::dismiss);
        // The denser keyboard variant may use more width; oversized text scrolls safely.
        int width = Math.min(dp(c, 560), TvLayout.safeWidth(c));
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        ScrollView viewport = new ScrollView(c);
        viewport.setFillViewport(true);
        viewport.addView(panel);
        d.setContentView(viewport);
        d.show();
        d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        d.getWindow().setDimAmount(.35f);
        d.getWindow().setLayout(width, Math.min(panel.getMeasuredHeight(), Math.round(TvLayout.safeHeight(c) * .9f)));
        d.setOnKeyListener((dialog, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN ||
                event.getUnicodeChar() == 0 && code != KeyEvent.KEYCODE_DEL && code != KeyEvent.KEYCODE_FORWARD_DEL)
                return false;
            return input.onKeyDown(code, event);
        });
        keyboard.focusLastKey();
    }

    /**
     * The shared keyboard in its own panel beside a list (RULES §9): every change filters the list at once; Done or
     * Back closes the panel and leaves the list as filtered.
     *
     * @param rightEdge the screen x the panel ends at (the list's left edge less a gap)
     */
    public static Dialog showLive(Context c, String prompt, String previous, int rightEdge,
                                  Consumer<String> changed) {
        return showLive(c, prompt, previous, rightEdge, changed, false);
    }

    /**
     * @param typedInRow R248 (owner, 18 Dec): the row being named is the text box; the keyboard opens alone, with no
     *                   second box repeating the row (the box stays as the keys' buffer, hidden).
     */
    private static Dialog showLive(Context c, String prompt, String previous, int rightEdge,
                                   Consumer<String> changed, boolean typedInRow) {
        Dialog d = PreviewDialog.create(c);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new MenuFoundation.WindowPanel(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
        panel.setBackground(SupernovaStyle.glass(c)); // R80: §11's outline and shadow
        EditText input = new KeyboardInput(c);
        input.setSingleLine(true);
        input.setShowSoftInputOnFocus(false);
        input.setHint(prompt);
        input.setHintTextColor(0xff8197a8);
        input.setText(previous);
        input.setTextSize(16);
        SupernovaStyle.applyButton(input, SupernovaStyle.Surface.STANDARD);
        input.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        panel.addView(input, new LinearLayout.LayoutParams(-1, KeyboardInput.compactHeight(c)));
        if (typedInRow) {
            input.setVisibility(View.GONE);
            panel.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        }
        input.setSelection(input.length());
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                changed.accept(text.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable text) {
            }
        });
        PreviewKeyboard keyboard = new PreviewKeyboard(c, input, d::dismiss);
        panel.addView(keyboard);
        keyboard.useMenuFoundation();
        keyboard.setDoneRowVisible(false);
        int width = Math.min(dp(c, 480), Math.max(dp(c, 320), rightEdge - dp(c, 14)));
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        d.setContentView(panel);
        d.show();
        Window window = d.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        window.setDimAmount(0f);
        WindowManager.LayoutParams params = window.getAttributes();
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = Math.max(dp(c, 14), rightEdge - width);
        params.y = Math.round(c.getResources().getDisplayMetrics().heightPixels * 56f / 540f);
        window.setAttributes(params);
        window.setLayout(width, panel.getMeasuredHeight());
        d.setOnKeyListener((dialog, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN ||
                event.getUnicodeChar() == 0 && code != KeyEvent.KEYCODE_DEL && code != KeyEvent.KEYCODE_FORWARD_DEL)
                return false;
            return input.onKeyDown(code, event);
        });
        keyboard.focusLastKey();
        return d;
    }

    /**
     * R90 (owner, 11 Dec; `library-filters-0158-25/tv/02`, picture 3): the one keyboard over a side panel, starting
     * just below the row it edits, the panel's width, so the row stays in view. Done returns to the row.
     */
    public static Dialog showLiveOver(Context c, String prompt, String previous, View row,
                                      Consumer<String> changed) {
        return showLiveOver(c, prompt, previous, row, row.getRootView(), changed);
    }

    /** {@code sidePanel}: what the keyboard is as wide as; one column of a window that has two. */
    static Dialog showLiveOver(Context c, String prompt, String previous, View row, View sidePanel,
                               Consumer<String> changed) {
        int[] panelAt = new int[2];
        sidePanel.getLocationOnScreen(panelAt);
        int[] rowAt = new int[2];
        row.getLocationOnScreen(rowAt);
        ViewGroup.LayoutParams window = sidePanel.getLayoutParams();
        int panelWidth = window != null && window.width > 0 ? window.width : sidePanel.getWidth();
        int width = Math.max(dp(c, 320), panelWidth);
        Dialog d = showLive(c, prompt, previous, panelAt[0] + width, changed, true);
        Window keyboardWindow = d.getWindow();
        if (keyboardWindow == null)
            return d;
        View panel = ((ViewGroup) keyboardWindow.getDecorView().findViewById(android.R.id.content)).getChildAt(0);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        WindowManager.LayoutParams params = keyboardWindow.getAttributes();
        params.x = panelAt[0];
        params.y = rowAt[1] + row.getHeight() + dp(c, 4);
        keyboardWindow.setAttributes(params);
        keyboardWindow.setLayout(width, panel.getMeasuredHeight());
        return d;
    }

    /** A password box with the show/hide eye beside it, so a pasted password can be checked (owner, 14 Nov 2026). */
    private static View withEye(Context c, EditText input) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
        TextView eye = new TextView(c);
        eye.setGravity(Gravity.CENTER);
        eye.setFocusable(true);
        eye.setBackground(PreviewDialog.focus(c));
        Diagnostics.semantic(eye, "keyboard.password.eye");
        showPassword(eye, input, false);
        eye.setOnClickListener(v -> showPassword(eye, input, input.getTransformationMethod() != null));
        int size = KeyboardInput.compactHeight(c);
        LinearLayout.LayoutParams eyeSize = new LinearLayout.LayoutParams(size, size);
        eyeSize.leftMargin = dp(c, 8);
        row.addView(eye, eyeSize);
        return row;
    }

    private static void showPassword(TextView eye, EditText input, boolean shown) {
        int caret = input.getSelectionEnd();
        input.setTransformationMethod(shown ? null : PasswordTransformationMethod.getInstance());
        input.setSelection(Math.max(0, Math.min(caret, input.length())));
        PreviewIcon.apply(eye, shown ? "eye-off" : "eye", 18);
        eye.setContentDescription(shown ? "Hide password" : "Show password");
    }

    private static int dp(Context c, int n) {
        return PreviewDialog.dp(c, n);
    }

    private static TextView button(Context c, String label, Runnable action) {
        TextView v = new TextView(c);
        v.setText(label);
        v.setTextColor(-1);
        v.setTextSize(14);
        v.setGravity(Gravity.CENTER);
        v.setFocusable(true);
        v.setBackground(PreviewDialog.focus(c));
        v.setOnClickListener(w -> action.run());
        return v;
    }
}
