package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.about.AboutCredits;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * About's two floating lists and their pop-ups (SETTINGS.md › About; mock-ups `settings-v3/tv/18`, `18b`, `19`, `19b`).
 *
 * <p>Services: each service with what it gives in a second column, then "Built On" with NOVA Video Player. Licences:
 * grouped (Player, Subtitles and Fonts, Network, Android, Other), each with its licence in short, and the search line.
 * OK on an item opens its pop-up a step down and left, in front of the list: its words and one QR code with a line
 * saying where it leads. Back returns to the list.
 */
final class AboutLists
{
    static final String BUILT_ON = "Built On";
    static final String[] GROUPS = {"Player", "Subtitles and Fonts", "Network", "Android", "Other"};
    private static final String[] SERVICE_ORDER = {"TMDB", "Trakt", "OpenSubtitles", "JustWatch", "OMDb",
                                                   "TheIntroDB", "IntroDB", "ChaptersDB", "YouTube"};
    private static final Map<String, String> SERVICE_LINES = new LinkedHashMap<>();

    /** R266 (owner, 19 Dec): what each open-source part does, in one plain line. */
    private static final Map<String, String> COMPONENT_LINES = new LinkedHashMap<>();

    static
    {
        SERVICE_LINES.put("TMDB", "Details, pictures, cast");
        SERVICE_LINES.put("Trakt", "History, lists, trending");
        SERVICE_LINES.put("OpenSubtitles", "Subtitles");
        SERVICE_LINES.put("JustWatch", "Where to watch");
        SERVICE_LINES.put("OMDb", "Rotten Tomatoes, Metacritic");
        SERVICE_LINES.put("TheIntroDB", "Skip times");
        SERVICE_LINES.put("IntroDB", "Skip times");
        SERVICE_LINES.put("ChaptersDB", "Chapter names");
        SERVICE_LINES.put("YouTube", "Trailers");
        COMPONENT_LINES.put("Android native helper", "Lets the player's engine talk to Android");
        COMPONENT_LINES.put("Android NDK / libc++", "The building blocks the player's engine stands on");
        COMPONENT_LINES.put("AndroidX", "Android's own kit for TV apps");
        COMPONENT_LINES.put("annotations", "Runs the parts written in Kotlin");
        COMPONENT_LINES.put("asn-one", "Reads the messages network shares send");
        COMPONENT_LINES.put("AudioCompress", "Evens out loud and quiet sound");
        COMPONENT_LINES.put("AVOS / NOVA native engine", "Plays your videos: picture, sound and subtitles");
        COMPONENT_LINES.put("bcpkix-jdk18on", "Encrypts connections to your servers");
        COMPONENT_LINES.put("commons-codec", "Packs and unpacks text and passwords for sending");
        COMPONENT_LINES.put("commons-io", "Reads and copies files");
        COMPONENT_LINES.put("commons-lang3", "Everyday helpers for the other libraries");
        COMPONENT_LINES.put("commons-net", "Opens FTP servers");
        COMPONENT_LINES.put("commons-text", "Tidies and compares text");
        COMPONENT_LINES.put("core", "Draws QR codes");
        COMPONENT_LINES.put("dav1d", "Plays AV1 video");
        COMPONENT_LINES.put("desugar_jdk_libs_configuration_nio", "Lets newer Java code run on older Android");
        COMPONENT_LINES.put("desugar_jdk_libs_nio", "Lets newer Java code run on older Android");
        COMPONENT_LINES.put("dlg", "Notes any font problems for fault-finding");
        COMPONENT_LINES.put("epitaph", "Reads Android's own crash notes for Diagnostics");
        COMPONENT_LINES.put("error_prone_annotations", "Helps catch mistakes while the app is built");
        COMPONENT_LINES.put("FFmpeg", "Plays most video and audio formats");
        COMPONENT_LINES.put("FileCoreLibrary", "Opens files on drives and network connections");
        COMPONENT_LINES.put("flag-icons regional flags", "Flags for Catalan, Galician, Basque and Arabic");
        COMPONENT_LINES.put("fontconfig", "Finds the right font for each subtitle");
        COMPONENT_LINES.put("FreeType", "Draws the letters in subtitles");
        COMPONENT_LINES.put("FriBidi", "Lays out right-to-left subtitles");
        COMPONENT_LINES.put("gson", "Reads the replies web services send");
        COMPONENT_LINES.put("HarfBuzz", "Shapes joined-up scripts in subtitles");
        COMPONENT_LINES.put("httpcore5", "Carries web requests");
        COMPONENT_LINES.put("javax.servlet-api", "Lets the app hand files to other devices");
        COMPONENT_LINES.put("jcifs-ng", "Opens older Windows network shares");
        COMPONENT_LINES.put("jetty-io", "Streams files over your home network");
        COMPONENT_LINES.put("jsch-mwiede", "Opens SFTP servers");
        COMPONENT_LINES.put("jspecify", "Helps catch mistakes while the app is built");
        COMPONENT_LINES.put("libass", "Draws styled subtitles");
        COMPONENT_LINES.put("libdovi", "Keeps Dolby Vision colours right");
        COMPONENT_LINES.put("libmysofa", "Makes surround sound work in headphones");
        COMPONENT_LINES.put("libpng", "Draws colour pictures inside fonts");
        COMPONENT_LINES.put("libunibreak", "Breaks subtitle lines in the right places");
        COMPONENT_LINES.put("libxml2", "Reads the font settings");
        COMPONENT_LINES.put("listenablefuture", "Keeps slow jobs in the background");
        COMPONENT_LINES.put("logback-android", "Writes the diagnostics log");
        COMPONENT_LINES.put("material", "Buttons and panels in Android's style");
        COMPONENT_LINES.put("mbassador", "Passes messages between parts of the app");
        COMPONENT_LINES.put("MediaLib", "Keeps your library: finds, matches and stores titles");
        COMPONENT_LINES.put("okhttp-android", "Fetches details and pictures from the web");
        COMPONENT_LINES.put("okio-jvm", "Moves data quickly for web requests");
        COMPONENT_LINES.put("OpenSSL", "Keeps web streams private");
        COMPONENT_LINES.put("Opus", "Plays Opus audio");
        COMPONENT_LINES.put("org.apache.oltu.oauth2.client", "Signs in to services safely");
        COMPONENT_LINES.put("org.jupnp", "Finds media servers on your network");
        COMPONENT_LINES.put("oro", "Searches text for the other libraries");
        COMPONENT_LINES.put("picasso", "Loads and keeps pictures");
        COMPONENT_LINES.put("retrofit", "Asks web services for details");
        COMPONENT_LINES.put("sardine-android", "Opens WebDAV servers");
        COMPONENT_LINES.put("simple-xml", "Reads and writes settings files");
        COMPONENT_LINES.put("slf4j-api", "Passes notes to the diagnostics log");
        COMPONENT_LINES.put("smbj", "Opens Windows network shares");
        COMPONENT_LINES.put("sshj", "Opens SFTP servers");
        COMPONENT_LINES.put("threetenabp", "Works out dates and times");
        COMPONENT_LINES.put("threetenbp", "Works out dates and times");
        COMPONENT_LINES.put("tmdb-java", "Talks to TMDB for film and TV details");
        COMPONENT_LINES.put("trakt-java", "Talks to Trakt for your history and lists");
        COMPONENT_LINES.put("Twemoji country and subdivision flags", "Country flags beside languages");
        COMPONENT_LINES.put("VideoLAN deinterlace / NEON routines", "Smooths older interlaced TV recordings");
        COMPONENT_LINES.put("zlib", "Unpacks compressed subtitles");
    }

