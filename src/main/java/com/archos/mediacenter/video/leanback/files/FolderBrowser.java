package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.leanback.HeadingReveal;
import com.archos.mediacenter.video.leanback.TitleOrder;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.settings.OpenBackup;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.player.LoginCheck;
import com.archos.mediacenter.video.transfers.NewCopy;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediaprovider.ArchosMediaFile;
import com.squareup.picasso.Picasso;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Browsing a drive, folder or connection inside Files (page sheet docs/design/pages/FILES.md, "Browsing"): the
 * breadcrumb under the tab (a signpost, not focusable), the toolbar on the right (Grid / List · Sort · Order ·
 * Videos only / All files), then the folders and files, List by default (F5). OK opens a folder or plays a file;
 * long-press (or Menu) opens the item's menu beside it (F16); Back goes up one level. Focus never leaves the page
 * while a folder loads (F9), and coming back lands on the item you left (F11).
 */
public final class FolderBrowser extends LinearLayout
{
    /** What OK on a file does: play it (from its library entry when it has one). */
    public interface Opener
    {
        void open(MetaFile2 file, Base inLibrary);
    }

    /** What a file's menu does that needs the hosting page: its Details page, its Fix match page. */
    public interface Actions
    {
        void details(Base item);

        void fixMatch(Base item);
    }

    /** The three sorts (F25): Name · Date modified · Size. */
    static final String[] SORTS = {"Name", "Date modified", "Size"};
    static final String[] SORT_ICONS = {"title", "date", "size"};
    static final int BY_NAME = 0;
    static final int BY_DATE = 1;
    static final int BY_SIZE = 2;

    private static final ExecutorService LIST = Executors.newSingleThreadExecutor();
    private static final int COLUMNS = 4;
    private static final int ROW_HEIGHT_DP = 52;
    private static final String PREFS = "files_browse_";

    private final Deque<Uri> path = new ArrayDeque<>();
    private final Deque<String> names = new ArrayDeque<>();
    private final Map<String, Base> library = new HashMap<>();
    private final List<Base> libraryItems = new ArrayList<>();
    /**
     * R158 + R164 (owner, 12 Dec): the library's videos under each folder (any depth), worked out once when the
     * library arrives. Each row used to walk the whole library three times on the drawing thread (1 s freezes).
     */
    private final Map<String, List<Base>> heldBy = new HashMap<>();
    private final TextView crumb;
    private final TextView viewButton;
    private final TextView sortButton;
    private final TextView orderButton;
    private final TextView filterButton;
    private final View holder;
    private final LongColumn items;
    private final ScrollView scroll;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Opener opener;
    private final Runnable leave;
    private final SharedPreferences preferences;
    private Actions actions = new Actions()
    {
        @Override
        public void details(Base item)
        {
        }

        @Override
        public void fixMatch(Base item)
        {
        }
    };
    /** Opens the login of the connection this folder is on (#392). */
    private Consumer<Uri> login = folder -> { };
    private List<MetaFile2> listed = new ArrayList<>();
    private boolean grid;
    private int sort;
    private boolean reversed;
    private boolean allFiles;
    private int generation;
    /** The item to focus once the folder is shown: the folder just left, or the file just played. */
    private String focusName;

    /** Files › Transfers: "Copy to this device" and the pills of what is on its way. */
    private final CopyMenu copies;
    private final Runnable repill = this::repill;
    /** The files on their way to this device when the rows were last drawn or their pills last changed. */
    private Map<String, Transfer> underWay = new HashMap<>();
    private final AtomicBoolean repillAsked = new AtomicBoolean();
    /** The pills on the page by their file's name, so nobody looks for one through every row (R339). */
    private final Map<String, TextView> pills = new HashMap<>();
    /** Told of every step of every copy, on any thread: the pills change a few times a second at most. */
    private final Runnable copiesChanged = () -> {
        if (!repillAsked.getAndSet(true))
        {
            main.postDelayed(repill, 250);
        }
    };

    public FolderBrowser(Context context, Opener opener, Runnable leave)
    {
        super(context);
        copies = new CopyMenu(context);
        this.opener = opener;
        this.leave = leave;
        preferences = PreferenceManager.getDefaultSharedPreferences(context);
        grid = preferences.getBoolean(PREFS + "grid", false);
        sort = Math.max(0, Math.min(2, preferences.getInt(PREFS + "sort", BY_NAME)));
        reversed = preferences.getBoolean(PREFS + "reversed", false);
        allFiles = preferences.getBoolean(PREFS + "all", false);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        int side = TvLayout.sideMargin(getContext());
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(side, 0, side, 0);
        crumb = text("", 16, SupernovaStyle.TEXT_SECONDARY);
        crumb.setSingleLine(true);
        crumb.setEllipsize(TextUtils.TruncateAt.START);
        crumb.setFocusable(false);
        header.addView(crumb, new LayoutParams(0, -2, 1));
        holder = new View(context);
        holder.setFocusable(false);
        header.addView(holder, new LayoutParams(1, 1));
        viewButton = button("grid", "Grid", () -> {
            grid = !grid;
            preferences.edit().putBoolean(PREFS + "grid", grid).apply();
            rememberFocused();
            render();
        });
        header.addView(viewButton, gap());
        sortButton = button("sort", "Sort: Name", this::openSortMenu);
        header.addView(sortButton, gap());
        orderButton = button("order", "A → Z", () -> {
            reversed = !reversed;
            preferences.edit().putBoolean(PREFS + "reversed", reversed).apply();
            rememberFocused();
            render();
        });
        header.addView(orderButton, gap());
        filterButton = button(allFiles ? "files-stack" : "film", "Videos only", () -> {
            allFiles = !allFiles;
            preferences.edit().putBoolean(PREFS + "all", allFiles).apply();
            rememberFocused();
            render();
        });
        header.addView(filterButton, gap());
        LayoutParams headerSize = new LayoutParams(-1, -2);
        headerSize.topMargin = dp(18);
        headerSize.bottomMargin = dp(10);
        addView(header, headerSize);
        FrameLayout frame = new FrameLayout(context);
        frame.setClipChildren(false);
        scroll = new BelowBarScroll(context);
        HeadingReveal.watch(scroll);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        items = new LongColumn(context);
        items.setClipChildren(false);
        items.setClipToPadding(false);
        items.setPadding(side, dp(8), side, dp(24));
        scroll.addView(items);
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        frame.addView(new ScrollArrows(context, scroll, side), new FrameLayout.LayoutParams(-1, -1));
        addView(frame, new LayoutParams(-1, 0, 1));
        labels();
    }

    public void setActions(Actions latest)
    {
        if (latest != null)
        {
            actions = latest;
        }
    }

    void setLogin(Consumer<Uri> opensIt)
    {
        login = opensIt;
    }

    void setDrives(Map<String, String> drives)
    {
        copies.setDrives(drives);
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        copies.queue().listen(copiesChanged);
    }

    @Override
    protected void onDetachedFromWindow()
    {
        copies.queue().stopListening(copiesChanged);
        main.removeCallbacks(repill);
        repillAsked.set(false);
        super.onDetachedFromWindow();
    }

    /** A copy got further, began or ended: only the pills' words change (RULES §7). */
    private void repill()
    {
        repillAsked.set(false);
        underWay = copies.queue().underWay();
        for (MetaFile2 file : listed)
        {
            TextView status = pills.get(file.getName());
            boolean titled = file.isDirectory() || video(file);
            if (status == null || !titled || !NewCopy.canCopy(file.getUri()))
            {
                continue;
            }
            boolean isIn = file.isDirectory() ? !inside(file).isEmpty() : inLibrary(file) != null;
            String words = pillOf(file, isIn || addedNow.contains(key(file.getUri().toString())));
            if (!words.contentEquals(status.getText()))
            {
                status.setText(words);
            }
        }
    }

