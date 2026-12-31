package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.KeyboardInput;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewKeyboard;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.utils.OpenSubtitlesApiHelper;
import com.archos.mediacenter.video.utils.OpenSubtitlesCredentialsDialog;
import com.archos.medialib.SealedText;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Subtitles › OpenSubtitles (SETTINGS.md round 2; mock-ups `settings-v3/tv/05b`, `05c`).
 *
 * <p>Signed out, OK on the row opens this sign-in page straight away (no panel first): the breadcrumb, one line,
 * Username and Password (with the eye) and Sign in on the left, the one shared keyboard beside them on the right, then
 * the QR code to make a free account. Signed in, OK on the row opens {@link #showAccount}: the account, downloads left
 * today, when the next ones come, Change account and Sign out. The password never reaches backups or diagnostics.
 */
public final class InlineOpenSubtitles {
    /** The row in Subtitles › Downloading. Not stored: it only opens the page or the panel. */
    static final String KEY = "supernova_opensubtitles_account";
    static final String SIGN_UP = "https://www.opensubtitles.com/en/users/sign_up";
    public static final String CREDENTIALS = "opensubtitles_credentials";
    private final Context context;
    private final LinearLayout target;
    private final TextView information;
    private String username;
    private String password;
    private int generation;
    private Future<?> work;
    private Runnable signedIn;
    private EditText userBox;
    private EditText passwordBox;
    private PreviewKeyboard userKeys;
    private PreviewKeyboard passwordKeys;
    private View userRow;
    private View passwordRow;
    private boolean typingPassword;
    private String before = "";
    private static final ExecutorService IO =
        new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2), r -> {
            Thread t = new Thread(r, "SupernovaSubtitleLogin");
            t.setDaemon(true);
            return t;
        }, new ThreadPoolExecutor.DiscardOldestPolicy());

    InlineOpenSubtitles(Context c, LinearLayout target, TextView information) {
        context = c;
        this.target = target;
        this.information = information;
        SharedPreferences prefs = c.getSharedPreferences(CREDENTIALS, 0);
        username = prefs.getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "");
        password = "";
        target.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                generation++;
                if (work != null)
                    work.cancel(true);
            }
        });
        render();
    }

    /** What runs once the account is accepted (the workspace goes back to Subtitles and shows the account). */
    void onSignedIn(Runnable action) {
        signedIn = action;
    }

    /** Whether an account is saved and was accepted. */
    static boolean signedIn(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(CREDENTIALS, 0);
        return !prefs.getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "").isEmpty()
            && !prefs.getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD, "").isEmpty();
    }

    /** The account name, or "" when signed out. */
    public static String account(Context context) {
        if (!signedIn(context))
            return "";
        return context.getSharedPreferences(CREDENTIALS, 0)
            .getString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "");
    }

    /** `05c`: "17 of 20", or "Unknown" before the first download says. Pure. */
    static String downloadsLeft(int remaining, int allowed) {
        if (remaining < 0 || allowed <= 0)
            return "Unknown";
        return Math.min(remaining, allowed) + " of " + allowed;
    }

    /** `05c`: "Next 20 from", or "More from" when the daily number is not known yet. Pure. */
    static String nextLabel(int allowed) {
        return allowed > 0 ? "Next " + allowed + " from" : "More from";
    }

    /**
     * `05c`: when the next downloads come, in local time: "Today 18:00", "Tomorrow 01:00", else "12 Dec 01:00";
     * "Unknown" when OpenSubtitles has not said. Pure.
     */
    static String nextFrom(String resetUtc, long now, TimeZone zone) {
        if (resetUtc == null || resetUtc.isEmpty())
            return "Unknown";
        Date reset = parse(resetUtc);
        if (reset == null)
            return "Unknown";
        Calendar today = Calendar.getInstance(zone, Locale.UK);
        today.setTimeInMillis(now);
        Calendar then = Calendar.getInstance(zone, Locale.UK);
        then.setTime(reset);
        SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.UK);
        clock.setTimeZone(zone);
        String time = clock.format(reset);
        int days = dayNumber(then) - dayNumber(today);
        if (days <= 0)
            return "Today " + time;
        if (days == 1)
            return "Tomorrow " + time;
        SimpleDateFormat date = new SimpleDateFormat("d MMM", Locale.UK);
        date.setTimeZone(zone);
        return date.format(reset) + " " + time;
    }

    private static int dayNumber(Calendar day) {
        return day.get(Calendar.YEAR) * 400 + day.get(Calendar.DAY_OF_YEAR);
    }

    private static Date parse(String utc) {
        String[] shapes = {"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'"};
        for (String shape : shapes) {
            SimpleDateFormat format = new SimpleDateFormat(shape, Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            try {
                return format.parse(utc);
            } catch (ParseException notThisShape) {
                /* Try the next shape. */
            }
        }
        return null;
    }

    // ---- 05b: the sign-in page ---------------------------------------------------------------------------------

    void render() {
        target.removeAllViews();
        target.addView(breadcrumb(), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout columns = new LinearLayout(context);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = new LinearLayout(context);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams leftSize = new LinearLayout.LayoutParams(0, -2, 1);
        leftSize.rightMargin = dp(32);
        columns.addView(left, leftSize);
        LinearLayout right = new LinearLayout(context);
        right.setOrientation(LinearLayout.VERTICAL);
        columns.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams columnsAt = new LinearLayout.LayoutParams(-1, -2);
        columnsAt.topMargin = dp(18);
        target.addView(columns, columnsAt);
        TextView line = text("A free account downloads 20 subtitles a day.", 13, SupernovaStyle.TEXT_SECONDARY);
        line.setPadding(dp(12), 0, 0, dp(10));
        left.addView(line);
        userBox = box(username, false);
        passwordBox = box(password, true);
        userRow = field("Username", "people", userBox, "credential.username", false);
        passwordRow = field("Password", "key", passwordBox, "credential.password", true);
        left.addView(userRow, new LinearLayout.LayoutParams(-1, dp(44)));
        left.addView(passwordRow, new LinearLayout.LayoutParams(-1, dp(44)));
        TextView signIn = text("Sign in", 13, Color.WHITE);
        signIn.setTag("credential.save");
        signIn.setFocusable(true);
        signIn.setFocusableInTouchMode(true);
        signIn.setGravity(Gravity.CENTER_VERTICAL);
        signIn.setPadding(dp(12), dp(8), dp(14), dp(8));
        PreviewIcon.apply(signIn, "people", 14);
        SupernovaStyle.applyButton(signIn, SupernovaStyle.Surface.STANDARD);
        signIn.setOnClickListener(v -> save());
        LinearLayout.LayoutParams signInAt = new LinearLayout.LayoutParams(-2, -2);
        signInAt.topMargin = dp(24);
        signInAt.leftMargin = dp(12);
        left.addView(signIn, signInAt);
        if (information.getParent() == null) {
            information.setTag("credential.information");
            information.setPadding(dp(12), dp(8), 0, 0);
            left.addView(information, new LinearLayout.LayoutParams(-1, -2));
        }
        information.setText("");
        left.addView(signUp(), new LinearLayout.LayoutParams(-1, -2));
        FrameLayout keys = new FrameLayout(context);
        keys.setTag("credential.keyboard");
        userKeys = keyboard(userBox, false);
        passwordKeys = keyboard(passwordBox, true);
        keys.addView(userKeys, new FrameLayout.LayoutParams(-1, -2));
        keys.addView(passwordKeys, new FrameLayout.LayoutParams(-1, -2));
        right.addView(keys, new LinearLayout.LayoutParams(-1, -2));
        TextView help = help();
        help.setPadding(0, dp(18), 0, 0);
        right.addView(help, new LinearLayout.LayoutParams(-1, -2));
        type(false, false);
    }

    /** "Subtitles › OpenSubtitles › Sign in": where this page sits, the last step bright. */
    private TextView breadcrumb() {
        SpannableStringBuilder words = new SpannableStringBuilder("Subtitles › OpenSubtitles › ");
        words.setSpan(new ForegroundColorSpan(SupernovaStyle.TEXT_SECONDARY), 0, words.length(),
                      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int start = words.length();
        words.append("Sign in");
        words.setSpan(new StyleSpan(Typeface.BOLD), start, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView crumb = text("", 16, Color.WHITE);
        crumb.setText(words);
        crumb.setTag("credential.breadcrumb");
        crumb.setPadding(0, dp(4), 0, 0);
        return crumb;
    }

    private TextView help() {
        SpannableStringBuilder words = new SpannableStringBuilder("OpenSubtitles:");
        words.setSpan(new StyleSpan(Typeface.BOLD), 0, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.setSpan(new ForegroundColorSpan(Color.WHITE), 0, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.append(" the username and password of your account.\nBack leaves without signing in.");
        TextView help = text("", 12, SupernovaStyle.TEXT_SECONDARY);
        help.setText(words);
        help.setLineSpacing(dp(4), 1f);
        help.setTag("credential.help");
        return help;
    }

    /** The QR code and "No account yet?" (`05b`). */
    private View signUp() {
        LinearLayout account = new LinearLayout(context);
        account.setTag("credential.signup");
        account.setGravity(Gravity.CENTER_VERTICAL);
        account.setPadding(dp(12), dp(28), 0, 0);
        ImageView code = new ImageView(context);
        code.setImageBitmap(qr(SIGN_UP));
        code.setContentDescription("QR code to make a free OpenSubtitles account");
        code.setBackground(rounded(Color.WHITE, 0, 0));
        code.setPadding(dp(4), dp(4), dp(4), dp(4));
        int size = dp(86);
        account.addView(code, new LinearLayout.LayoutParams(size, size));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(14), 0, 0, 0);
        TextView title = text("No account yet?", 12, Color.WHITE);
        title.setTypeface(SupernovaStyle.LABEL);
        words.addView(title);
        TextView line = text("Scan to make a free one at opensubtitles.com,\nthen sign in here.", 12,
                             SupernovaStyle.TEXT_SECONDARY);
        line.setLineSpacing(dp(3), 1f);
        line.setPadding(0, dp(4), 0, 0);
        words.addView(line);
        account.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        return account;
    }

    private EditText box(String value, boolean secret) {
        KeyboardInput input = new KeyboardInput(context);
        input.setText(value);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14);
        input.setBackground(null);
        input.setFocusable(false);
        input.setPadding(0, 0, 0, 0);
        if (secret) {
            input.setTransformationMethod(PasswordTransformationMethod.getInstance());
            Diagnostics.semantic(input, "private.credential");
        }
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (secret)
                    password = s.toString();
                else
                    username = s.toString().trim();
            }
        });
        return input;
    }

    /** A field row: its icon and name, then the box; the box being typed into has a white outline. */
    private View field(String name, String icon, EditText input, String tag, boolean secret) {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setPadding(dp(12), 0, dp(10), 0);
        TextView label = text(name, 14, SupernovaStyle.TEXT_SECONDARY);
        PreviewIcon.apply(label, icon, 14);
        label.setTag(tag + ".label");
        row.addView(label, new LinearLayout.LayoutParams(dp(128), -2));
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        if (secret) {
            TextView eye = text("", 12, Color.WHITE);
            eye.setTag("credential.reveal");
            eye.setFocusable(true);
            eye.setFocusableInTouchMode(true);
            eye.setGravity(Gravity.CENTER);
            eye.setBackground(PreviewDialog.focus(context));
            reveal(eye, false);
            eye.setOnClickListener(v -> reveal(eye, input.getTransformationMethod() != null));
            row.addView(eye, new LinearLayout.LayoutParams(dp(32), dp(32)));
        }
        row.setOnClickListener(v -> type(secret, true));
        row.setOnFocusChangeListener((v, focused) -> paint());
        return row;
    }

    private void reveal(TextView eye, boolean shown) {
        passwordBox.setTransformationMethod(shown ? null : PasswordTransformationMethod.getInstance());
        PreviewIcon.apply(eye, shown ? "eye-off" : "eye", 16);
        eye.setCompoundDrawablePadding(0);
        eye.setContentDescription(shown ? "Hide password" : "Show password");
    }

    private PreviewKeyboard keyboard(EditText input, boolean secret) {
        PreviewKeyboard keys = new PreviewKeyboard(context, input, null);
        keys.setTag(secret ? "credential.keyboard.password" : "credential.keyboard.username");
        keys.useMenuFoundation();
        keys.setActions(() -> done(secret), () -> cancel(secret));
        // R211 (owner, 17 Dec): Back closes the keyboard and keeps what was typed.
        keys.setBack(() -> focus(secret ? "credential.password" : "credential.username"));
        return keys;
    }

    /** Which box the keyboard types into; {@code toKeys} also moves the focus onto the keyboard. */
    private void type(boolean secret, boolean toKeys) {
        typingPassword = secret;
        before = (secret ? passwordBox : userBox).getText().toString();
        userKeys.setVisibility(secret ? View.GONE : View.VISIBLE);
        passwordKeys.setVisibility(secret ? View.VISIBLE : View.GONE);
        paint();
        if (toKeys)
            target.post(() -> (secret ? passwordKeys : userKeys).focusLastKey());
    }

    /** Done: from Username to Password, from Password to Sign in. */
    private void done(boolean secret) {
        if (!secret) {
            type(true, true);
            return;
        }
        focus("credential.save");
    }

    /** Cancel: the box goes back to what it held and the focus returns to its row. */
    private void cancel(boolean secret) {
        (secret ? passwordBox : userBox).setText(before);
        focus(secret ? "credential.password" : "credential.username");
    }

    /** The box being typed into is outlined white (`05b`); the focused row is filled white. */
    private void paint() {
        paint(userRow, userBox, !typingPassword);
        paint(passwordRow, passwordBox, typingPassword);
    }

    private void paint(View row, EditText input, boolean typing) {
        if (row == null)
            return;
        boolean focused = row.hasFocus();
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        if (focused)
            row.setBackground(rounded(SupernovaStyle.FOCUS_FILL, 0, 0));
        else if (typing)
            row.setBackground(rounded(0, 0xB3FFFFFF, dp(1)));
        else
            row.setBackground(rounded(0, 0, 0));
        input.setTextColor(ink);
        TextView label = row.findViewWithTag(row.getTag() + ".label");
        if (label != null) {
            label.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT_SECONDARY);
            SupernovaStyle.inkIcons(label, focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT_SECONDARY);
        }
    }

    private GradientDrawable rounded(int fill, int edge, int width) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_RADIUS_DP));
        if (width > 0)
            shape.setStroke(width, edge);
        return shape;
    }

    /** Back on the page: the keyboard keeps its keys; the rest goes back to Subtitles. */
    boolean handleLeft() {
        View focused = target.findFocus();
        if (focused == null)
            return false;
        View keys = target.findViewWithTag("credential.keyboard");
        for (View at = focused; at != null && at != target; at = (View)at.getParent())
            if (at == keys)
                return true;
        return false;
    }

    /** Down from the tabs lands on Username. */
    boolean enter() {
        return focus("credential.username");
    }

    private boolean focus(String tag) {
        View view = target.findViewWithTag(tag);
        if (view == null)
            return false;
        target.post(view::requestFocus);
        return true;
    }

    private static android.graphics.Bitmap qr(String link) {
        try {
            com.google.zxing.common.BitMatrix matrix = new com.google.zxing.qrcode.QRCodeWriter().encode(
                link, com.google.zxing.BarcodeFormat.QR_CODE, 256, 256);
            android.graphics.Bitmap image =
                android.graphics.Bitmap.createBitmap(256, 256, android.graphics.Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 256; y++)
                for (int x = 0; x < 256; x++)
                    image.setPixel(x, y, matrix.get(x, y) ? 0xff000000 : 0xffffffff);
            return image;
        } catch (Exception unavailable) {
            return null;
        }
    }

    private void save() {
        if (username.isEmpty() || password.isEmpty()) {
            information.setText("Enter your username and password, then Sign in.");
            focus(username.isEmpty() ? "credential.username" : "credential.password");
            return;
        }
        int token = ++generation;
        String user = username;
        String secret = password;
        information.setText("Signing in…");
        if (work != null)
            work.cancel(true);
        work = IO.submit(() -> {
            boolean valid = false;
            try {
                valid = OpenSubtitlesApiHelper.login(context.getString(R.string.opensubtitles_api_key), user, secret);
            } catch (IOException failure) {
                /* Never retain exception bodies or credential-bearing URLs. */
            } catch (RuntimeException failure) {
                /* A failed sign-in never ends the app. */
            }
            final boolean accepted = valid;
            target.post(() -> {
                if (token != generation || !target.isAttachedToWindow())
                    return;
                if (accepted)
                    accept(user, secret);
                else
                    information.setText("Sign-in failed. Check the username, password and connection.");
            });
        });
    }

    /** Keeps the accepted account and hands back to the workspace. Package-private for tests. */
    void accept(String user, String secret) {
        context.getSharedPreferences(CREDENTIALS, 0)
            .edit()
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, user)
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD, SealedText.seal(secret))
            .apply();
        OpenSubtitlesApiHelper.persistStatus(context, OpenSubtitlesApiHelper.OS_STATUS_OK);
        if (signedIn != null)
            signedIn.run();
    }

    /** Forgets the account, its last figures with it, and ends the sign-in at OpenSubtitles as well (R354). */
    static void signOut(Context context) {
        context.getSharedPreferences(CREDENTIALS, 0).edit().clear().apply();
        IO.execute(OpenSubtitlesApiHelper::logout);
    }

    // ---- 05c: the account panel --------------------------------------------------------------------------------

    /**
     * The signed-in panel beside the OpenSubtitles row (`05c`): the account, "Signed in to OpenSubtitles", Downloads
     * left today, when the next ones come, then Change account (focused) and Sign out.
     */
    static Dialog showAccount(Context c, View anchor, Runnable changeAccount, Runnable signedOut) {
        Dialog dialog = PreviewDialog.create(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = accountPanel(c, dialog, changeAccount, signedOut);
        dialog.setContentView(panel);
        int width = dp(c, 350);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setDimAmount(0f);
            WindowManager.LayoutParams at = window.getAttributes();
            at.gravity = Gravity.TOP | Gravity.RIGHT;
            at.x = dp(c, 26);
            int[] where = new int[2];
            if (anchor != null)
                anchor.getLocationOnScreen(where);
            at.y = Math.max(dp(c, 20), where[1] + dp(c, 8));
            window.setAttributes(at);
            window.setLayout(width, panel.getMeasuredHeight());
        }
        View first = panel.findViewWithTag("opensubtitles.change");
        if (first != null)
            first.requestFocus();
        return dialog;
    }

    /** The panel's content on its own, for the page and its tests. */
    static LinearLayout accountPanel(Context c, Dialog owner, Runnable changeAccount, Runnable signedOut) {
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("opensubtitles.account");
        panel.setBackground(PreviewDialog.menuSurface(c));
        panel.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 16));
        TextView name = label(c, account(c), 16, Color.WHITE);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setTag("opensubtitles.name");
        panel.addView(name);
        TextView signed = label(c, "Signed in to OpenSubtitles", 12, SupernovaStyle.TEXT_SECONDARY);
        signed.setPadding(0, dp(c, 6), 0, dp(c, 12));
        panel.addView(signed);
        SharedPreferences status = c.getSharedPreferences(OpenSubtitlesApiHelper.OS_PREFS_NAME, 0);
        int remaining = status.getInt(OpenSubtitlesApiHelper.PREF_LAST_REMAINING_DOWNLOADS, -1);
        int allowed = status.getInt(OpenSubtitlesApiHelper.PREF_LAST_ALLOWED_DOWNLOADS, -1);
        String reset = status.getString(OpenSubtitlesApiHelper.PREF_LAST_RESET_TIME_UTC, "");
        panel.addView(pair(c, "Downloads left today", downloadsLeft(remaining, allowed), "opensubtitles.left", true));
        panel.addView(pair(c, nextLabel(allowed),
                           nextFrom(reset, System.currentTimeMillis(), TimeZone.getDefault()),
                           "opensubtitles.next", false));
        LinearLayout actions = new LinearLayout(c);
        actions.setPadding(0, dp(c, 16), 0, 0);
        TextView change = action(c, "Change account", "swap", "opensubtitles.change", () -> {
            if (owner != null)
                owner.dismiss();
            changeAccount.run();
        });
        actions.addView(change);
        TextView out = action(c, "Sign out", "sign out", "opensubtitles.signout", () -> {
            if (owner != null)
                owner.dismiss();
            signOut(c);
            signedOut.run();
        });
        LinearLayout.LayoutParams outAt = new LinearLayout.LayoutParams(-2, -2);
        outAt.leftMargin = dp(c, 10);
        actions.addView(out, outAt);
        panel.addView(actions);
        return panel;
    }

    /** A label and its value; a line between the two pairs only (RULES §5). */
    private static View pair(Context c, String name, String value, String tag, boolean lineBelow) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 10), 0, dp(c, 10));
        row.setTag(tag);
        row.addView(label(c, name, 13, SupernovaStyle.TEXT_SECONDARY), new LinearLayout.LayoutParams(0, -2, 1));
        TextView shown = label(c, value, 13, Color.WHITE);
        shown.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        shown.setTag(tag + ".value");
        row.addView(shown);
        if (!lineBelow)
            return row;
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(row);
        View line = new View(c);
        line.setBackgroundColor(0x24FFFFFF);
        box.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1) / 2)));
        return box;
    }

    private static TextView action(Context c, String name, String icon, String tag, Runnable run) {
        TextView button = label(c, name, 13, Color.WHITE);
        button.setTag(tag);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setPadding(dp(c, 12), dp(c, 6), dp(c, 14), dp(c, 6));
        PreviewIcon.apply(button, icon, 13);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        button.setOnClickListener(v -> run.run());
        return button;
    }

    private static TextView label(Context c, String value, int size, int colour) {
        TextView text = new TextView(c);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private TextView text(String value, int size, int colour) {
        return label(context, value, size, colour);
    }

    private int dp(int value) {
        return dp(context, value);
    }

    private static int dp(Context c, int value) {
        return SupernovaStyle.dp(c, value);
    }
}
