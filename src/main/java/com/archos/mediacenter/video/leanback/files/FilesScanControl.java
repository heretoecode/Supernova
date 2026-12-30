package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;

import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.scanning.ScanProgress;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * The right end of Files' tab row (F18; FILES.md): "Scan library", which scans every source, and what a scan is doing
 * (#324). It asks what the top bar's ring asks, as often, so the two never disagree. One view for the page's life, so
 * the remote on it stays there whatever it says.
 */
final class FilesScanControl extends androidx.appcompat.widget.AppCompatTextView
{
    private static final long CHECK_MS = 1000;

    private final FileRows rows;
    private final IntSupplier waiting;
    private final Consumer<Boolean> changed;
    private final Consumer<String> login;
    private Runnable scan = () -> { };
    private Runnable stop = () -> { };
    private boolean looking;
    /** R212: the source whose last scan was refused for its login, while the control says so; else null. */
    private String loginNeeded;
    private final Runnable check = new Runnable()
    {
        @Override
        public void run()
        {
            look();
            postDelayed(this, CHECK_MS);
        }
    };

    FilesScanControl(Context context, FileRows rows, IntSupplier waiting, Consumer<Boolean> changed,
                     Consumer<String> login)
    {
        super(context);
        this.rows = rows;
        this.waiting = waiting;
        this.changed = changed;
        this.login = login;
        // R210 (owner, 17 Dec): in the tab words' size and weight, so the tab row reads as one row.
        setTextSize(PageTabs.TEXT_SP);
        setTextColor(Color.WHITE);
        setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        setIncludeFontPadding(false);
        setSingleLine(true);
        // After setSingleLine, which would put back a one-line maximum height.
        setHeight(PageTabs.boxHeight(context));
        setEllipsize(TextUtils.TruncateAt.MIDDLE);
        PreviewIcon.apply(this, "scan", PageTabs.ICON);
        // R33 (owner, 10 Dec; FILES.md): the icon is pinned at the right margin and the words grow leftwards from it.
        Drawable icon = getCompoundDrawables()[0];
        setCompoundDrawables(null, null, icon, null);
        setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        int side = SupernovaStyle.dp(context, 10);
        int above = SupernovaStyle.dp(context, 4);
        setPadding(side, above, side, above);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setTag("files.scan.control");
        setOnClickListener(view -> press());
        setOnFocusChangeListener((view, focused) -> {
            setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            SupernovaStyle.tintIcons(this);
            setBackground(focused ? rows.box(SupernovaStyle.FOCUS_FILL) : null);
        });
        say(progress());
    }

    void actions(Runnable now, Runnable end)
    {
        scan = now;
        stop = end;
    }

    void scan()
    {
        scan.run();
    }

    private void press()
    {
        if (loginNeeded != null && !looking)
        {
            FilesLogin.opened();
            login.accept(loginNeeded);
            return;
        }
        (looking ? stop : scan).run();
    }

    /** What it says now; the page is told when a scan starts or ends. */
    void look()
    {
        boolean now = PreviewLibraryScan.active();
        boolean turned = now != looking;
        looking = now;
        say(progress());
        if (turned)
        {
            changed.accept(now);
        }
    }

    private void say(ScanProgress progress)
    {
        loginNeeded = FilesLogin.loginNeeded(progress, looking) ? progress.sourceLabel : null;
        // R212: once the login has been opened, "Log in again to Seedbox" goes.
        boolean opened = loginNeeded == null && progress != null && progress.failure == ScanProgress.Failure.SIGN_IN;
        String words = FilesScanWords.status(looking, opened && !looking ? null : progress, waiting.getAsInt());
        if (!words.contentEquals(getText()))
        {
            setText(words);
            setContentDescription(looking ? "Looking for new videos. Press OK to stop"
                                          : words + ". Press OK to scan now");
        }
    }

    static ScanProgress progress()
    {
        try
        {
            return PreviewLibraryScan.progress();
        }
        catch (RuntimeException unavailable)
        {
            return null;
        }
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        removeCallbacks(check);
        post(check);
    }

    @Override
    protected void onDetachedFromWindow()
    {
        removeCallbacks(check);
        super.onDetachedFromWindow();
    }
}