    /** What an item's pill says: its copy while one is on its way, else where it stands with the library. */
    private String pillOf(MetaFile2 file, boolean isIn)
    {
        String copying = CopyMenu.pill(file.getUri(), file.isDirectory(), underWay);
        return copying != null ? copying : pill(isIn, excluded(file));
    }

    /** The library's videos, so each item can say In library / Not added and show its artwork. */
    public void setLibrary(List<Base> media)
    {
        library.clear();
        libraryItems.clear();
        heldBy.clear();
        for (Base item : media)
        {
            if (item instanceof Video && ((Video) item).getFilePath() != null)
            {
                String filePath = ((Video) item).getFilePath();
                library.put(key(filePath), item);
                if (filePath.contains("://"))
                {
                    library.put(key(Uri.parse(filePath).getPath()), item);
                }
                libraryItems.add(item);
                hold(item, key(filePath));
                if (filePath.contains("://"))
                {
                    hold(item, key(Uri.parse(filePath).getPath()));
                }
            }
        }
    }

    /** Adds the video to every folder above it; once per folder even when two spellings meet. */
    private void hold(Base item, String filePath)
    {
        for (int slashAt = filePath.lastIndexOf('/'); slashAt > 0; slashAt = filePath.lastIndexOf('/', slashAt - 1))
        {
            List<Base> held = heldBy.computeIfAbsent(filePath.substring(0, slashAt + 1), folder -> new ArrayList<>());
            if (held.isEmpty() || held.get(held.size() - 1) != item)
            {
                held.add(item);
            }
        }
    }

    /** Starts at a storage's top folder. */
    public void start(Uri root, String name)
    {
        path.clear();
        names.clear();
        enter(root, name);
    }

    /** Back: up one folder; false when already at the top (the caller then leaves the browser). */
    public boolean up()
    {
        if (path.size() <= 1)
        {
            return false;
        }
        path.pop();
        focusName = names.pop();
        load();
        return true;
    }

    /** The breadcrumb's words, for tests and the spoken name. */
    public String crumb()
    {
        return crumb.getText().toString();
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, android.graphics.Rect previouslyFocusedRect)
    {
        View target = focusName == null ? null : items.findViewWithTag(itemTag(focusName));
        if (target == null)
        {
            target = firstItem();
        }
        if (target != null && target.requestFocus())
        {
            return true;
        }
        if (loading)
        {
            // Asked for focus while the folder is still being read: hold it, and give it to the first item
            // once the folder is shown (never the toolbar, never the top bar).
            holder.setFocusable(true);
            holder.setFocusableInTouchMode(true);
            return holder.requestFocus();
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    private boolean loading;

    private void enter(Uri folder, String name)
    {
        path.push(folder);
        names.push(name);
        focusName = null;
        load();
    }

    private void load()
    {
        int asked = ++generation;
        Uri folder = path.peek();
        crumb.setText(crumbText());
        // Hold focus on the page while the folder is read, so it never jumps to the top bar (F9, F10).
        boolean parked = park();
        String key = folder == null ? "" : folder.toString();
        List<MetaFile2> known = LISTINGS.get(key);
        if (known != null)
        {
            // R159 (owner, 12 Dec): a folder seen before is shown at once as it was, never rebuilt from blank; the
            // fresh listing below only redraws it if something changed.
            loading = false;
            listed = known;
            render();
            unpark(parked || holder.isFocused());
        }
        else
        {
            loading = true;
            items.removeAllViews();
            // FL2 (owner, 18 Nov 2026): the placeholder cards are back while a folder is read: outlines at once,
            // the real cards take their place as the folder arrives.
            placeholders();
        }
        boolean top = path.size() == 1;
        LIST.submit(() -> {
            List<MetaFile2> files;
            boolean signIn = false;
            boolean stranger = false;
            try
            {
                files = new ArrayList<>(RawListerFactoryWithUpnp.getRawListerForUrl(folder).getFileList());
            }
            catch (Exception failed)
            {
                files = null;
                stranger = AnotherKey.shown(failed);
                signIn = !stranger && LoginCheck.wanted(getContext(), folder, top, failed);
            }
            List<MetaFile2> result = files;
            boolean asksLogin = signIn;
            boolean anotherKey = stranger;
            main.post(() -> {
                if (asked != generation)
                {
                    return;
                }
                loading = false;
                boolean holding = parked || holder.isFocused();
                if (result == null)
                {
                    // R486: a folder seen before is on the page, with the remote in it; taken away from under it, the
                    // remote fell on the tabs, and another tab opened.
                    holding |= park();
                    if (anotherKey)
                    {
                        showedAnotherKey(folder);
                    }
                    else
                    {
                        unopened(asksLogin);
                    }
                    unpark(holding);
                    return;
                }
                LISTINGS.put(key, result);
                if (known != null && sameListing(known, result))
                {
                    return;
                }
                if (known != null)
                {
                    rememberFocused();
                }
                listed = result;
                render();
                unpark(holding);
            });
        });
    }

    /** Says why there is nothing here, with the way in when only the login is missing (#392). */
    private void unopened(boolean asksLogin)
    {
        items.removeAllViews();
        String why = asksLogin ? LoginCheck.words(connection()) : "This folder can't be opened right now";
        items.addView(text(why, 15, SupernovaStyle.TEXT_SECONDARY));
        if (!asksLogin)
        {
            return;
        }
        Uri root = path.peekLast();
        offer("files.folder.log-in", button("people", "Log in", () -> login.accept(root)));
    }

    /** The server isn't the one it was: only the person at the remote can say that this is right. */
    private void showedAnotherKey(Uri folder)
    {
        items.removeAllViews();
        items.addView(text(AnotherKey.words(connection()), 15, SupernovaStyle.TEXT_SECONDARY));
        items.addView(text(AnotherKey.WHY, 13, SupernovaStyle.TEXT_SECONDARY));
        offer("files.folder.trust", button("check", "It's still my server", () -> LIST.submit(() -> {
            AnotherKey.trust(folder);
            main.post(this::load);
        })));
    }

    private String connection()
    {
        String name = names.peekLast();
        // One of a connection's several folders: its name is the connection's.
        return name.startsWith("/") ? PlaceName.within(getContext(), path.peekLast()) : name;
    }

    /** What can be done about a folder that didn't open. */
    private void offer(String tag, TextView button)
    {
        button.setTag(tag);
        LayoutParams below = gap();
        below.leftMargin = 0;
        below.topMargin = dp(12);
        items.addView(button, below);
    }

    /** R159: the last folders listed, kept so a return or a re-entry shows them at once. */
    private static final Map<String, List<MetaFile2>> LISTINGS =
        java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<String, List<MetaFile2>>(32, 0.75f, true)
        {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, List<MetaFile2>> eldest)
            {
                return size() > 24;
            }
        });

    /** True when two listings hold the same names in the same order (a recount never redraws an unchanged one). */
    static boolean sameListing(List<MetaFile2> before, List<MetaFile2> after)
    {
        if (before.size() != after.size())
        {
            return false;
        }
        for (int index = 0; index < before.size(); index++)
        {
            MetaFile2 a = before.get(index);
            MetaFile2 b = after.get(index);
            if (!String.valueOf(a.getName()).equals(String.valueOf(b.getName())) || a.isDirectory() != b.isDirectory())
            {
                return false;
            }
        }
        return true;
    }

    private boolean park()
    {
        View focus = findFocus();
        if (focus == null || focus == holder || !FilesPage.isInside(items, focus))
        {
            return holder.isFocused();
        }
        holder.setFocusable(true);
        holder.setFocusableInTouchMode(true);
        holder.requestFocus();
        return true;
    }