    private AboutLists()
    {
    }

    /** "JustWatch via TMDB" reads as "JustWatch"; others keep their names. Pure. */
    static String serviceName(AboutCredits.Entry entry)
    {
        return entry.name.endsWith(" via TMDB") ? entry.name.substring(0, entry.name.length() - 9) : entry.name;
    }

    /** What a service gives, in a few words (`18`); its role when not listed. Pure. */
    static String serviceLine(String name, String role)
    {
        String line = SERVICE_LINES.get(name);
        return line != null ? line : role;
    }

    /** R266: a component's plain line ("Evens out loud and quiet sound"); its own notes when not listed. Pure. */
    static String componentLine(String name, String role)
    {
        String line = COMPONENT_LINES.get(name);
        return line != null ? line : role;
    }

    /** R266: the technical notes for the opened card, in full; empty where the credit says nothing more. Pure. */
    static String technicalNotes(String role)
    {
        return role == null || role.startsWith("Runtime software support for") ? "" : role;
    }

    /** A licence in short (`19`): "Apache 2.0", "LGPL 2.1", "MIT", "BSD 3-Clause". Pure. */
    static String shortLicence(String licence)
    {
        if (licence == null || licence.isEmpty())
        {
            return "Unknown";
        }
        String first = licence.split(" (AND|OR|WITH|/) ")[0].trim();
        first = first.replace("-or-later", "").replace("-only", "");
        if (first.startsWith("Apache-") || first.startsWith("LGPL-") || first.startsWith("GPL-")
            || first.startsWith("CDDL-") || first.startsWith("CC-BY-") || first.startsWith("EPL-"))
        {
            int dash = first.lastIndexOf('-');
            return first.substring(0, dash) + " " + first.substring(dash + 1);
        }
        if (first.startsWith("BSD-"))
        {
            return "BSD " + first.substring(4);
        }
        if (first.startsWith("Service terms"))
        {
            return "Service terms";
        }
        return first;
    }

