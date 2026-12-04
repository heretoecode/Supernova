package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.about.AboutCredits;
import com.archos.mediacenter.video.leanback.FadeBands;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Settings › About (owner, 27 Nov 2026; SETTINGS.md, mock-ups {@code settings-v3/tv/16} v5, {@code 18}, {@code 19}):
 * the version lines, two small buttons (Services ›, Open-source licences ›) whose lists float beside the page with
 * each item's pop-up in front, and What's New in two columns: every version on the left, the focused version's notes
 * on the right. Right moves into the notes (Down / Up scroll them); Left goes back to the version.
 */
final class SettingsAboutPage extends LinearLayout
{
    static final String NOVA_LINE = "based on NOVA 6.6.4";
    private final List<TextView> versionRows = new ArrayList<>();
    private final TextView notes;
    private final ScrollView notesScroll;
    private final TextView services;
    private TextView lastVersion;

    SettingsAboutPage(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
        setPadding(0, dp(8), 0, 0);
        TextView title = text("Supernova " + BuildConfig.VERSION_NAME, 28, Color.WHITE, true);
        title.setTag("about.version");
        addView(title);
        String day = BuildConfig.PREVIEW_BUILD_UTC.length() >= 10 ? BuildConfig.PREVIEW_BUILD_UTC.substring(0, 10)
                                                                  : BuildConfig.PREVIEW_BUILD_UTC;
        TextView built = text("Built " + day + " · " + NOVA_LINE + " · Android TV "
                                  + Build.VERSION.RELEASE, 16, 0xFFC9D3E6, false);
        addView(built);
        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(HORIZONTAL);
        LayoutParams buttonsAt = new LayoutParams(-2, -2);
        buttonsAt.topMargin = dp(16);
        addView(buttons, buttonsAt);
        services = button("Services ›", "about.services", this::openServices);
        buttons.addView(services);
        TextView licences = button("Open-source licences ›", "about.licences", this::openLicences);
        LayoutParams gap = new LayoutParams(-2, -2);
        gap.leftMargin = dp(12);
        buttons.addView(licences, gap);
        TextView heading = text("What's New", 16, Color.WHITE, true);
        heading.setTag("about.heading");
        LayoutParams headingAt = new LayoutParams(-2, -2);
        headingAt.topMargin = dp(32);
        headingAt.bottomMargin = dp(13);
        addView(heading, headingAt);
        LinearLayout columns = new LinearLayout(context);
        columns.setOrientation(HORIZONTAL);
        addView(columns, new LayoutParams(-1, 0, 1));
        ScrollView versionsScroll = new ScrollView(context);
        versionsScroll.setVerticalScrollBarEnabled(false);
        FadeBands.attach(versionsScroll);
        LinearLayout versionList = new LinearLayout(context);
        versionList.setOrientation(VERTICAL);
        versionList.setTag("about.versions");
        versionsScroll.addView(versionList);
        columns.addView(versionsScroll, new LayoutParams(0, -1, 1));
        notesScroll = new ScrollView(context);
        notesScroll.setVerticalScrollBarEnabled(false);
        FadeBands.attach(notesScroll);
        notes = text("", 16, Color.WHITE, false);
        notes.setTag("about.notes");
        notes.setLineSpacing(dp(6), 1f);
        notes.setFocusable(true);
        notes.setFocusableInTouchMode(true);
        notes.setPadding(dp(16), dp(4), dp(16), dp(4));
        notes.setBackground(PreviewDialog.focus(context));
        notes.setOnKeyListener((view, key, event) -> notesKeys(key, event));
        notesScroll.addView(notes);
        LayoutParams notesAt = new LayoutParams(0, -1, 2);
        notesAt.leftMargin = dp(24);
        columns.addView(notesScroll, notesAt);
        for (String[] version : versions(readHistory(context)))
        {
            TextView row = button(version[0], "about.version." + versionRows.size(), null);
            row.setOnFocusChangeListener((view, focused) -> {
                if (focused)
                {
                    lastVersion = row;
                    notes.setText(version[1]);
                    notesScroll.scrollTo(0, 0);
                }
            });
            row.setOnKeyListener((view, key, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_RIGHT)
                {
                    return notes.requestFocus();
                }
                return false;
            });
            LayoutParams rowAt = new LayoutParams(-1, -2);
            rowAt.bottomMargin = dp(4);
            versionList.addView(row, rowAt);
            versionRows.add(row);
        }
        if (!versionRows.isEmpty())
        {
            notes.setText(versions(readHistory(context)).get(0)[1]);
        }
    }

    /** Down from the tabs lands on the first button. */
    boolean enter()
    {
        return services.requestFocus();
    }

    /** Left in the notes goes back to the version they belong to (the workspace would otherwise leave the page). */
    boolean handleLeft()
    {
        if (notes.hasFocus() && lastVersion != null)
        {
            return lastVersion.requestFocus();
        }
        View focus = findFocus();
        View next = focus == null ? null : focus.focusSearch(View.FOCUS_LEFT);
        if (next != null && isInside(next) && next != focus)
        {
            return next.requestFocus();
        }
        return false;
    }

    private boolean isInside(View view)
    {
        for (Object at = view; at instanceof View; at = ((View) at).getParent())
        {
            if (at == this)
            {
                return true;
            }
        }
        return false;
    }

    private boolean notesKeys(int key, KeyEvent event)
    {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return false;
        }
        int step = dp(120);
        if (key == KeyEvent.KEYCODE_DPAD_DOWN)
        {
            notesScroll.smoothScrollBy(0, step);
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_UP)
        {
            notesScroll.smoothScrollBy(0, -step);
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return handleLeft();
        }
        return key == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private void openServices()
    {
        openList("Services", true);
    }

    private void openLicences()
    {
        openList("Open-source licences", false);
    }

    /** The floating list beside the page; OK on an item opens its pop-up in front of it. */
    private void openList(String title, boolean wantServices)
    {
        List<AboutCredits.Entry> entries = new ArrayList<>();
        try
        {
            for (AboutCredits.Entry entry : AboutCredits.load(getContext()))
            {
                if (entry.service == wantServices)
                {
                    entries.add(entry);
                }
            }
        }
        catch (Exception unreadable)
        {
            PreviewDialog.message(getContext(), title, "This build could not read its credits.", false,
                                  new String[] {"Close"}, 0, index -> {
                                  });
            return;
        }
        String[] names = new String[entries.size()];
        for (int i = 0; i < names.length; i++)
        {
            names[i] = entries.get(i).name;
        }
        PreviewDialog.choose(getContext(), title, names, -1, index -> details(entries.get(index)));
    }

    /**
     * An item's pop-up (RULES §20): its text with one 170 px QR code to its site (a service) or its licence text (a
     * component), and for a component with the licence bundled, "Read the licence" opens the whole text.
     */
    void details(AboutCredits.Entry entry)
    {
        boolean readable = !entry.service && !TextUtils.isEmpty(entry.textAsset);
        Runnable reader = readable ? () -> PreviewDialog.readText(getContext(), licenceText(entry)) : null;
        PreviewDialog.withCode(getContext(), entry.name, describe(entry), qr(codeLink(entry)),
                               codeSide(getResources().getDisplayMetrics().heightPixels),
                               readable ? "Read the licence" : null, reader);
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

    static Bitmap qr(String link)
    {
        if (TextUtils.isEmpty(link))
        {
            return null;
        }
        try
        {
            BitMatrix matrix = new QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 256, 256);
            Bitmap image = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 256; y++)
            {
                for (int x = 0; x < 256; x++)
                {
                    image.setPixel(x, y, matrix.get(x, y) ? 0xff000000 : 0xffffffff);
                }
            }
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

    private TextView button(String label, String tag, Runnable action)
    {
        TextView button = text(label, 16, Color.WHITE, false);
        button.setTag(tag);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setPadding(dp(14), dp(6), dp(14), dp(6));
        button.setBackground(PreviewDialog.focus(getContext()));
        if (action != null)
        {
            button.setOnClickListener(view -> action.run());
        }
        return button;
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
