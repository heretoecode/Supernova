package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.about.AboutCredits;
import com.archos.mediacenter.video.about.NovaBase;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;
import com.archos.mediacenter.video.leanback.FadeBands;
import com.archos.mediacenter.video.leanback.Marquee;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.utils.WhileOnScreen;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Settings › About (P120, owner 11 Dec 2026; SETTINGS.md › About; mock-ups about-redesign/tv/05, 06, 09, 10, 11):
 * the version header, then two columns. The left third holds This version (What's New, Earlier versions) and Credits
 * (Services, Open-source licences); the right two-thirds shows the chosen one. No pop-ups: moving down the left
 * column shows each item on the right, Right goes into it, a focused service or licence opens in place, and Read the
 * licence fills the right column with its text. Replaces the 27 Nov page (buttons, floating lists and pop-ups).
 */
final class SettingsAboutPage extends LinearLayout
{
    static final String NOVA_LINE = "based on NOVA " + NovaBase.VERSION;
    /** P120: QR codes in About are 128 px at 1080p (15% smaller than RULES §20's 170 px). */
    static final int ABOUT_CODE_PX = 128;
    static final String WHATS_NEW = "whatsnew";
    static final String EARLIER = "earlier";
    static final String SERVICES = "services";
    static final String LICENCES = "licences";
    private static final int SECOND = SupernovaStyle.TEXT_SECONDARY;
    private static final int LINE = 0x2EFFFFFF;

    private final List<AboutHistory.Release> releases;
    private final Map<String, LinearLayout> leftRows = new LinkedHashMap<>();
    private boolean rebuilding;
    private final Map<String, View> leftMarks = new LinkedHashMap<>();
    private final ScrollView rightScroll;
    private final LinearLayout right;
    private List<AboutCredits.Entry> credits;
    private String shown;
    private String lastLeft = WHATS_NEW;
    private AboutCredits.Entry reading;
    private final List<LinearLayout> openPanels = new ArrayList<>();
    /** R264: the licences' "Read the licence" buttons, in the list's order; the list is walked from one to the next. */
    private final List<View> reads = new ArrayList<>();

    SettingsAboutPage(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
        setPadding(0, dp(8), 0, 0);
        releases = AboutHistory.releases(readHistory(context));
        addView(header(context));
        LinearLayout columns = new LinearLayout(context);
        columns.setOrientation(HORIZONTAL);
        columns.setTag("about.columns");
        LayoutParams columnsAt = new LayoutParams(-1, 0, 1);
        columnsAt.topMargin = dp(14);
        addView(columns, columnsAt);
        LinearLayout left = new LinearLayout(context);
        left.setOrientation(VERTICAL);
        left.setTag("about.left");
        columns.addView(left, new LayoutParams(0, -1, 1));
        View divider = new View(context);
        divider.setBackgroundColor(LINE);
        LayoutParams dividerAt = new LayoutParams(Math.max(1, dp(1) / 2), -1);
        dividerAt.leftMargin = dp(16);
        dividerAt.rightMargin = dp(16);
        columns.addView(divider, dividerAt);
        rightScroll = new FadeBands.List(context);
        rightScroll.setVerticalScrollBarEnabled(false);
        rightScroll.setTag("about.rightScroll");
        right = new LinearLayout(context);
        right.setOrientation(VERTICAL);
        right.setTag("about.right");
        rightScroll.addView(right, new ScrollView.LayoutParams(-1, -2));
        columns.addView(rightScroll, new LayoutParams(0, -1, 2));
        String newest = releases.isEmpty() ? BuildConfig.VERSION_NAME : releases.get(0).version;
        String pages = releases.isEmpty() ? "" : TextUtils.join(", ", releases.get(0).pages());
        String oldest = releases.isEmpty() ? "" : releases.get(releases.size() - 1).version;
        heading(left, "This version", "star", false);
        leftRow(left, WHATS_NEW, "list", "What's New in " + newest, pages.isEmpty() ? "This version's changes" : pages);
        leftRow(left, EARLIER, "history", "Earlier versions", "Back to " + oldest);
        heading(left, "Credits", "favourite", true);
        leftRow(left, SERVICES, "integrations", "Services", servicesLine());
        leftRow(left, LICENCES, "file", "Open-source licences", "The software inside Supernova");
        WhileOnScreen.focusMoves(this, (was, now) -> markPath());
        show(WHATS_NEW);
    }

    private View header(Context context)
    {
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(context);
        mark.setTag("about.mark");
        mark.setImageDrawable(new DoubleRingDrawable());
        // R138 (owner, 12 Dec; `settings-0158-25/tv/02`): our mark with no box round it.
        int pad = dp(3);
        mark.setPadding(pad, pad, pad, pad);
        header.addView(mark, new LayoutParams(dp(36), dp(36)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        TextView title = text("Supernova " + BuildConfig.VERSION_NAME, 22, Color.WHITE, true);
        title.setTag("about.version");
        words.addView(title);
        String day = BuildConfig.PREVIEW_BUILD_UTC.length() >= 10 ? BuildConfig.PREVIEW_BUILD_UTC.substring(0, 10)
                                                                  : BuildConfig.PREVIEW_BUILD_UTC;
        TextView built = text("Built " + AboutHistory.day(day) + " · " + NOVA_LINE + " · Android TV "
                              + Build.VERSION.RELEASE, 13, SECOND, false);
        built.setTag("about.built");
        words.addView(built);
        LayoutParams wordsAt = new LayoutParams(-2, -2);
        wordsAt.leftMargin = dp(12);
        header.addView(words, wordsAt);
        return header;
    }

    private String servicesLine()
    {
        int count = AboutLists.services(credits()).size();
        return count + (count == 1 ? " service" : " services") + " Supernova uses";
    }

    private List<AboutCredits.Entry> credits()
    {
        if (credits == null)
        {
            try
            {
                credits = AboutCredits.load(getContext());
            }
            catch (Exception unreadable)
            {
                credits = new ArrayList<>();
            }
        }
        return credits;
    }

    private void heading(LinearLayout column, String words, String icon, boolean gapAbove)
    {
        TextView heading = text(words, 16, Color.WHITE, false);
        PreviewIcon.apply(heading, icon, 14);
        LayoutParams at = new LayoutParams(-2, -2);
        at.topMargin = gapAbove ? dp(32) : 0;
        at.bottomMargin = dp(8);
        at.leftMargin = dp(6);
        column.addView(heading, at);
    }

    /** A left-column row: icon, title over its line, a chevron; filled white while focused (RULES §11). */
    private void leftRow(LinearLayout column, String key, String icon, String title, String line)
    {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag("about.left." + key);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setPadding(dp(12), dp(7), dp(10), dp(7));
        row.setContentDescription(title + ", " + line);
        ImageView mark = new ImageView(getContext());
        mark.setImageDrawable(new PreviewIcon(icon));
        row.addView(mark, new LayoutParams(dp(13), dp(13)));
        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        TextView name = text(title, 14, Color.WHITE, false);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(name);
        TextView second = text(line, 11, SECOND, false);
        second.setSingleLine(true);
        second.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(second);
        LayoutParams wordsAt = new LayoutParams(0, -2, 1);
        wordsAt.leftMargin = dp(12);
        row.addView(words, wordsAt);
        ImageView chevron = new ImageView(getContext());
        chevron.setImageDrawable(new PreviewIcon("right"));
        row.addView(chevron, new LayoutParams(dp(10), dp(10)));
        PreviewDialog.whiteFillFocus(getContext(), row);
        View.OnFocusChangeListener painted = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((view, focused) -> {
            painted.onFocusChange(view, focused);
            if (focused && !rebuilding)
            {
                lastLeft = key;
                show(key);
            }
        });
        row.setOnClickListener(view -> enterRight());
        row.setOnKeyListener((view, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
            {
                return false;
            }
            if (code == KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                return enterRight();
            }
            if (code == KeyEvent.KEYCODE_DPAD_DOWN || code == KeyEvent.KEYCODE_DPAD_UP)
            {
                return stepLeft(key, code == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1);
            }
            return false;
        });
        LinearLayout holder = new LinearLayout(getContext());
        holder.setOrientation(VERTICAL);
        holder.addView(row, new LayoutParams(-1, -2));
        View underline = new View(getContext());
        underline.setBackgroundColor(Color.WHITE);
        underline.setVisibility(INVISIBLE);
        underline.setTag("about.path." + key);
        holder.addView(underline, new LayoutParams(-1, Math.max(1, dp(1))));
        LayoutParams holderAt = new LayoutParams(-1, -2);
        holderAt.bottomMargin = dp(4);
        column.addView(holder, holderAt);
        leftRows.put(key, row);
        leftMarks.put(key, underline);
    }

    /**
     * Down and Up move along the left rows in order (Android's own search could land in the right column). Up from
     * the first row is left to the page, so it reaches the tabs; Down on the last row stays.
     */
    private boolean stepLeft(String from, int step)
    {
        List<String> keys = new ArrayList<>(leftRows.keySet());
        int to = keys.indexOf(from) + step;
        if (to < 0)
        {
            return false;
        }
        if (to >= keys.size())
        {
            return true;
        }
        return leftRows.get(keys.get(to)).requestFocus();
    }

    /** RULES focus and path: the left row you came from keeps a bright underline while the remote is on the right. */
    private void markPath()
    {
        boolean inRight = right.hasFocus();
        for (Map.Entry<String, View> mark : leftMarks.entrySet())
        {
            mark.getValue().setVisibility(inRight && mark.getKey().equals(lastLeft) ? VISIBLE : INVISIBLE);
        }
    }

    /** Down from the tabs lands on What's New. */
    boolean enter()
    {
        LinearLayout first = leftRows.get(WHATS_NEW);
        return first != null && first.requestFocus();
    }

    /** Right or OK on a left row: into the right column, on its first focusable item. */
    boolean enterRight()
    {
        if (LICENCES.equals(shown) && !reads.isEmpty())
        {
            return openLicence(0);
        }
        for (View view : right.getFocusables(FOCUS_FORWARD))
        {
            if (view.isShown() && view.requestFocus())
            {
                return true;
            }
        }
        return false;
    }

    /** Left in the right column goes back to the left row it belongs to; Left in the left column leaves (false). */
    boolean handleLeft()
    {
        if (right.hasFocus())
        {
            LinearLayout row = leftRows.get(lastLeft);
            return row != null && row.requestFocus();
        }
        return false;
    }

    /** Back: from a licence's text to the list, from the right column to its left row; false otherwise. */
    boolean handleBack()
    {
        if (reading != null)
        {
            AboutCredits.Entry was = reading;
            reading = null;
            show(LICENCES);
            for (int i = 0; i < reads.size(); i++)
            {
                if (("about.read." + was.name).equals(reads.get(i).getTag()))
                {
                    openLicence(i);
                }
            }
            return true;
        }
        return handleLeft();
    }

    /**
     * Empties the right column. If the remote is in it, focus first moves to the left row it belongs to (quietly):
     * otherwise Android hands it to the first thing on the screen, the Settings tabs, which open About afresh.
     */
    private void clearRight()
    {
        rebuilding = true;
        LinearLayout row = leftRows.get(lastLeft);
        if (right.hasFocus() && row != null)
        {
            row.requestFocus();
        }
        right.removeAllViews();
    }

    /** What the right column shows: whatsnew, earlier, services, licences or licence:<name>. For tests. */
    String shown()
    {
        return shown;
    }

    /** Fills the right column with one of the left items. */
    void show(String key)
    {
        if (key.equals(shown) && reading == null)
        {
            return;
        }
        shown = key;
        reading = null;
        clearRight();
        rebuilding = false;
        openPanels.clear();
        reads.clear();
        if (WHATS_NEW.equals(key))
        {
            whatsNew();
        }
        else if (EARLIER.equals(key))
        {
            earlier();
        }
        else if (SERVICES.equals(key))
        {
            services();
        }
        else
        {
            licences();
        }
        rightScroll.scrollTo(0, 0);
    }

    /** `05`: the newest version, its date, summary and notes grouped by page, each group with its icon. */
    private void whatsNew()
    {
        if (releases.isEmpty())
        {
            right.addView(text("This build could not read its version notes.", 15, SECOND, false));
            return;
        }
        LinearLayout notes = scrollingNotes("about.whatsnew");
        release(notes, releases.get(0), true);
    }

    /** `06`: every earlier version, newest first, back to 0.133 (P119). */
    private void earlier()
    {
        LinearLayout notes = scrollingNotes("about.earlier");
        for (int i = 1; i < releases.size(); i++)
        {
            release(notes, releases.get(i), false);
        }
    }

    /** The notes block: focusable so Right can go into it; Down / Up scroll it (no focus box: RULES path). */
    private LinearLayout scrollingNotes(String tag)
    {
        LinearLayout notes = new LinearLayout(getContext());
        notes.setOrientation(VERTICAL);
        notes.setTag(tag);
        notes.setFocusable(true);
        notes.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 26)
        {
            notes.setDefaultFocusHighlightEnabled(false);
        }
        notes.setOnKeyListener((view, code, event) -> scrollKeys(code, event));
        right.addView(notes, new LayoutParams(-1, -2));
        return notes;
    }

    private boolean scrollKeys(int code, KeyEvent event)
    {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return false;
        }
        int step = dp(120);
        if (code == KeyEvent.KEYCODE_DPAD_DOWN)
        {
            rightScroll.smoothScrollBy(0, step);
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP)
        {
            rightScroll.smoothScrollBy(0, -step);
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return handleLeft();
        }
        return code == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private void release(LinearLayout into, AboutHistory.Release release, boolean grouped)
    {
        LinearLayout title = new LinearLayout(getContext());
        title.setOrientation(HORIZONTAL);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTag("about.release." + release.version);
        ImageView mark = new ImageView(getContext());
        mark.setImageDrawable(new PreviewIcon("source"));
        title.addView(mark, new LayoutParams(dp(12), dp(12)));
        TextView number = text(release.version, 16, Color.WHITE, true);
        LayoutParams numberAt = new LayoutParams(-2, -2);
        numberAt.leftMargin = dp(8);
        title.addView(number, numberAt);
        TextView date = text(release.date.isEmpty() ? "" : " · " + release.date, 12, SECOND, false);
        date.setTag("about.date." + release.version);
        title.addView(date);
        LayoutParams titleAt = new LayoutParams(-1, -2);
        titleAt.topMargin = into.getChildCount() == 0 ? 0 : dp(20);
        into.addView(title, titleAt);
        if (!release.summary.isEmpty())
        {
            TextView summary = text(sentence(release.summary), 12, SECOND, false);
            summary.setSingleLine(false);
            into.addView(summary);
        }
        boolean generalShown = false;
        for (Map.Entry<String, List<String>> group : release.groups.entrySet())
        {
            // R138: Earlier versions are grouped by page like What's New; notes with no page go under General.
            String icon = AboutHistory.iconOf(group.getKey());
            String name = icon == null ? GENERAL : group.getKey();
            if (icon == null)
            {
                icon = "general";
            }
            boolean repeated = name.equals(GENERAL) && generalShown;
            generalShown |= name.equals(GENERAL);
            if (!repeated)
            {
                TextView page = text(name, 12, SECOND, true);
                page.setTag("about.group." + name);
                PreviewIcon.apply(page, icon, 11);
                LayoutParams pageAt = new LayoutParams(-2, -2);
                pageAt.topMargin = dp(12);
                pageAt.bottomMargin = dp(2);
                into.addView(page, pageAt);
            }
            for (String line : group.getValue())
            {
                // R138: a dot before each note, so each reads as its own line.
                TextView note = text(dotted(line), 14, Color.WHITE, false);
                note.setSingleLine(false);
                note.setLineSpacing(dp(2), 1f);
                LayoutParams noteAt = new LayoutParams(-1, -2);
                noteAt.topMargin = dp(3);
                into.addView(note, noteAt);
            }
        }
    }

    static final String GENERAL = "General";

    /** R138: "• " before a note, unless it already has one. Pure. */
    static String dotted(String note)
    {
        if (note == null || note.isEmpty())
        {
            return "";
        }
        return note.startsWith("•") ? note : "•  " + note;
    }

    /** "walkthrough fixes, …" → "Walkthrough fixes, …". Pure. */
    static String sentence(String words)
    {
        if (words == null || words.isEmpty())
        {
            return "";
        }
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /** `10`: one row per service with its white logo, name and what it supplies; the focused row opens in place. */
    private void services()
    {
        TextView intro = text("Supernova gets its information from these services.", 13, SECOND, false);
        LayoutParams introAt = new LayoutParams(-2, -2);
        introAt.bottomMargin = dp(8);
        right.addView(intro, introAt);
        for (AboutCredits.Entry entry : AboutLists.services(credits()))
        {
            String name = AboutLists.serviceName(entry);
            LinearLayout panel = panel();
            TextView words = text(serviceWords(entry), 14, Color.WHITE, false);
            words.setSingleLine(false);
            words.setLineSpacing(dp(3), 1f);
            words.setTag("about.service.words");
            LinearLayout left = new LinearLayout(getContext());
            left.setOrientation(VERTICAL);
            left.addView(words);
            TextView site = text(AboutLists.site(entry.url), 14, Color.WHITE, true);
            LayoutParams siteAt = new LayoutParams(-2, -2);
            siteAt.topMargin = dp(12);
            left.addView(site, siteAt);
            left.addView(text("Scan to visit", 12, SECOND, false));
            panel.addView(left, new LayoutParams(0, -2, 1));
            panel.addView(code(entry.url));
            itemRow("about.service." + name, logo(name), name, AboutLists.serviceLine(name, entry.role), null, panel);
        }
    }

    /** What a service supplies, and any wording it requires (TMDB's notice). Pure apart from the entry. */
    static String serviceWords(AboutCredits.Entry entry)
    {
        String name = AboutLists.serviceName(entry);
        if ("TMDB".equals(name))
        {
            return "Film and TV details, pictures and cast come from TMDB. This product uses the TMDB API but is not "
                   + "endorsed or certified by TMDB.";
        }
        if ("Trakt".equals(name))
        {
            return "Your watch history, lists and what's trending come from Trakt, once you sign in under "
                   + "Settings › Services.";
        }
        return TextUtils.isEmpty(entry.role) ? AboutLists.serviceLine(name, entry.role) : entry.role;
    }

    /** `11`: one row per component (name, what it does, licence); the focused row opens in place. */
    private void licences()
    {
        TextView intro = text("Open-source software inside Supernova.", 13, SECOND, false);
        LayoutParams introAt = new LayoutParams(-2, -2);
        introAt.bottomMargin = dp(8);
        right.addView(intro, introAt);
        for (AboutCredits.Entry entry : components(credits()))
        {
            LinearLayout panel = panel();
            LinearLayout left = new LinearLayout(getContext());
            left.setOrientation(VERTICAL);
            TextView read = text("Read the licence", 14, Color.WHITE, false);
            read.setTag("about.read." + entry.name);
            read.setFocusable(true);
            read.setFocusableInTouchMode(true);
            read.setPadding(dp(12), dp(6), dp(14), dp(6));
            SupernovaStyle.applyButton(read, SupernovaStyle.Surface.STANDARD);
            PreviewIcon.apply(read, "file", 12);
            read.setOnClickListener(view -> readLicence(entry));
            String notes = AboutLists.technicalNotes(entry.role);
            if (!notes.isEmpty())
            {
                // R266: the technical notes, in full, only in the opened card.
                TextView technical = text(notes, 12, SECOND, false);
                technical.setSingleLine(false);
                technical.setTag("about.notes." + entry.name);
                LayoutParams technicalAt = new LayoutParams(-1, -2);
                technicalAt.bottomMargin = dp(10);
                left.addView(technical, technicalAt);
            }
            int place = reads.size();
            reads.add(read);
            read.setOnKeyListener((view, code, event) -> readKeys(place, code, event));
            left.addView(read, new LayoutParams(-2, -2));
            TextView source = text("Source", 12, SECOND, false);
            LayoutParams sourceAt = new LayoutParams(-2, -2);
            sourceAt.topMargin = dp(12);
            left.addView(source, sourceAt);
            TextView site = text(AboutLists.site(entry.url), 14, Color.WHITE, true);
            site.setTag("about.source." + entry.name);
            left.addView(site);
            panel.addView(left, new LayoutParams(0, -2, 1));
            // The QR code goes to the project's own site (P120), not its licence page.
            panel.addView(code("https://" + AboutLists.site(entry.url)));
            itemRow("about.licence." + entry.name, new PreviewIcon("codec"), entry.name,
                    AboutLists.componentLine(entry.name, entry.role), AboutLists.shortLicence(entry.licence), panel);
        }
    }

    /** R264: Up and Down go from one licence's button to the next; Left goes back to the left column. */
    private boolean readKeys(int place, int code, KeyEvent event)
    {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return false;
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return handleLeft();
        }
        if (code == KeyEvent.KEYCODE_DPAD_DOWN)
        {
            return place + 1 >= reads.size() || openLicence(place + 1);
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP)
        {
            return place > 0 && openLicence(place - 1);
        }
        return code == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    /** Opens a licence's card and puts the remote on its button, with the whole card, name included, in view. */
    private boolean openLicence(int place)
    {
        View read = reads.get(place);
        View box = read;
        LinearLayout panel = null;
        while (panel == null)
        {
            View above = (View) box.getParent();
            if ("about.panel".equals(box.getTag()))
            {
                panel = (LinearLayout) box;
            }
            box = above;
        }
        LinearLayout card = (LinearLayout) box;
        open(panel, card);
        boolean landed = read.requestFocus();
        card.post(() -> card.requestRectangleOnScreen(new Rect(0, 0, card.getWidth(), card.getHeight()), false));
        return landed;
    }

    /**
     * The components as one row each: entries sharing a project site and licence text are one row (the AndroidX
     * libraries, JUPnP's parts), in the licence list's groups (Player first). Pure apart from the entries.
     */
    static List<AboutCredits.Entry> components(List<AboutCredits.Entry> all)
    {
        List<AboutCredits.Entry> rows = new ArrayList<>();
        Map<String, AboutCredits.Entry> seen = new LinkedHashMap<>();
        for (AboutCredits.Entry entry : AboutLists.licences(all))
        {
            if (entry.name.contains("NOVA Video Player"))
            {
                continue;
            }
            String key = entry.url + "|" + entry.textAsset + "|" + entry.licence;
            AboutCredits.Entry first = seen.get(key);
            if (first == null)
            {
                seen.put(key, entry);
                rows.add(entry);
            }
            else if (entry.name.length() < first.name.length())
            {
                rows.set(rows.indexOf(first), entry);
                seen.put(key, entry);
            }
        }
        for (int i = 0; i < rows.size(); i++)
        {
            AboutCredits.Entry entry = rows.get(i);
            if (entry.url != null && entry.url.endsWith("/androidx"))
            {
                rows.set(i, entry.renamed("AndroidX"));
            }
        }
        return rows;
    }

    /** The open part under a focused row: a shade with the words on the left and the QR code on the right. */
    private LinearLayout panel()
    {
        LinearLayout panel = new LinearLayout(getContext());
        panel.setOrientation(HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(12), dp(12));
        panel.setTag("about.panel");
        panel.setVisibility(GONE);
        return panel;
    }

    /**
     * R143 (owner, 12 Dec): a QR code is drawn only when its row opens, off the main thread, and kept once made. The
     * About stutter (2-4 s freezes) was every row's code drawn one dot at a time on the main thread.
     */
    private View code(String link)
    {
        ImageView code = new ImageView(getContext());
        code.setTag("about.code");
        code.setTag(R.id.about_code_link, link);
        GradientDrawable paper = new GradientDrawable();
        paper.setColor(Color.WHITE);
        paper.setCornerRadius(dp(5));
        code.setBackground(paper);
        int pad = dp(3);
        code.setPadding(pad, pad, pad, pad);
        int side = aboutCodeSide(getResources().getDisplayMetrics().heightPixels);
        LayoutParams at = new LayoutParams(side, side);
        at.leftMargin = dp(12);
        code.setLayoutParams(at);
        return code;
    }

    /** P120: About's QR codes are 128 px at 1080p, scaled with the screen's height. */
    static int aboutCodeSide(int screenHeight)
    {
        return Math.round((float) ABOUT_CODE_PX * screenHeight / 1080f);
    }

    /**
     * A service or licence row: icon, name, what it does and (licences) the licence on the right. Focus fills it
     * white and opens its panel under it; another row's focus closes it (one QR code on screen, RULES §20).
     */
    private void itemRow(String tag, Drawable icon, String name, String what, String licence, LinearLayout panel)
    {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(VERTICAL);
        box.setTag(tag + ".box");
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag(tag);
        // R264: a licence's name row has nothing to press, so the remote goes to its button instead.
        row.setFocusable(licence == null);
        row.setFocusableInTouchMode(licence == null);
        row.setPadding(dp(10), dp(8), dp(12), dp(8));
        row.setContentDescription(name + ", " + what);
        ImageView mark = new ImageView(getContext());
        mark.setImageDrawable(icon);
        mark.setTag("about.logo");
        row.addView(mark, new LayoutParams(dp(14), dp(14)));
        TextView title = text(name, 15, Color.WHITE, false);
        title.setTag("about.name");
        // R265: a long name ends in "…" with a gap before its line, and scrolls while its card is open.
        Marquee.onFocus(title);
        LayoutParams titleAt = new LayoutParams(0, -2, licence == null ? 3 : 2);
        titleAt.leftMargin = dp(12);
        titleAt.rightMargin = dp(12);
        row.addView(title, titleAt);
        TextView second = text(what == null ? "" : what, 12, SECOND, false);
        second.setSingleLine(true);
        second.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(second, new LayoutParams(0, -2, licence == null ? 2 : 4));
        if (licence != null)
        {
            TextView kind = text(licence, 12, Color.WHITE, true);
            kind.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            kind.setSingleLine(true);
            row.addView(kind, new LayoutParams(0, -2, 2));
        }
        PreviewDialog.whiteFillFocus(getContext(), row);
        View.OnFocusChangeListener painted = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((view, focused) -> {
            painted.onFocusChange(view, focused);
            if (focused)
            {
                open(panel, box);
            }
        });
        row.setOnKeyListener((view, code, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && code == KeyEvent.KEYCODE_DPAD_LEFT)
            {
                return handleLeft();
            }
            return false;
        });
        box.addView(row, new LayoutParams(-1, -2));
        box.addView(panel, new LayoutParams(-1, -2));
        View line = new View(getContext());
        line.setBackgroundColor(LINE);
        line.setTag("about.rowline");
        box.addView(line, new LayoutParams(-1, Math.max(1, dp(1) / 2)));
        right.addView(box, new LayoutParams(-1, -2));
    }

    private void open(LinearLayout panel, LinearLayout box)
    {
        for (LinearLayout other : openPanels)
        {
            if (other != panel)
            {
                other.setVisibility(GONE);
                scrollName(other, false);
                ((View) other.getParent()).setBackground(null);
            }
        }
        openPanels.clear();
        panel.setVisibility(VISIBLE);
        openPanels.add(panel);
        scrollName(panel, true);
        View code = panel.findViewWithTag("about.code");
        if (code instanceof ImageView)
            fillCode((ImageView) code);
        GradientDrawable shade = new GradientDrawable();
        shade.setColor(0xFF1E2128);
        shade.setCornerRadius(SupernovaStyle.dp(getContext(), SupernovaStyle.SMALL_BOX_RADIUS_DP));
        shade.setStroke(Math.max(1, dp(1) / 2), 0xB3FFFFFF);
        box.setBackground(shade);
    }

    private static void scrollName(LinearLayout panel, boolean focused)
    {
        TextView name = ((View) panel.getParent()).findViewWithTag("about.name");
        Marquee.focus(name, focused);
    }

    static final String LICENCE_KEYS = "Back returns to the list · Up and Down scroll a page at a time";

    /** R139: Up and Down turn a page (the column's height, less a line); Left goes back to the list. */
    private boolean licenceKeys(int code, KeyEvent event)
    {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return false;
        }
        int page = Math.max(dp(120), rightScroll.getHeight() - dp(40));
        if (code == KeyEvent.KEYCODE_DPAD_DOWN)
        {
            rightScroll.smoothScrollBy(0, page);
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP)
        {
            rightScroll.smoothScrollBy(0, -page);
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return handleBack() || handleLeft();
        }
        return code == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    /** `09`: the licence's text fills the right column, a page at a time (R139). */
    void readLicence(AboutCredits.Entry entry)
    {
        shown = "licence:" + entry.name;
        reading = entry;
        // The focused Read button goes with the old views: while they go, a left row taking focus must not redraw the
        // column over the licence (it did, in the 11 Dec conformance run).
        clearRight();
        openPanels.clear();
        // R139 (owner, 12 Dec; `settings-0158-25/tv/02` frame 3): no Back to the list button; the title, then a
        // quiet line; the text holds focus and the keys turn its pages.
        TextView title = text(entry.name + " · " + AboutLists.shortLicence(entry.licence), 16, Color.WHITE, true);
        right.addView(title, new LayoutParams(-1, -2));
        TextView back = text(LICENCE_KEYS, 12, SECOND, false);
        back.setTag("about.backToList");
        LayoutParams backAt = new LayoutParams(-1, -2);
        backAt.topMargin = dp(4);
        right.addView(back, backAt);
        // R144: the text in paragraphs, reflowed to the column's width; never one control taller than the screen.
        LinearLayout body = new LinearLayout(getContext());
        body.setOrientation(VERTICAL);
        body.setTag("about.licenceBody");
        // R273: the text itself holds the remote, so turning its pages never leaves the focus off the screen.
        body.setFocusable(true);
        body.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 26)
        {
            body.setDefaultFocusHighlightEnabled(false);
        }
        body.setOnKeyListener((view, code, event) -> licenceKeys(code, event));
        for (String paragraph : AboutLists.paragraphs(licenceText(entry)))
        {
            TextView part = text(paragraph, 13, Color.WHITE, false);
            part.setSingleLine(false);
            part.setLineSpacing(dp(4), 1f);
            LayoutParams partAt = new LayoutParams(-1, -2);
            partAt.topMargin = dp(10);
            body.addView(part, partAt);
        }
        LayoutParams bodyAt = new LayoutParams(-1, -2);
        bodyAt.topMargin = dp(6);
        right.addView(body, bodyAt);
        body.requestFocus();
        rightScroll.scrollTo(0, 0);
        rightScroll.post(() -> rightScroll.scrollTo(0, 0));
        rebuilding = false;
    }

    /**
     * A service's mark in white (RULES §13 exception, P120): the official single-colour mark where one exists (TMDB,
     * Trakt, YouTube), otherwise a white monogram in a rounded square, as drawn in `10`.
     */
    Drawable logo(String service)
    {
        int id = logoId(service);
        if (id != 0)
        {
            Drawable mark = getContext().getDrawable(id);
            if (mark != null)
            {
                return mark.mutate();
            }
        }
        return new Monogram(monogram(service), getResources().getDisplayMetrics().density);
    }

    /** A service's white mark for use outside About (Settings' JustWatch credit line, R135). */
    static Drawable serviceMark(android.content.Context context, String service)
    {
        int id = logoId(service);
        Drawable mark = id == 0 ? null : context.getDrawable(id);
        if (mark != null)
        {
            return mark.mutate();
        }
        return new Monogram(monogram(service), context.getResources().getDisplayMetrics().density);
    }

    static int logoId(String service)
    {
        switch (service)
        {
            case "TMDB":
                return R.drawable.about_logo_tmdb;
            case "Trakt":
                return R.drawable.about_logo_trakt;
            case "YouTube":
                return R.drawable.about_logo_youtube;
            // Brief H 31b (owner, 16 Dec): the services' own marks in white where one could be found.
            case "OpenSubtitles":
                return R.drawable.about_logo_opensubtitles;
            case "TheIntroDB":
                return R.drawable.about_logo_theintrodb;
            default:
                return 0;
        }
    }

    /** The letters of a service's monogram (as drawn in `10`): "OpenSubtitles" → "OS". Pure. */
    static String monogram(String service)
    {
        switch (service)
        {
            case "OpenSubtitles":
                return "OS";
            case "JustWatch":
                return "JW";
            case "OMDb":
                return "OM";
            case "TheIntroDB":
                return "TI";
            case "IntroDB":
                return "ID";
            case "ChaptersDB":
                return "CD";
            default:
                String letters = service.replaceAll("[^A-Za-z]", "");
                return letters.length() >= 2 ? letters.substring(0, 2).toUpperCase(java.util.Locale.ROOT) : letters;
        }
    }

    /** A white monogram in a thin rounded square: a service's mark where it has no single-colour one. */
    static final class Monogram extends Drawable
    {
        private final String letters;
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float line;

        Monogram(String letters, float density)
        {
            this.letters = letters;
            line = Math.max(1f, density * 0.9f);
            ink.setColor(Color.WHITE);
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            edge.setColor(Color.WHITE);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(line);
        }

        String letters()
        {
            return letters;
        }

        @Override
        public void draw(Canvas canvas)
        {
            Rect b = getBounds();
            RectF box = new RectF(b.left + line, b.top + line, b.right - line, b.bottom - line);
            float corner = b.width() * 0.22f;
            canvas.drawRoundRect(box, corner, corner, edge);
            ink.setTextSize(b.height() * (letters.length() > 1 ? 0.42f : 0.55f));
            float y = b.exactCenterY() - (ink.descent() + ink.ascent()) / 2f;
            canvas.drawText(letters, b.exactCenterX(), y, ink);
        }

        @Override
        public void setAlpha(int alpha)
        {
            ink.setAlpha(alpha);
            edge.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter)
        {
            ink.setColorFilter(filter);
            edge.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity()
        {
            return PixelFormat.TRANSLUCENT;
        }
    }

    private String licenceText(AboutCredits.Entry entry)
    {
        try (InputStream stream = getContext().getAssets().open(entry.textAsset))
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = stream.read(buffer)) != -1)
            {
                bytes.write(buffer, 0, n);
            }
            return bytes.toString("UTF-8");
        }
        catch (Exception unreadable)
        {
            return entry.name + "\n\nLicence: " + entry.licence + "\n" + entry.url;
        }
    }

    /** Where the item's QR code leads: a service's site, a component's licence text (its source, else its site). */
    static String codeLink(AboutCredits.Entry entry)
    {
        if (!entry.service && !TextUtils.isEmpty(entry.licenceSource) && entry.licenceSource.startsWith("https://"))
        {
            return entry.licenceSource;
        }
        return entry.url;
    }

    /** RULES §20: a QR code is 170 px square at 1080p, scaled with the screen's height. */
    static int codeSide(int screenHeight)
    {
        return Math.round(170f * screenHeight / 1080f);
    }

    /** R143: the codes made so far, by link (a handful of rows; each about 256 KB). */
    private static final Map<String, Bitmap> CODES = new LinkedHashMap<>();
    private static final java.util.concurrent.ExecutorService DRAWING =
        java.util.concurrent.Executors.newSingleThreadExecutor();

    /** R143: shows the kept code at once, or draws it on the drawing thread and shows it when made. */
    private void fillCode(ImageView view)
    {
        Object tagged = view.getTag(R.id.about_code_link);
        if (!(tagged instanceof String))
        {
            return;
        }
        String link = (String) tagged;
        Bitmap kept = kept(link);
        if (kept != null)
        {
            view.setImageBitmap(kept);
            return;
        }
        long asked = android.os.SystemClock.elapsedRealtime();
        DRAWING.execute(() -> {
            Bitmap made = keep(link, qr(link));
            long took = android.os.SystemClock.elapsedRealtime() - asked;
            view.post(() -> {
                if (link.equals(view.getTag(R.id.about_code_link)))
                {
                    view.setImageBitmap(made);
                }
                com.archos.mediacenter.video.diagnostics.Diagnostics.event("about_code_drawn", "ms", took);
            });
        });
    }

    static synchronized Bitmap kept(String link)
    {
        return CODES.get(link);
    }

    static synchronized Bitmap keep(String link, Bitmap made)
    {
        if (made != null)
        {
            CODES.put(link, made);
        }
        return made;
    }

    static Bitmap qr(String link)
    {
        if (TextUtils.isEmpty(link))
        {
            return null;
        }
        try
        {
            BitMatrix matrix = new QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 256, 256);
            int[] dots = new int[256 * 256];
            for (int y = 0; y < 256; y++)
            {
                for (int x = 0; x < 256; x++)
                {
                    dots[y * 256 + x] = matrix.get(x, y) ? 0xff000000 : 0xffffffff;
                }
            }
            // One copy into the picture, not 65,536 separate calls.
            Bitmap image = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
            image.setPixels(dots, 0, 256, 0, 0, 256, 256);
            return image;
        }
        catch (Exception unavailable)
        {
            return null;
        }
    }

    /** A service or component's pop-up text: what it supplies or its version, its licence and its site. Pure. */
    static String describe(AboutCredits.Entry entry)
    {
        List<String> lines = new ArrayList<>();
        if (!TextUtils.isEmpty(entry.role))
        {
            lines.add(entry.role);
        }
        if (!TextUtils.isEmpty(entry.version))
        {
            lines.add("Version " + entry.version);
        }
        if (!TextUtils.isEmpty(entry.licence))
        {
            lines.add("Licence: " + entry.licence);
        }
        if (!TextUtils.isEmpty(entry.url))
        {
            lines.add(entry.url);
        }
        return TextUtils.join("\n", lines);
    }

    /**
     * Every version, newest first, as {title, notes}: the current notes split at their "## " headings (one per point
     * release), then each older version. Pure, for tests.
     */
    static List<String[]> versions(JSONObject history)
    {
        List<String[]> found = new ArrayList<>();
        if (history == null)
        {
            return found;
        }
        JSONObject current = history.optJSONObject("current");
        if (current != null)
        {
            split(current.optString("version"), current.optJSONArray("notes"), found);
        }
        JSONArray older = history.optJSONArray("history");
        for (int i = 0; older != null && i < older.length(); i++)
        {
            JSONObject entry = older.optJSONObject(i);
            if (entry != null)
            {
                split(entry.optString("version"), entry.optJSONArray("notes"), found);
            }
        }
        return found;
    }

    private static void split(String version, JSONArray lines, List<String[]> into)
    {
        String title = version;
        StringBuilder body = new StringBuilder();
        boolean any = false;
        for (int i = 0; lines != null && i < lines.length(); i++)
        {
            String line = lines.optString(i);
            if (line.startsWith("## "))
            {
                if (any || body.length() > 0)
                {
                    add(into, title, body.toString().trim());
                }
                String heading = line.substring(3);
                int colon = heading.indexOf(':');
                title = colon > 0 ? heading.substring(0, colon).trim() : heading.trim();
                int dated = title.indexOf(" (");
                if (dated > 0)
                {
                    title = title.substring(0, dated);
                }
                body.setLength(0);
                any = true;
                continue;
            }
            body.append("• ").append(line).append('\n');
        }
        if (any || body.length() > 0)
        {
            add(into, title, body.toString().trim());
        }
    }

    /** A version written in several parts (0.158.12, 0.158.13) is one row: its parts follow one another. */
    private static void add(List<String[]> into, String title, String body)
    {
        String[] last = into.isEmpty() ? null : into.get(into.size() - 1);
        if (last != null && last[0].equals(title))
        {
            last[1] = last[1] + "\n" + body;
            return;
        }
        into.add(new String[] {title, body});
    }

    private static JSONObject readHistory(Context context)
    {
        try (InputStream stream = context.getAssets().open("foundation/release-history.json"))
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = stream.read(buffer)) != -1)
            {
                bytes.write(buffer, 0, n);
            }
            return new JSONObject(bytes.toString("UTF-8"));
        }
        catch (Exception unreadable)
        {
            return null;
        }
    }

    private TextView text(String value, int size, int colour, boolean bold)
    {
        TextView text = new TextView(getContext());
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        if (bold)
        {
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return text;
    }

    private int dp(int value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
