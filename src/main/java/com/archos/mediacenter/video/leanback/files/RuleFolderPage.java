package com.archos.mediacenter.video.leanback.files;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.FadeBands;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.leanback.PreviewUtilityBackground;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;
import com.archos.mediacenter.video.leanback.settings.FolderChooser;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The folder picker as a page under the top bar (USERS_TAGS.md, `users-tags-v8/tv/21`): what it is for, where you are,
 * then the folders with what the library has in each; Use this folder · Open on the focused one and New folder at the
 * foot. It starts from the folders the library already uses, as only their videos can be given to anyone.
 */
public final class RuleFolderPage
{
    /** A folder that was chosen: its address as the library writes it, its own name and where it is. */
    public static final class Place
    {
        public final String address;
        public final String name;
        public final String where;

        Place(String address, String name, String where)
        {
            this.address = address;
            this.name = name;
            this.where = where;
        }
    }

    private static final ExecutorService LIST = Executors.newSingleThreadExecutor(work -> {
        Thread worker = new Thread(work, "SupernovaFolders");
        worker.setDaemon(true);
        return worker;
    });
    /** Nothing says "Looking" for a folder that opens at once. */
    static final int PATIENCE_MS = 400;

    private final Context context;
    private final Consumer<Place> chosen;
    private final Dialog dialog;
    private final FileRows rows;
    private final TextView crumb;
    private final LongColumn column;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Uri> tops;
    private final Map<String, String> drives;
    /** The folders opened to get here, the deepest last; empty on the library's own folders. */
    private final Deque<Uri> path = new ArrayDeque<>();
    private int asked;
    /** A connection's folders being chosen on its server (`refine-0158-19/tv/07`): its name; null for the library's. */
    private String server;
    private List<String> inUse = Collections.emptyList();

    private RuleFolderPage(Context context, String title, List<Uri> tops, Consumer<Place> chosen,
                           Runnable back)
    {
        this.context = context;
        this.chosen = chosen;
        this.tops = tops;
        rows = new FileRows(context);
        drives = PlaceName.drives();
        dialog = PreviewDialog.create(context, "picker");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout screen = new FrameLayout(context);
        LinearLayout page = new LinearLayout(context);
        page.setTag("folder.page");
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackground(new PreviewUtilityBackground(context));
        int side = TvLayout.sideMargin(context);
        page.setPadding(side, SupernovaStyle.dp(context, 14), side, 0);
        TextView heading = rows.text(title, 22, Color.WHITE);
        heading.setTypeface(SupernovaStyle.LABEL);
        page.addView(heading);
        crumb = rows.text("", 13.5f, FilesPage.SECOND_LINE);
        crumb.setTag("folder.page.where");
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-2, -2);
        under.topMargin = SupernovaStyle.dp(context, 4);
        under.bottomMargin = SupernovaStyle.dp(context, 18);
        page.addView(crumb, under);
        column = new LongColumn(context);
        column.setPadding(0, 0, 0, SupernovaStyle.dp(context, 24));
        ScrollView scroll = new FadeBands.List(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(column);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout.LayoutParams belowBar = new FrameLayout.LayoutParams(-1, -1);
        belowBar.topMargin = TopNavigation.barHeight(context);
        screen.addView(page, belowBar);
        dialog.setContentView(screen);
        dialog.setOnKeyListener((d, key, event) -> key == KeyEvent.KEYCODE_BACK
            && event.getAction() == KeyEvent.ACTION_UP && up());
        dialog.setOnCancelListener(left -> back.run());
    }

    /**
     * @param chosen the folder; not called when Back is pressed
     * @param back Back from the first list: nothing was chosen
     */
    public static void show(Context context, String title, Consumer<Place> chosen, Runnable back)
    {
        new RuleFolderPage(context, title, tops(context), chosen, back).show(null);
    }

    /**
     * A folder of a connection, from the folder that holds {@code near}, up as far as the server's own top.
     *
     * @param inUse the paths that are the connection's already
     */
    static void show(Context context, Uri server, String name, String near, List<String> inUse,
                     Consumer<Place> chosen, Runnable back)
    {
        RuleFolderPage page = new RuleFolderPage(context, "Connections  ›  Edit · " + name + "  ›  Choose a folder",
                                                 Collections.singletonList(server), chosen, back);
        page.server = name;
        page.inUse = inUse;
        Uri at = server;
        page.path.addLast(server);
        List<String> steps = Uri.parse(near).getPathSegments();
        for (int i = 0; i < steps.size() - 1; i++)
        {
            at = inside(at, steps.get(i));
            page.path.addLast(at);
        }
        page.show(steps.isEmpty() ? null : inside(at, steps.get(steps.size() - 1)));
    }