    private void unpark(boolean parked)
    {
        if (!parked)
        {
            return;
        }
        View target = focusName == null ? null : items.findViewWithTag(itemTag(focusName));
        if (target == null)
        {
            target = firstItem();
        }
        if (target != null)
        {
            target.requestFocus();
        }
        else
        {
            viewButton.requestFocus();
        }
        holder.setFocusable(false);
    }

    private View firstItem()
    {
        return findFocusable(items);
    }

    private static View findFocusable(View view)
    {
        if (view.isFocusable() && view.getVisibility() == VISIBLE)
        {
            return view;
        }
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++)
            {
                View match = findFocusable(group.getChildAt(index));
                if (match != null)
                {
                    return match;
                }
            }
        }
        return null;
    }

    private void rememberFocused()
    {
        View focus = findFocus();
        if (focus != null && focus.getTag() instanceof String && ((String) focus.getTag()).startsWith(ITEM))
        {
            focusName = ((String) focus.getTag()).substring(ITEM.length());
        }
    }

    private String crumbText()
    {
        List<String> parts = new ArrayList<>(names);
        java.util.Collections.reverse(parts);
        return TextUtils.join("  ›  ", parts);
    }

    /** The toolbar's words follow the state (F5, F25): Grid / List shows the other view. */
    private void labels()
    {
        viewButton.setText(grid ? "List" : "Grid");
        PreviewIcon.apply(viewButton, grid ? "list" : "grid", 14);
        sortButton.setText("Sort: " + SORTS[sort] + "  ▾");
        orderButton.setText(orderLabel(sort, reversed));
        filterButton.setText(allFiles ? "All files" : "Videos only");
        // P108 (owner, 6 Dec; FILES.md): each state its own icon, a film strip or stacked files (never the funnel),
        // and the button as wide as its longer words in both states, so nothing beside it moves (RULES §7).
        PreviewIcon.apply(filterButton, allFiles ? "files-stack" : "film", 14);
        filterButton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        filterButton.setMinWidth(widest(filterButton, "Videos only", "All files"));
        for (TextView button : new TextView[] {viewButton, sortButton, orderButton, filterButton})
        {
            SupernovaStyle.tintIcons(button);
        }
    }

    /** The button's width with the longest of these words: padding, icon, the gap and the words. */
    static int widest(TextView button, String... words)
    {
        float longest = 0;
        for (String word : words)
            longest = Math.max(longest, button.getPaint().measureText(word));
        android.graphics.drawable.Drawable[] icons = button.getCompoundDrawablesRelative();
        if (icons[0] == null)
            icons = button.getCompoundDrawables();
        int icon = icons[0] == null ? 0 : icons[0].getBounds().width() + button.getCompoundDrawablePadding();
        return (int) Math.ceil(longest) + icon + button.getPaddingLeft() + button.getPaddingRight();
    }

    /** Order's words follow the sort (F25): A → Z / Z → A, Newest / Oldest first, Largest / Smallest first. */
    static String orderLabel(int sort, boolean reversed)
    {
        if (sort == BY_DATE)
        {
            return reversed ? "Oldest first" : "Newest first";
        }
        if (sort == BY_SIZE)
        {
            return reversed ? "Smallest first" : "Largest first";
        }
        return reversed ? "Z → A" : "A → Z";
    }

    private void openSortMenu()
    {
        PreviewDialog.menu(getContext(), sortButton, "Sort", SORTS, SORT_ICONS, sort, choice -> {
            if (choice == sort)
            {
                return;
            }
            sort = choice;
            reversed = false;
            preferences.edit().putInt(PREFS + "sort", sort).putBoolean(PREFS + "reversed", false).apply();
            rememberFocused();
            render();
            sortButton.requestFocus();
        });
    }

    /** Folders always first (F6); then by the sort and order chosen. Pure, for tests. */
    static int compare(MetaFile2 a, MetaFile2 b, int sort, boolean reversed)
    {
        if (a.isDirectory() != b.isDirectory())
        {
            return a.isDirectory() ? -1 : 1;
        }
        int result;
        if (sort == BY_DATE)
        {
            result = Long.compare(b.lastModified(), a.lastModified());
        }
        else if (sort == BY_SIZE && !a.isDirectory())
        {
            result = Long.compare(b.length(), a.length());
        }
        else
        {
            result = TitleOrder.BY_NAME.compare(a.getName(), b.getName());
        }
        return reversed ? -result : result;
    }

    private void render()
    {
        underWay = copies.queue().underWay();
        labels();
        List<MetaFile2> shown = new ArrayList<>();
        for (MetaFile2 file : listed)
        {
            if (file.getName() == null || file.getName().startsWith("."))
            {
                continue;
            }
            if (file.isDirectory() || allFiles || video(file))
            {
                shown.add(file);
            }
        }
        shown.sort((a, b) -> compare(a, b, sort, reversed));
        boolean hadFocus = FilesPage.isInside(items, findFocus());
        if (hadFocus)
        {
            park();
        }
        items.removeAllViews();
        if (shown.isEmpty())
        {
            // FILES.md (tv/08): a folder with no videos says so, with Show all files.
            items.addView(text(allFiles ? "This folder is empty" : "No videos in this folder", 15,
                               SupernovaStyle.TEXT_SECONDARY));
            if (!allFiles)
            {
                TextView showAll = button("filter", "Show all files", () -> {
                    allFiles = true;
                    preferences.edit().putBoolean(PREFS + "all", true).apply();
                    labels();
                    render();
                });
                showAll.setTag("files.empty.show-all");
                items.addView(showAll);
                if (hadFocus)
                {
                    showAll.requestFocus();
                    return;
                }
            }
            if (hadFocus)
            {
                unpark(true);
            }
            return;
        }
        pills.clear();
        int start = focusName == null ? 0 : named(shown, focusName);
        if (grid)
        {
            items.show((shown.size() + COLUMNS - 1) / COLUMNS, start / COLUMNS, line -> gridRow(shown, line * COLUMNS));
        }
        else
        {
            items.show(shown.size(), start, index -> lineAndRow(shown.get(index), index > 0));
        }
        if (hadFocus)
        {
            unpark(true);
        }
        countFolders(shown);
    }

    /** Where the item of this name stands, or 0: the list starts from its first row. */
    private static int named(List<MetaFile2> shown, String name)
    {
        for (int index = 0; index < shown.size(); index++)
        {
            if (name.equals(shown.get(index).getName()))
            {
                return index;
            }
        }
        return 0;
    }

    private void lineAndRow(MetaFile2 file, boolean lined)
    {
        if (lined)
        {
            View line = new View(getContext());
            line.setBackgroundColor(FilesPage.LINE);
            items.addView(line, new LayoutParams(-1, Math.max(1, dp(1))));
        }
        items.addView(listRow(file), new LayoutParams(-1, dp(ROW_HEIGHT_DP)));
    }

    /** Two rows of outline cards (grid) or four outline rows (list), nothing to focus. */
    private void placeholders()
    {
        items.setContentDescription("Looking in this folder");
        for (int line = 0; line < (grid ? 2 : 4); line++)
        {
            LinearLayout row = new LinearLayout(getContext());
            row.setTag("files.placeholder");
            LayoutParams rowSize = new LayoutParams(-1, grid ? -2 : dp(ROW_HEIGHT_DP));
            rowSize.bottomMargin = grid ? dp(22) : dp(6);
            items.addView(row, rowSize);
            for (int index = 0; index < (grid ? COLUMNS : 1); index++)
            {
                View card = new View(getContext())
                {
                    @Override
                    protected void onMeasure(int w, int h)
                    {
                        int width = MeasureSpec.getSize(w);
                        int height = grid ? Math.round(width * 9f / 16f) : MeasureSpec.getSize(h);
                        setMeasuredDimension(width, height);
                    }
                };
                GradientDrawable outline = new GradientDrawable();
                outline.setCornerRadius(dp(8));
                outline.setColor(0x0FFFFFFF);
                outline.setStroke(Math.max(1, dp(1)), 0x33FFFFFF);
                card.setBackground(outline);
                card.setFocusable(false);
                card.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                LayoutParams cardSize = new LayoutParams(0, grid ? -2 : -1, 1);
                if (index > 0)
                {
                    cardSize.leftMargin = dp(22);
                }
                row.addView(card, cardSize);
            }
        }
    }

    /** One line of cards; the last is filled up, so its cards are as wide as the others. */
    private void gridRow(List<MetaFile2> shown, int from)
    {
        LinearLayout row = new LinearLayout(getContext());
        row.setClipChildren(false);
        LayoutParams rowSize = new LayoutParams(-1, -2);
        rowSize.bottomMargin = dp(22);
        items.addView(row, rowSize);
        for (int index = from; index < from + COLUMNS; index++)
        {
            boolean card = index < shown.size();
            LayoutParams cardSize = new LayoutParams(0, card ? -2 : 1, 1);
            if (index > from)
            {
                cardSize.leftMargin = dp(22);
            }
            row.addView(card ? card(shown.get(index)) : new View(getContext()), cardSize);
        }
    }

    private static final String ITEM = "files.item:";

    public static String itemTag(String name)
    {
        return ITEM + name;
    }

    private Base inLibrary(MetaFile2 file)
    {
        if (file.isDirectory())
        {
            return null;
        }
        Base found = library.get(key(file.getUri().toString()));
        return found != null ? found : library.get(key(file.getUri().getPath()));
    }

    /** Library videos inside a folder (any depth). */
    private List<Base> inside(MetaFile2 folder)
    {
        List<Base> whole = heldBy.get(slash(key(folder.getUri().toString())));
        List<Base> plain = heldBy.get(slash(key(folder.getUri().getPath())));
        if (whole == null)
        {
            return plain == null ? new ArrayList<>() : plain;
        }
        if (plain == null || plain == whole)
        {
            return whole;
        }
        List<Base> both = new ArrayList<>(whole);
        for (Base item : plain)
        {
            if (!both.contains(item))
            {
                both.add(item);
            }
        }
        return both;
    }

    private static String slash(String value)
    {
        return value.endsWith("/") ? value : value + "/";
    }

    private boolean excluded(MetaFile2 file)
    {
        return LibraryChanges.excluded(getContext(), file.getUri());
    }

    /** The pill (F20, F23): In library · Excluded · Not added. Pure, for tests. */
    static String pill(boolean inLibrary, boolean excluded)
    {
        if (excluded)
        {
            return "Excluded";
        }
        return inLibrary ? "In library" : "Not added";
    }

    /** A file's second line (F20): "2024 · 14.2 GB"; the size alone when the year is unknown. */
    static String fileLine(int year, String size)
    {
        if (year > 0 && size != null && !size.isEmpty())
        {
            return year + " · " + size;
        }
        if (year > 0)
        {
            return String.valueOf(year);
        }
        return size == null || size.isEmpty() ? "Video" : size;
    }

    /** A folder holding one title: every video in it is the same film or episodes of the same show. */
    static boolean oneTitle(List<Base> held)
    {
        java.util.Set<String> titles = new java.util.HashSet<>();
        for (Base item : held)
        {
            if (item instanceof com.archos.mediacenter.video.browser.adapters.object.Episode)
            {
                titles.add("show:" + ((com.archos.mediacenter.video.browser.adapters.object.Episode) item).getShowName());
            }
            else if (item instanceof com.archos.mediacenter.video.browser.adapters.object.Movie)
            {
                titles.add("movie:" + ((com.archos.mediacenter.video.browser.adapters.object.Movie) item).getOnlineId());
            }
            else
            {
                return false;
            }
        }
        return titles.size() == 1;
    }

    /** "Folder · 31 videos · 48.6 GB" (FILES.md); the size from the library at once for folders in it. */
    static String folderLine(int videos, String size)
    {
        String line = folderLine(videos);
        return videos > 0 && size != null && !size.isEmpty() ? line + " · " + size : line;
    }

    /** A folder's second line (F23): "Folder · 86 videos"; just "Folder" while counting or when there are none. */
    static String folderLine(int videos)
    {
        if (videos <= 0)
        {
            return "Folder";
        }
        return "Folder · " + String.format(Locale.UK, "%,d", videos) + (videos == 1 ? " video" : " videos");
    }

    private String secondLine(MetaFile2 file, Base inLibrary)
    {
        if (file.isDirectory())
        {
            List<Base> held = inside(file);
            long bytes = 0;
            for (Base item : held)
            {
                bytes += Math.max(0, ((Video) item).getSize());
            }
            if (held.isEmpty() && "file".equals(file.getUri().getScheme()))
            {
                long[] counted = DISK_COUNTS.get(file.getUri().getPath());
                if (counted != null)
                {
                    return folderLine((int) counted[0], size(counted[1]));
                }
            }
            return folderLine(held.size(), size(bytes));
        }
        long bytes = file.length();
        String size = bytes > 0 ? android.text.format.Formatter.formatShortFileSize(getContext(), bytes) : "";
        int year = inLibrary instanceof com.archos.mediacenter.video.browser.adapters.object.Movie
            ? ((com.archos.mediacenter.video.browser.adapters.object.Movie) inLibrary).getYear() : 0;
        return fileLine(year, size);
    }

    private String title(MetaFile2 file, Base inLibrary)
    {
        if (inLibrary instanceof com.archos.mediacenter.video.browser.adapters.object.Episode)
        {
            return inLibrary.getName();
        }
        return inLibrary != null && inLibrary.getName() != null ? inLibrary.getName() : file.getName();
    }

    private View listRow(MetaFile2 file)
    {
        Context context = getContext();
        Base inLibrary = inLibrary(file);
        boolean folder = file.isDirectory();
        long[] backup = backup(file);
        boolean playable = folder || video(file) || backup != null;
        boolean isIn = folder ? !inside(file).isEmpty() : inLibrary != null;
        isIn = isIn || addedNow.contains(key(file.getUri().toString()));
        String pill = backup != null ? "Backup" : playable ? pillOf(file, isIn) : null;
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(playable);
        row.setFocusableInTouchMode(playable);
        row.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        row.setTag(itemTag(file.getName()));
        int pad = dp(20);
        row.setPadding(pad, 0, pad, 0);
        TextView mark = new TextView(context);
        PreviewIcon.apply(mark, folder ? "folder" : backup != null ? "save" : playable ? "film" : "file", 16);
        row.addView(mark, new LayoutParams(dp(36), -2));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        TextView name = text(title(file, inLibrary), 18, Color.WHITE);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        String secondWords = backup != null ? OpenBackup.line(backup[0], backup[1])
            : playable ? secondLine(file, inLibrary) : "Not a video";
        TextView second = text(secondWords, 13.5f, FilesPage.SECOND_LINE);
        second.setSingleLine(true);
        second.setTag(SECOND + file.getName());
        words.addView(name);
        words.addView(second);
        // R155 (owner, 12 Dec; files-0158-25/tv/1): the pill sits in a fixed column straight after the name block,
        // so pills line up; the focused folder's buttons go on the right.
        row.addView(words, new LayoutParams(dp(WORDS_DP), -2));
        TextView status = text(pill == null ? "" : pill, 13.5f, Color.WHITE);
        status.setGravity(Gravity.CENTER);
        status.setTag(PILL + file.getName());
        pills.put(file.getName(), status);
        status.setVisibility(pill == null ? INVISIBLE : VISIBLE);
        LayoutParams pillSize = new LayoutParams(dp(PILL_DP), dp(24));
        pillSize.leftMargin = dp(16);
        row.addView(status, pillSize);
        row.addView(new View(context), new LayoutParams(0, 1, 1));
        List<String> labels = backup != null ? backupButtons()
            : !playable ? new ArrayList<>()
            : rowButtons(folder, folder ? isIn : inLibrary != null, excluded(file),
                         folder || inLibrary != null || NewCopy.canCopy(file.getUri()));
        List<TextView> buttons = new ArrayList<>();
        int[] chosen = {0};
        for (String label : labels)
        {
            TextView chip = text(label, 13, Color.WHITE);
            chip.setGravity(Gravity.CENTER);
            int inner = dp(SupernovaStyle.SMALL_BOX_SIDE_DP);
            chip.setPadding(inner, 0, inner, 0);
            PreviewIcon.apply(chip, menuIcon(label), 14);
            chip.setTag(BUTTON + label + ":" + file.getName());
            chip.setVisibility(GONE);
            LayoutParams size = new LayoutParams(-2, dp(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
            size.leftMargin = dp(4);
            row.addView(chip, size);
            buttons.add(chip);
        }
        // › only when OK opens a page: a folder (RULES §8); hidden while the buttons show.
        TextView chevron = text(folder ? "›" : "", 20, Color.WHITE);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LayoutParams(dp(24), -2));
        if (!playable)
        {
            row.setAlpha(0.55f);
        }
        row.setContentDescription(title(file, inLibrary) + (pill == null ? "" : ", " + pill));
        Runnable restyle = () -> {
            boolean focused = row.isFocused();
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            name.setTextColor(ink);
            second.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : FilesPage.SECOND_LINE);
            status.setTextColor(ink);
            status.setBackground(pill == null ? null : outline(ink));
            chevron.setTextColor(ink);
            chevron.setVisibility(focused && !buttons.isEmpty() ? GONE : VISIBLE);
            mark.setTextColor(ink);
            SupernovaStyle.inkIcons(mark, ink);
            row.setBackground(focused ? box(SupernovaStyle.FOCUS_FILL) : null);
            for (int index = 0; index < buttons.size(); index++)
            {
                TextView chip = buttons.get(index);
                boolean on = focused && index == chosen[0];
                int chipInk = on ? Color.WHITE : SupernovaStyle.FOCUS_TEXT;
                chip.setVisibility(focused ? VISIBLE : GONE);
                chip.setTextColor(chipInk);
                chip.setBackground(on ? box(SupernovaStyle.FOCUS_TEXT) : box(0x1F000000));
                SupernovaStyle.inkIcons(chip, chipInk);
            }
        };
        row.setOnFocusChangeListener((view, focused) -> {
            chosen[0] = 0;
            restyle.run();
        });
        restyle.run();
        wire(row, file, inLibrary);
        if (!buttons.isEmpty())
        {
            // Left and Right move between the buttons, OK presses the chosen one (RULES §7); Menu still opens the
            // menu, Up and Down still move to the next row.
            View.OnKeyListener menuKeys = menuKeys(row, file, inLibrary);
            row.setOnKeyListener((pressed, key, event) -> {
                int moved = buttonMove(key, chosen[0], buttons.size());
                if (moved != chosen[0])
                {
                    if (event.getAction() == KeyEvent.ACTION_DOWN)
                    {
                        chosen[0] = moved;
                        restyle.run();
                        // R168: moving between a row's buttons is not a dead key, though focus stays on the row.
                        com.archos.mediacenter.video.diagnostics.Diagnostics.pressUsed();
                    }
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT && chosen[0] == buttons.size() - 1)
                {
                    return true;
                }
                return menuKeys.onKey(pressed, key, event);
            });
            row.setOnClickListener(clicked -> {
                if (labels.get(chosen[0]).equals(FileRows.MORE))
                {
                    openMenu(row, file, inLibrary);
                    return;
                }
                focusName = file.getName();
                act(labels.get(chosen[0]), file, inLibrary);
            });
        }
        return row;
    }

    private static final String BUTTON = "files.button:";

    /** R157: a Supernova backup's buttons. */
    static List<String> backupButtons()
    {
        List<String> labels = new ArrayList<>();
        labels.add("Restore");
        labels.add("Details");
        return labels;
    }

    /** Local zips checked for Supernova's backup record: {made, bytes} for a backup, an empty array otherwise. */
    private static final Map<String, long[]> BACKUPS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * R157: {made, bytes} when the file is a Supernova backup, else null. The zip is opened once on the list thread,
     * never while drawing; the row is redrawn when the answer comes.
     */
    private long[] backup(MetaFile2 file)
    {
        if (file.isDirectory() || !"file".equals(file.getUri().getScheme())
            || !file.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))
        {
            return null;
        }
        String path = file.getUri().getPath();
        long[] known = BACKUPS.get(path);
        if (known != null)
        {
            return known.length == 0 ? null : known;
        }
        BACKUPS.put(path, new long[0]);
        LIST.execute(() -> {
            File zip = new File(path);
            if (OpenBackup.isBackup(zip))
            {
                BACKUPS.put(path, new long[] {zip.lastModified(), zip.length()});
                main.post(() -> redraw(file));
            }
        });
        return null;
    }
    /** The same columns as the Files page's own rows (FilesPage.WORDS_DP, PILL_DP). */
    private static final int WORDS_DP = 330;
    private static final int PILL_DP = 140;

    /**
     * R155, #331 (FILES.md): the buttons on a focused row, the two most wanted and More, which opens the whole menu. A
     * folder: Open and Exclude, or Add to library when it isn't in it, or Include when it is excluded; a file: Play and
     * Details, or Exclude / Include when the library doesn't know it. {@code more}: the menu has more than these two.
     * Pure, for tests.
     */
    static List<String> rowButtons(boolean folder, boolean inLibrary, boolean excluded, boolean more)
    {
        List<String> labels = new ArrayList<>();
        labels.add(folder ? "Open" : "Play");
        String ownPlace = folder ? "Exclude" : "Details";
        labels.add(excluded ? "Include" : inLibrary ? ownPlace : folder ? "Add to library" : "Exclude");
        if (more)
        {
            labels.add(FileRows.MORE);
        }
        return labels;
    }

    /** The button Left or Right moves to; the same one at either end. Pure, for tests. */
    static int buttonMove(int key, int current, int count)
    {
        if (key == KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return Math.max(0, current - 1);
        }
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
        {
            return Math.min(count - 1, current + 1);
        }
        return current;
    }

    private static final String SECOND = "files.second:";
    private static final String PILL = "files.pill:";

    /** OK opens or plays; long-press or Menu opens the item's menu beside it (F16). */
    private void wire(View view, MetaFile2 file, Base inLibrary)
    {
        if (!view.isFocusable())
        {
            return;
        }
        view.setOnClickListener(clicked -> {
            if (file.isDirectory())
            {
                enter(file.getUri(), file.getName());
            }
            else
            {
                focusName = file.getName();
                opener.open(file, inLibrary);
            }
        });
        view.setOnLongClickListener(pressed -> {
            openMenu(view, file, inLibrary);
            return true;
        });
        view.setOnKeyListener(menuKeys(view, file, inLibrary));
    }

    /** Menu opens the item's menu beside it (F16). */
    private View.OnKeyListener menuKeys(View view, MetaFile2 file, Base inLibrary)
    {
        return (pressed, key, event) -> {
            if (key == KeyEvent.KEYCODE_MENU && event.getAction() == KeyEvent.ACTION_UP)
            {
                openMenu(view, file, inLibrary);
                return true;
            }
            return key == KeyEvent.KEYCODE_MENU;
        };
    }

    /**
     * X2 (diagnostics, 17 Nov 2026): Scan this folder on a local folder crashed, because Android refuses a plain
     * file address in a broadcast (FileUriExposedException), even one sent to this app only. The broadcast never
     * leaves the app, so the check is relaxed for that one call and put back straight after.
     */
    public static void scanFolder(Context context, android.net.Uri uri)
    {
        if (!"file".equals(uri.getScheme()))
        {
            com.archos.mediaprovider.NetworkScanner.scanVideos(context, uri);
            return;
        }
        android.os.StrictMode.VmPolicy policy = android.os.StrictMode.getVmPolicy();
        android.os.StrictMode.setVmPolicy(new android.os.StrictMode.VmPolicy.Builder().build());
        try
        {
            com.archos.mediaprovider.NetworkScanner.scanVideos(context, uri);
        }
        finally
        {
            android.os.StrictMode.setVmPolicy(policy);
        }
    }

    /**
     * The item's menu (F16; mock-up files-review-0157-1/01). A file: Play · Details · Mark as watched · Exclude ·
     * Fix match (Details, watched and Fix match only for a library title: never offer what does nothing, RULES §10).
     * A folder: Open · Add to library · Scan this folder · Exclude.
     */
    static List<String> menuItems(boolean folder, boolean inLibrary, boolean watched)
    {
        return menuItems(folder, inLibrary, watched, false);
    }

    /**
     * FILES.md (final, 26 Nov): a folder's menu is Open · Add to library · Scan this folder · Fix match · Exclude, with
     * Add only when the folder is not in the library yet, Scan only when it is, and Fix match only on a folder holding
     * one title (a film's or a show's folder), which re-matches everything inside in one go.
     */
    static List<String> menuItems(boolean folder, boolean inLibrary, boolean watched, boolean oneTitle)
    {
        List<String> labels = new ArrayList<>();
        if (folder)
        {
            labels.add("Open");
            labels.add(inLibrary ? "Scan this folder" : "Add to library");
            if (oneTitle)
            {
                labels.add("Fix match");
            }
            labels.add("Exclude");
            return labels;
        }
        labels.add("Play");
        if (inLibrary)
        {
            labels.add("Details");
            labels.add(watched ? LibraryItemMenu.RESET : "Mark as watched");
        }
        labels.add("Exclude");
        if (inLibrary)
        {
            labels.add("Fix match");
        }
        return labels;
    }

    private static String menuIcon(String label)
    {
        if (label.startsWith(CopyMenu.LABEL))
        {
            return CopyMenu.ICON;
        }
        if (label.contains(PreviewDialog.VALUE))
        {
            return TagsList.ICON;
        }
        switch (label)
        {
            case "Open":
                return "folder";
            case "Add to library":
                return "plus";
            case "Scan this folder":
                return "scan";
            case "Exclude":
                return "remove";
            case "Include":
                return "plus";
            case "Restore":
                return "history";
            case "Play":
                return "play";
            case "Details":
                return "details";
            case "Mark as watched":
                return "check";
            case LibraryItemMenu.RESET:
                return LibraryItemMenu.RESET_ICON;
            case "Fix match":
                return "edit";
            default:
                return "more";
        }
    }

    private void openMenu(View anchor, MetaFile2 file, Base inLibrary)
    {
        boolean watched = inLibrary instanceof Video && ((Video) inLibrary).isWatched();
        List<Base> held = file.isDirectory() ? inside(file) : new ArrayList<>();
        List<String> labels = file.isDirectory()
            ? menuItems(true, !held.isEmpty(), false, oneTitle(held))
            : menuItems(false, inLibrary != null, watched);
        if (excluded(file))
        {
            labels.set(labels.indexOf("Exclude"), "Include");
        }
        if (!watched && inLibrary instanceof Video && ((Video) inLibrary).getResumeMs() > 0)
        {
            // R245: a started title offers both.
            labels.add(labels.indexOf("Mark as watched") + 1, LibraryItemMenu.RESET);
        }
        if (file.isDirectory() && oneTitle(held))
        {
            inLibrary = held.get(0);
        }
        Base target = inLibrary;
        // Tags belong to a title: a file that is matched to none has no row for them (USERS_TAGS.md, R330).
        String title = target instanceof Movie || target instanceof Episode ? Titles.of(target) : null;
        if (title != null)
        {
            labels.add(labels.indexOf("Fix match"), TagsList.label(getContext(), title));
        }
        String copy = copies.item(file, inLibrary, held);
        if (copy != null)
        {
            labels.add(excluded(file) ? labels.indexOf("Include") : labels.indexOf("Exclude"), copy);
        }
        String[] icons = new String[labels.size()];
        for (int index = 0; index < icons.length; index++)
        {
            icons[index] = menuIcon(labels.get(index));
        }
        focusName = file.getName();
        Runnable tags = TagsList.opener(getContext(), title);
        View more = anchor.findViewWithTag(BUTTON + FileRows.MORE + ":" + file.getName());
        PreviewDialog.menu(getContext(), more == null ? anchor : more, file.getName(), labels.toArray(new String[0]), icons, -1, choice -> {
            if (icons[choice].equals(TagsList.ICON))
            {
                tags.run();
            }
            else
            {
                act(labels.get(choice), file, target);
            }
        });
    }

    private void act(String label, MetaFile2 file, Base inLibrary)
    {
        Context context = getContext();
        if (backup(file) != null && backupButtons().contains(label))
        {
            // R157: both open Settings' In This Backup for this file; Back returns here.
            focusName = file.getName();
            context.startActivity(OpenBackup.intent(context, new File(file.getUri().getPath())));
            return;
        }
        if (label.startsWith(CopyMenu.LABEL))
        {
            copies.start(file, inLibrary, this::inLibrary);
            return;
        }
        switch (label)
        {
            case "Open":
                enter(file.getUri(), file.getName());
                break;
            case "Play":
                opener.open(file, inLibrary);
                break;
            case "Details":
                actions.details(inLibrary);
                break;
            case "Fix match":
                actions.fixMatch(inLibrary);
                break;
            case "Mark as watched":
                com.archos.mediacenter.video.utils.DbUtils.markAsRead(context, (Video) inLibrary);
                break;
            case LibraryItemMenu.RESET:
                com.archos.mediacenter.video.utils.DbUtils.markAsNotRead(context, (Video) inLibrary);
                break;
            case "Add to library":
                if (LibraryChanges.apply(context, selection -> selection.include(file.getUri())))
                {
                    addedNow.add(key(file.getUri().toString()));
                    redraw(file);
                }
                break;
            case "Include":
                include(file);
                break;
            case "Scan this folder":
                scanFolder(context, file.getUri());
                break;
            case "Exclude":
                exclude(file);
                break;
            default:
                break;
        }
    }

    /**
     * Exclude (FILES.md tv/06): at once; the pill becomes Excluded and a notice says how many titles leave, with
     * Undo.
     */
    private void exclude(MetaFile2 file)
    {
        Context context = getContext();
        if (!LibraryChanges.apply(context, selection -> selection.exclude(file.getUri())))
        {
            return;
        }
        redraw(file);
        int leaving = file.isDirectory() ? inside(file).size() : inLibrary(file) == null ? 0 : 1;
        Runnable undo = () -> {
            if (LibraryChanges.apply(context, selection -> selection.restore(file.getUri())))
            {
                redraw(file);
            }
        };
        UndoNotice.started(context, file.isDirectory() ? "folder" : "film",
                           CopyMenu.tidy(file.getName()) + " excluded from your library",
                           leavingLine(leaving, file.isDirectory(), file.isRemote()), undo);
    }

    static final String LOOKING = "Supernova looks in it now. Its titles follow.";

    /** #323: one press puts an excluded folder or file in the library, not only back among the rest; Undo excludes it. */
    private void include(MetaFile2 file)
    {
        Context context = getContext();
        if (!LibraryChanges.apply(context, selection -> selection.include(file.getUri())))
        {
            return;
        }
        String place = key(file.getUri().toString());
        addedNow.add(place);
        redraw(file);
        UndoNotice.started(context, file.isDirectory() ? "folder" : "film",
                           CopyMenu.tidy(file.getName()) + " included in your library",
                           file.isDirectory() ? LOOKING : "It is back on your library pages after the next look.", () -> {
            if (LibraryChanges.apply(context, selection -> selection.exclude(file.getUri())))
            {
                addedNow.remove(place);
                redraw(file);
            }
        });
    }

    /** What follows from an Exclude, under its notice (`tv/06`). Pure, for tests. */
    static String leavingLine(long videos, boolean folder, boolean server)
    {
        String stays = (folder ? "The files stay on the " : "The file stays on the ") + (server ? "server." : "drive.");
        if (videos <= 0)
        {
            return stays;
        }
        String leaves = folder ? "Its " + FilesPage.count(videos, "video") + (videos == 1 ? " leaves" : " leave")
                               : "It leaves";
        return leaves + " your library pages. " + stays;
    }

    /** Folders added on this visit count as in the library until the scan catches up (R155). */
    private final java.util.Set<String> addedNow = new java.util.HashSet<>();

    /** Rebuilds one list row in place (its pill and buttons), keeping focus on it; a grid card keeps its pill. */
    private void redraw(MetaFile2 file)
    {
        View old = items.findViewWithTag(itemTag(file.getName()));
        if (old == null)
        {
            return;
        }
        if (grid)
        {
            TextView status = pills.get(file.getName());
            if (status != null)
            {
                boolean isIn = file.isDirectory() ? !inside(file).isEmpty() : inLibrary(file) != null;
                status.setText(pillOf(file, isIn || addedNow.contains(key(file.getUri().toString()))));
                status.setVisibility(VISIBLE);
            }
            return;
        }
        boolean focused = old.isFocused();
        int at = items.indexOfChild(old);
        View fresh = listRow(file);
        items.removeViewAt(at);
        items.addView(fresh, at, old.getLayoutParams());
        if (focused)
        {
            fresh.requestFocus();
        }
    }

    /**
     * R158 + R164 (owner, 12 Dec): one figure per folder. A folder with library videos shows the library's count and
     * size, never a recount. A folder not added is counted once on the list thread (videos and their size) and the
     * answer kept, so going back to it shows it at once; a row is only ever filled in, never blanked.
     */
    private void countFolders(List<MetaFile2> shown)
    {
        int asked = generation;
        for (MetaFile2 file : shown)
        {
            if (!file.isDirectory() || !"file".equals(file.getUri().getScheme()) || !inside(file).isEmpty())
            {
                continue;
            }
            String name = file.getName();
            String filePath = file.getUri().getPath();
            if (DISK_COUNTS.containsKey(filePath))
            {
                continue;
            }
            LIST.submit(() -> {
                long started = android.os.SystemClock.elapsedRealtime();
                long[] found = new long[2];
                countVideos(new File(filePath), 0, new int[] {0}, found);
                DISK_COUNTS.put(filePath, found);
                com.archos.mediacenter.video.diagnostics.Diagnostics.event(
                    "files_folder_counted", "videos", found[0], "ms",
                    android.os.SystemClock.elapsedRealtime() - started);
                if (found[0] == 0)
                {
                    return;
                }
                main.post(() -> {
                    if (asked != generation)
                    {
                        return;
                    }
                    TextView second = items.findViewWithTag(SECOND + name);
                    if (second != null)
                    {
                        second.setText(folderLine((int) found[0], size(found[1])));
                    }
                });
            });
        }
    }

    /** R158: what the disk count found per folder not in the library ({videos, bytes}), kept while the app runs. */
    private static final Map<String, long[]> DISK_COUNTS = new java.util.concurrent.ConcurrentHashMap<>();

    private String size(long bytes)
    {
        return bytes > 0 ? android.text.format.Formatter.formatShortFileSize(getContext(), bytes) : "";
    }

    private static void countVideos(File folder, int depth, int[] seen, long[] found)
    {
        File[] children = folder.listFiles();
        if (children == null || depth > 6)
        {
            return;
        }
        for (File child : children)
        {
            if (++seen[0] > 5000)
            {
                break;
            }
            if (child.getName().startsWith("."))
            {
                continue;
            }
            if (child.isDirectory())
            {
                countVideos(child, depth + 1, seen, found);
            }
            else if (videoName(child.getName()))
            {
                found[0]++;
                found[1] += Math.max(0, child.length());
            }
        }
    }

    /**
     * A 16:9 card (F8, F24; mock-up files-review-0157-1/03): a library file shows its artwork; a folder shows a
     * mosaic of the artwork inside, else the plain card with its icon; other files the plain card with the film
     * icon. The pill top right; the caption as in the list.
     */
    private View card(MetaFile2 file)
    {
        Base inLibrary = inLibrary(file);
        boolean folder = file.isDirectory();
        boolean playable = folder || video(file);
        FrameLayout card = new FrameLayout(getContext())
        {
            @Override
            protected void onMeasure(int w, int h)
            {
                int width = MeasureSpec.getSize(w);
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(Math.round(width * 9f / 16f), MeasureSpec.EXACTLY));
            }
        };
        card.setFocusable(playable);
        card.setFocusableInTouchMode(playable);
        card.setTag(itemTag(file.getName()));
        card.setClipToOutline(true);
        card.setContentDescription(title(file, inLibrary));
        GradientDrawable base = new GradientDrawable();
        base.setColor(0xFF2A2E35);
        base.setCornerRadius(dp(8));
        card.setBackground(base);
        List<String> pictures = new ArrayList<>();
        if (folder)
        {
            for (Base item : inside(file))
            {
                Uri backdrop = ((Video) item).getPreviewBackdrop();
                String picture = backdrop == null ? null : backdrop.toString();
                if (picture != null && !pictures.contains(picture))
                {
                    pictures.add(picture);
                }
                if (pictures.size() == 4)
                {
                    break;
                }
            }
        }
        else if (inLibrary instanceof Video && ((Video) inLibrary).getPreviewBackdrop() != null)
        {
            pictures.add(((Video) inLibrary).getPreviewBackdrop().toString());
        }
        boolean still = pictures.isEmpty() && !folder && playable && "file".equals(file.getUri().getScheme());
        if (still)
        {
            // A video on this device that isn't in the library: a still taken from it (F24), the plain card meanwhile.
            ImageView frame = new ImageView(getContext());
            frame.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(frame, new FrameLayout.LayoutParams(-1, -1));
            requestStill(file.getUri().getPath(), frame);
        }
        if (pictures.isEmpty())
        {
            TextView icon = new TextView(getContext());
            PreviewIcon.apply(icon, folder ? "folder" : playable ? "film" : "file", 34);
            icon.setGravity(Gravity.CENTER);
            FrameLayout.LayoutParams middle = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
            middle.bottomMargin = dp(18);
            card.addView(icon, middle);
        }
        else
        {
            card.addView(mosaic(pictures), new FrameLayout.LayoutParams(-1, -1));
            View shade = new View(getContext());
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                                                     new int[] {0xE0000000, 0x00000000}));
            card.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        }
        String pill = playable ? pillOf(file, folder ? !inside(file).isEmpty() : inLibrary != null) : null;
        if (pill != null)
        {
            TextView status = text(pill, 11, Color.WHITE);
            status.setTag(PILL + file.getName());
            pills.put(file.getName(), status);
            status.setPadding(dp(10), dp(3), dp(10), dp(3));
            GradientDrawable edge = new GradientDrawable();
            edge.setColor(0xCC16181C);
            edge.setCornerRadius(dp(12));
            edge.setStroke(Math.max(1, dp(1)), 0x88FFFFFF);
            status.setBackground(edge);
            FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
            at.setMargins(0, dp(8), dp(8), 0);
            card.addView(status, at);
        }
        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        TextView name = text(title(file, inLibrary), 15, Color.WHITE);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(name);
        TextView second = text(playable ? secondLine(file, inLibrary) : "Not a video", 11,
                               SupernovaStyle.TEXT_SECONDARY);
        second.setTag(SECOND + file.getName());
        words.addView(second);
        FrameLayout.LayoutParams foot = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM | Gravity.START);
        foot.setMargins(dp(10), 0, dp(10), dp(8));
        card.addView(words, foot);
        card.setForeground(new ArtworkEdge(getContext(), 8, false));
        if (!playable)
        {
            card.setAlpha(0.55f);
        }
        card.setOnFocusChangeListener((view, focused) -> {
            // Focused artwork grows and gets the thick white ring (RULES, artwork edge).
            float scale = focused ? 1.06f : 1f;
            view.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
            view.setForeground(focused ? ring() : new ArtworkEdge(getContext(), 8, false));
            view.setElevation(focused ? dp(4) : 0);
        });
        wire(card, file, inLibrary);
        return card;
    }

    private static final ExecutorService STILLS = Executors.newSingleThreadExecutor();
    /** 0.160.3: held by size, like the other pictures: 48 stills took up to 25 MB that nothing ever gave back. */
    private static final int STILL_CACHE_BYTES = 8 * 1024 * 1024;
    private static final android.util.LruCache<String, android.graphics.Bitmap> STILL_CACHE =
        new android.util.LruCache<>(STILL_CACHE_BYTES)
        {
            @Override
            protected int sizeOf(String path, android.graphics.Bitmap still)
            {
                return still.getAllocationByteCount();
            }
        };

    /** The stills held in memory go back when the app leaves the screen; they are made again when needed. */
    public static void releaseStills()
    {
        STILL_CACHE.evictAll();
    }

    /** One frame, decoded at the card's size: a 4K film's whole frame is 33 MB for a picture 480 px wide. */
    private static android.graphics.Bitmap stillAt(android.media.MediaMetadataRetriever retriever, long at)
    {
        int nearest = android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1)
        {
            return retriever.getScaledFrameAtTime(at, nearest, 480, 270);
        }
        return retriever.getFrameAtTime(at, nearest);
    }

    /** A frame from a tenth of the way in, 480 px wide, made off the main thread and kept for the session. */
    private void requestStill(String path, ImageView frame)
    {
        android.graphics.Bitmap known = STILL_CACHE.get(path);
        if (known != null)
        {
            frame.setImageBitmap(known);
            return;
        }
        int asked = generation;
        STILLS.submit(() -> {
            android.graphics.Bitmap made = null;
            android.media.MediaMetadataRetriever retriever = new android.media.MediaMetadataRetriever();
            try
            {
                retriever.setDataSource(path);
                String length = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
                long at = length == null ? 60_000_000L : Long.parseLong(length) * 100L;
                android.graphics.Bitmap whole = stillAt(retriever, at);
                if (whole != null && whole.getWidth() > 0 && whole.getWidth() <= 480)
                {
                    made = whole;
                }
                else if (whole != null && whole.getWidth() > 0)
                {
                    int height = Math.max(1, Math.round(480f * whole.getHeight() / whole.getWidth()));
                    made = android.graphics.Bitmap.createScaledBitmap(whole, 480, height, true);
                }
            }
            catch (RuntimeException unreadable)
            {
                made = null;
            }
            finally
            {
                try
                {
                    retriever.release();
                }
                catch (Exception ignored)
                {
                    // Nothing to release.
                }
            }
            android.graphics.Bitmap result = made;
            if (result == null)
            {
                return;
            }
            STILL_CACHE.put(path, result);
            main.post(() -> {
                if (asked == generation)
                {
                    frame.setImageBitmap(result);
                    View icon = ((ViewGroup) frame.getParent()).getChildAt(
                        ((ViewGroup) frame.getParent()).indexOfChild(frame) + 1);
                    if (icon instanceof TextView)
                    {
                        icon.setVisibility(GONE);
                    }
                }
            });
        });
    }

    /** One picture fills the card; two to four share it in a grid. */
    private View mosaic(List<String> pictures)
    {
        if (pictures.size() == 1)
        {
            return picture(pictures.get(0));
        }
        LinearLayout columns = new LinearLayout(getContext());
        int perColumn = pictures.size() == 4 ? 2 : 1;
        for (int start = 0; start < pictures.size(); start += perColumn)
        {
            LinearLayout column = new LinearLayout(getContext());
            column.setOrientation(VERTICAL);
            for (int index = start; index < Math.min(pictures.size(), start + perColumn); index++)
            {
                column.addView(picture(pictures.get(index)), new LayoutParams(-1, 0, 1));
            }
            columns.addView(column, new LayoutParams(0, -1, 1));
        }
        return columns;
    }

    /** A mosaic tile is at most a whole card (16:9, 200 × 113 dp at 960 dp wide). */
    private static final int MOSAIC_W_DP = 200;
    private static final int MOSAIC_H_DP = 113;

    private ImageView picture(String address)
    {
        ImageView art = new ImageView(getContext());
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try
        {
            // R166 (owner, 12 Dec): decoded at the card's size, in the smaller colour format, so mosaics arrive at
            // once and memory stays flat while browsing; Picasso keeps the small copies in its cache.
            Picasso.get()
                .load(address)
                .resize(dp(MOSAIC_W_DP), dp(MOSAIC_H_DP))
                .centerCrop()
                .config(android.graphics.Bitmap.Config.RGB_565)
                .into(art);
        }
        catch (RuntimeException unavailable)
        {
            // No picture loader in this process: the card keeps its plain charcoal.
        }
        return art;
    }

    private GradientDrawable ring()
    {
        GradientDrawable ring = new GradientDrawable();
        ring.setColor(Color.TRANSPARENT);
        ring.setCornerRadius(dp(8));
        ring.setStroke(dp(3), Color.WHITE);
        return ring;
    }

    static boolean video(MetaFile2 file)
    {
        return videoName(file.getName());
    }

    public static boolean videoName(String name)
    {
        ArchosMediaFile.MediaFileType type = ArchosMediaFile.getFileType(name);
        return type != null && ArchosMediaFile.isVideoFileType(type.fileType);
    }

    private static String key(String value)
    {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private LayoutParams gap()
    {
        LayoutParams gap = new LayoutParams(-2, -2);
        gap.leftMargin = dp(10);
        return gap;
    }

    private TextView button(String icon, String label, Runnable action)
    {
        TextView button = text(label, 14, Color.WHITE);
        button.setPadding(dp(14), dp(7), dp(14), dp(7));
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setSingleLine(true);
        PreviewIcon.apply(button, icon, 14);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private TextView text(String value, float size, int colour)
    {
        TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(colour);
        return view;
    }

    private GradientDrawable outline(int colour)
    {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(12));
        shape.setStroke(Math.max(1, dp(1)), colour);
        return shape;
    }

    private GradientDrawable box(int colour)
    {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(10));
        shape.setColor(colour);
        return shape;
    }

    private int dp(float value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