    /** The group a component belongs to in the licence list (`19`). Pure. */
    static String group(AboutCredits.Entry entry)
    {
        return group(entry.name, entry.role);
    }

    static String group(String name, String role)
    {
        String words = (name + " " + role).toLowerCase(Locale.ROOT);
        for (String player : new String[] {"ffmpeg", "dav1d", "opus", "libmysofa", "libdovi", "avos", "audiocompress",
                                           "deinterlace", "exoplayer", "media3", "native engine"})
        {
            if (words.contains(player))
            {
                return GROUPS[0];
            }
        }
        for (String subtitle : new String[] {"subtitle", "font", "freetype", "harfbuzz", "fribidi", "libass",
                                             "flag"})
        {
            if (words.contains(subtitle))
            {
                return GROUPS[1];
            }
        }
        for (String network : new String[] {"http", "upnp", "jcifs", "smbj", "sshj", "jsch", "sardine", "jetty",
                                            "commons-net", "retrofit", "okio", "network", "servlet", "oauth",
                                            "bcp", "bcutil", "asn-one", "file access"})
        {
            if (words.contains(network))
            {
                return GROUPS[2];
            }
        }
        for (String android : new String[] {"android tv navigation", "kotlin", "material", "desugar", "androidx",
                                            "android native", "ndk"})
        {
            if (words.contains(android))
            {
                return GROUPS[3];
            }
        }
        return GROUPS[4];
    }

    /** The services in the mock-up's order, then the rest by name. */
    static List<AboutCredits.Entry> services(List<AboutCredits.Entry> all)
    {
        List<AboutCredits.Entry> found = new ArrayList<>();
        for (AboutCredits.Entry entry : all)
        {
            if (entry.service)
            {
                found.add(entry);
            }
        }
        List<String> order = Arrays.asList(SERVICE_ORDER);
        found.sort(Comparator.comparingInt((AboutCredits.Entry e) -> {
            int at = order.indexOf(serviceName(e));
            return at < 0 ? order.size() : at;
        }).thenComparing(e -> e.name.toLowerCase(Locale.ROOT)));
        return found;
    }

    /** The NOVA Video Player entry, shown under "Built On" in Services. */
    static AboutCredits.Entry builtOn(List<AboutCredits.Entry> all)
    {
        for (AboutCredits.Entry entry : all)
        {
            if (!entry.service && entry.name.contains("NOVA Video Player"))
            {
                return entry;
            }
        }
        return null;
    }

    /** The components, grouped in GROUPS order, by name within a group. */
    static List<AboutCredits.Entry> licences(List<AboutCredits.Entry> all)
    {
        List<AboutCredits.Entry> found = new ArrayList<>();
        for (AboutCredits.Entry entry : all)
        {
            if (!entry.service)
            {
                found.add(entry);
            }
        }
        List<String> order = Arrays.asList(GROUPS);
        found.sort(Comparator.comparingInt((AboutCredits.Entry e) -> order.indexOf(group(e)))
                       .thenComparing(e -> e.name.toLowerCase(Locale.ROOT)));
        return found;
    }