    private static Uri inside(Uri folder, String name)
    {
        String at = folder.toString();
        return Uri.parse((at.endsWith("/") ? at : at + "/") + Uri.encode(name) + "/");
    }

    private void show(Uri from)
    {
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setLayout(-1, -1);
        if (path.isEmpty() && tops.size() == 1)
        {
            path.addLast(tops.get(0));
        }
        open(from);
    }

    private static List<Uri> tops(Context context)
    {
        Set<String> used = new TreeSet<>(PreferenceManager.getDefaultSharedPreferences(context)
                                             .getStringSet(BrowserSelection.ROOTS, Collections.emptySet()));
        List<Uri> tops = new ArrayList<>();
        for (String root : used)
        {
            tops.add(Uri.parse(root));
        }
        return tops;
    }

    // ---- where things are, in words ----

    private static boolean local(Uri place)
    {
        return place.getScheme() == null || "file".equalsIgnoreCase(place.getScheme());
    }

    /** As the library writes its files' addresses. */
    static String address(Uri folder)
    {
        String at = local(folder) ? String.valueOf(folder.getPath()) : folder.toString();
        return at.endsWith("/") ? at : at + "/";
    }

    /** "Media Drive › TV Shows"; a server by the name it was given. */
    static String where(Context context, Uri folder, Map<String, String> drives)
    {
        if (local(folder))
        {
            return FolderChooser.label(new File(String.valueOf(folder.getPath())), drives);
        }
        String given = FilesPageData.givenName(context, folder);
        List<String> parts = new ArrayList<>();
        parts.add(given != null ? given : String.valueOf(folder.getHost()));
        parts.addAll(folder.getPathSegments());
        return String.join(" › ", parts);
    }

    /** What the library has in a folder and everything under it. */
    private static final class Held
    {
        private int videos;
        private final Set<Integer> seasons = new HashSet<>();
        private final Set<String> shows = new HashSet<>();

        void add(Entry entry)
        {
            videos++;
            if (entry.media instanceof Episode)
            {
                seasons.add(((Episode) entry.media).getSeasonNumber());
                shows.add(String.valueOf(((Episode) entry.media).getShowName()));
            }
            else
            {
                shows.add("");
            }
        }

        /** "2 seasons · 18 videos". */
        String line()
        {
            if (videos == 0)
            {
                return "Nothing from here in your library yet";
            }
            String all = videos + (videos == 1 ? " video" : " videos");
            boolean oneShow = shows.size() == 1 && !shows.contains("");
            return oneShow ? seasons.size() + (seasons.size() == 1 ? " season · " : " seasons · ") + all : all;
        }
    }

    /** Each folder's line, in their order: one look through the library, however many folders there are. */
    static List<String> lines(Snapshot library, List<FoldersPicker.Folder> folders)
    {
        Map<String, Held> held = new HashMap<>();
        for (FoldersPicker.Folder folder : folders)
        {
            held.put(address(folder.place), new Held());
        }
        for (Entry entry : library == null ? Collections.<Entry>emptyList() : library.technical)
        {
            String path = entry.path == null ? "" : entry.path;
            for (int end = path.lastIndexOf('/'); end > 0; end = path.lastIndexOf('/', end - 1))
            {
                Held folder = held.get(path.substring(0, end + 1));
                if (folder != null)
                {
                    folder.add(entry);
                }
            }
        }
        List<String> lines = new ArrayList<>();
        for (FoldersPicker.Folder folder : folders)
        {
            lines.add(held.get(address(folder.place)).line());
        }
        return lines;
    }

    private static String name(Uri folder, String where)
    {
        String last = folder.getLastPathSegment();
        return last == null || last.isEmpty() ? where : where.substring(where.lastIndexOf(" › ") < 0 ? 0
                                                                            : where.lastIndexOf(" › ") + 3);
    }

    // ---- the list ----

    /** Back inside a folder goes up one; on the first list it closes the page. */
    private boolean up()
    {
        if (path.size() <= (tops.size() == 1 ? 1 : 0))
        {
            return false;
        }
        Uri from = path.removeLast();
        open(from);
        return true;
    }

    private void open(Uri from)
    {
        int now = ++asked;
        Uri at = path.peekLast();
        crumb.setText(server != null ? "On " + server + ": " + ConnectionFolders.plain(at) : at == null ? "The folders your library uses" : where(context, at, drives));
        main.postDelayed(() -> {
            if (now == asked && dialog.isShowing())
            {
                column.removeAllViews();
                note("Looking for folders…");
            }
        }, PATIENCE_MS);
        LIST.execute(() -> {
            List<FoldersPicker.Folder> found = at == null ? library() : FoldersPicker.folders(at);
            Snapshot cached = PreviewLibraryLoader.memoryCache();
            Snapshot whole = cached == null || cached.whole == null ? cached : cached.whole;
            List<String> lines = lines(whole, found == null ? Collections.emptyList() : found);
            main.post(() -> {
                if (now == asked && dialog.isShowing())
                {
                    asked++;
                    list(at, found, lines, from);
                }
            });
        });
    }

    private List<FoldersPicker.Folder> library()
    {
        List<FoldersPicker.Folder> all = new ArrayList<>();
        for (Uri top : tops)
        {
            all.add(new FoldersPicker.Folder(where(context, top, drives), top));
        }
        return all;
    }

    private void list(Uri at, List<FoldersPicker.Folder> folders, List<String> lines, Uri from)
    {
        column.removeAllViews();
        if (folders == null)
        {
            note("This folder can’t be opened just now.");
        }
        else if (folders.isEmpty())
        {
            note(at == null ? "Your library has no folders yet. Add some in Files." : "There are no folders in here.");
        }
        boolean making = at != null && local(at) && folders != null;
        View wanted = null;
        if (folders != null && !folders.isEmpty())
        {
            int start = 0;
            for (int i = 0; from != null && i < folders.size(); i++)
            {
                start = address(from).equals(address(folders.get(i).place)) ? i : start;
            }
            View[] stand = {null};
            int on = start;
            column.show(folders.size(), start, index -> {
                row(folders.get(index), lines.get(index));
                stand[0] = index == on ? column.getChildAt(column.placed() - 1) : stand[0];
                if (making && index == folders.size() - 1)
                {
                    newFolder(new File(String.valueOf(at.getPath())));
                }
            });
            wanted = stand[0];
        }
        else if (making)
        {
            wanted = newFolder(new File(String.valueOf(at.getPath())));
        }
        if (wanted == null)
        {
            // Nothing to press here; Back still leads up or out.
            column.setFocusable(true);
            wanted = column;
        }
        wanted.requestFocus();
    }

    private void row(FoldersPicker.Folder folder, String line)
    {
        FileRows.Action use = new FileRows.Action("Use this folder", "check", () -> use(folder.place));
        FileRows.Action open = new FileRows.Action("Open", "folder", () -> {
            path.addLast(folder.place);
            open(null);
        });
        if (server == null)
        {
            rows.actionRow(column, "folder", folder.name, line, null, Arrays.asList(use, open), true);
            return;
        }
        boolean already = inUse.contains(ConnectionFolders.plain(folder.place));
        rows.actionRow(column, "folder", folder.name, line, already ? "In this connection" : null,
                       already ? Collections.singletonList(open) : Arrays.asList(open, use), true);
    }

    private void note(String words)
    {
        TextView note = rows.text(words, 14, FilesPage.SECOND_LINE);
        note.setTag("folder.page.note");
        column.addView(note);
    }

    private void use(Uri folder)
    {
        String where = where(context, folder, drives);
        String name = name(folder, where);
        int last = where.lastIndexOf(" › ");
        dialog.dismiss();
        chosen.accept(new Place(address(folder), name, last < 0 ? "" : where.substring(0, last)));
    }

    private View newFolder(File at)
    {
        TextView button = rows.text("New folder", 14, Color.WHITE);
        button.setTag("folder.page.new");
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.STANDARD);
        SupernovaStyle.applyPlainButton(button);
        PreviewIcon.apply(button, "folder-plus", 14);
        int side = SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        button.setOnClickListener(pressed -> PreviewTextInput.show(context, "New folder", "", 60, typed -> {
            String clean = typed == null ? "" : typed.trim().replace('/', ' ');
            File made = new File(at, clean);
            if (!clean.isEmpty() && (made.isDirectory() || made.mkdirs()))
            {
                open(Uri.fromFile(made));
            }
            else if (!clean.isEmpty())
            {
                PreviewDialog.message(context, "New folder", "This folder could not be made here.", false,
                                      new String[] {"Close"}, 0, index -> {
                                      });
            }
        }));
        LinearLayout.LayoutParams size =
            new LinearLayout.LayoutParams(-2, SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        size.topMargin = SupernovaStyle.dp(context, 14);
        column.addView(button, size);
        return button;
    }
}