    /**
     * An item's pop-up (`18b`, `19b`): the name, its words, then one QR code with a bold line saying where it leads
     * and "Back returns to the list." No buttons; Back closes it. It sits a step down and left of the list.
     */
    static Dialog popup(Context c, String title, String words, Bitmap code, String codeTitle, String codeLine)
    {
        Dialog dialog = PreviewDialog.create(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("about.popup");
        panel.setBackground(PreviewDialog.menuSurface(c));
        panel.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 16));
        TextView name = text(c, title, 16, Color.WHITE);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setTag("about.popup.title");
        panel.addView(name);
        TextView body = text(c, words, 13, SupernovaStyle.TEXT_SECONDARY);
        body.setTag("about.popup.words");
        body.setLineSpacing(dp(c, 4), 1f);
        body.setPadding(0, dp(c, 8), 0, dp(c, 14));
        panel.addView(body);
        LinearLayout codeRow = new LinearLayout(c);
        codeRow.setGravity(Gravity.CENTER_VERTICAL);
        codeRow.setFocusable(true);
        codeRow.setTag("about.popup.code");
        ImageView image = new ImageView(c);
        image.setImageBitmap(code);
        image.setContentDescription("QR code: " + codeTitle);
        image.setBackgroundColor(Color.WHITE);
        image.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
        int side = SettingsAboutPage.codeSide(c.getResources().getDisplayMetrics().heightPixels);
        codeRow.addView(image, new LinearLayout.LayoutParams(side, side));
        LinearLayout lines = new LinearLayout(c);
        lines.setOrientation(LinearLayout.VERTICAL);
        lines.setPadding(dp(c, 14), 0, 0, 0);
        TextView where = text(c, codeTitle, 12, Color.WHITE);
        where.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lines.addView(where);
        TextView how = text(c, codeLine, 12, SupernovaStyle.TEXT_SECONDARY);
        how.setPadding(0, dp(c, 6), 0, 0);
        lines.addView(how);
        codeRow.addView(lines, new LinearLayout.LayoutParams(0, -2, 1));
        panel.addView(codeRow);
        dialog.setContentView(panel);
        int width = dp(c, 430);
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setDimAmount(0f);
            WindowManager.LayoutParams at = window.getAttributes();
            at.gravity = Gravity.TOP | Gravity.RIGHT;
            at.x = dp(c, 55);
            at.y = Math.round(c.getResources().getDisplayMetrics().heightPixels * 190f / 540f);
            window.setAttributes(at);
            window.setLayout(width, panel.getMeasuredHeight());
        }
        codeRow.requestFocus();
        return dialog;
    }

    /** "themoviedb.org" from "https://www.themoviedb.org/…". Pure. */
    static String site(String url)
    {
        if (url == null)
        {
            return "";
        }
        String host = url.replaceFirst("^https?://", "");
        int slash = host.indexOf('/');
        if (slash >= 0)
        {
            host = host.substring(0, slash);
        }
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    private static TextView text(Context c, String value, int size, int colour)
    {
        TextView text = new TextView(c);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private static int dp(Context c, int value)
    {
        return SupernovaStyle.dp(c, value);
    }

    private static final java.util.regex.Pattern LIST_ITEM =
        java.util.regex.Pattern.compile("^([-*\u2022]|\\(?[0-9a-zA-Z]{1,3}[.)])\\s.*");

    /** A line drawn with dashes or equals signs under a heading. */
    private static final java.util.regex.Pattern RULE = java.util.regex.Pattern.compile("[-=*_]{4,}");

    /**
     * R139 (owner, 12 Dec): a licence file's text as paragraphs reflowed to the column: the file's hard line breaks
     * inside a paragraph become spaces; a blank line starts a new paragraph, and so does a line that starts a list
     * item ("-", "*", "1.", "(a)"). R263 (owner, 19 Dec): an indented line only carries its paragraph on; treating
     * it as a new one cut (a) to (d) short with a gap after every line. A row of dashes is dropped. Pure.
     */
    static List<String> paragraphs(String text)
    {
        List<String> paragraphs = new ArrayList<>();
        if (text == null)
        {
            return paragraphs;
        }
        StringBuilder current = new StringBuilder();
        for (String raw : text.replace("\r", "").split("\n", -1))
        {
            String line = raw.trim();
            boolean starts = line.isEmpty() || RULE.matcher(line).matches() || LIST_ITEM.matcher(line).matches();
            if (starts && current.length() > 0)
            {
                paragraphs.add(current.toString());
                current.setLength(0);
            }
            if (line.isEmpty() || RULE.matcher(line).matches())
            {
                continue;
            }
            if (current.length() > 0)
            {
                current.append(' ');
            }
            current.append(line.replaceAll("\\s{2,}", " "));
        }
        if (current.length() > 0)
        {
            paragraphs.add(current.toString());
        }
        return paragraphs;
    }
}
