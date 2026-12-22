package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.*;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.*;
import android.view.Window;
import android.widget.*;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import java.util.*;
import java.util.function.Consumer;

/** Right-hand Settings workspace only. The caller retains the permanent sidebar and backdrop. */
public final class BackupWorkspace extends MenuFoundation.WindowPanel {
    public static final int COLUMNS = 5;

    public static final class Paragraph {
        public final String heading, text;

        public Paragraph(String heading, String text) {
            this.heading = heading;
            this.text = text;
        }
    }

    private final boolean compact;
    private final SharedPreferences preferences;
    private final Consumer<Set<BackupCategory>> create;
    private final Runnable restore, sidebar;
    private final List<Paragraph> details, instructions;
    private final Map<BackupCategory, TextView> toggles = new EnumMap<>(BackupCategory.class);
    private final List<BackupCategory> ordered = BackupCategory.ordered();
    private TextView createButton, restoreButton, detailsButton, instructionsButton;
    private View previousFocus, directFocus;
    private ViewGroup information;
    private int lastGrid;
    private Set<BackupCategory> present, restoreSelected;

    public static BackupWorkspace exportChoices(Context context) {
        return new BackupWorkspace(
            context, selected -> {
            }, () -> {
            }, () -> {
            }, Collections.emptyList(), Collections.emptyList(), false);
    }

    public BackupWorkspace(Context context, Consumer<Set<BackupCategory>> create, Runnable restore, Runnable sidebar,
        List<Paragraph> details, List<Paragraph> instructions) {
        this(context, create, restore, sidebar, details, instructions, true);
    }

    private BackupWorkspace(Context context, Consumer<Set<BackupCategory>> create, Runnable restore, Runnable sidebar,
        List<Paragraph> details, List<Paragraph> instructions, boolean initialise) {
        super(context);
        compact = TvLayout.width(context) < 780;
        preferences = PreferenceManager.getDefaultSharedPreferences(context);
        this.create = create;
        this.restore = restore;
        this.sidebar = sidebar;
        this.details = new ArrayList<>(details);
        this.instructions = new ArrayList<>(instructions);
        setOrientation(VERTICAL);
        setPadding(dp(2), dp(2), dp(2), dp(2));
        setClipChildren(false);
        setClipToPadding(false);
        if (initialise)
            showMain();
    }

    public BackupWorkspace(Context context, Set<BackupCategory> present, Set<BackupCategory> selected,
        Consumer<Set<BackupCategory>> review, Runnable cancel, Runnable sidebar, List<Paragraph> details,
        List<Paragraph> instructions) {
        this(context, review, cancel, sidebar, details, instructions);
        this.present = new LinkedHashSet<>(present);
        restoreSelected = new LinkedHashSet<>(selected);
        restoreSelected.retainAll(present);
        showMain();
    }

    private int dp(float value) {
        return MenuFoundation.dp(getContext(), value);
    }

    public boolean included(BackupCategory category) {
        if (restoreSelected != null)
            return restoreSelected.contains(category);
        String key = category.preference();
        if (!preferences.contains(key) && category == BackupCategory.HISTORY)
            return preferences.getBoolean("supernova_backup_history", true);
        if (!preferences.contains(key) && category == BackupCategory.POSITIONS)
            return preferences.getBoolean("supernova_backup_resume", true);
        return preferences.getBoolean(key, category.defaultIncluded);
    }

    public Set<BackupCategory> selection() {
        Set<BackupCategory> result = EnumSet.noneOf(BackupCategory.class);
        for (BackupCategory category : ordered)
            if (included(category))
                result.add(category);
        return Collections.unmodifiableSet(result);
    }

    private void update(BackupCategory category, boolean included) {
        if (restoreSelected != null) {
            if (!present.contains(category))
                return;
            if (included)
                restoreSelected.add(category);
            else
                restoreSelected.remove(category);
            decorate(toggles.get(category), category);
            return;
        }
        SharedPreferences.Editor edit = preferences.edit().putBoolean(category.preference(), included);
        if (category == BackupCategory.HISTORY)
            edit.putBoolean("supernova_backup_history", included);
        if (category == BackupCategory.POSITIONS)
            edit.putBoolean("supernova_backup_resume", included);
        if (!edit.commit()) {
            Toast.makeText(getContext(), "Could not save backup choice.", Toast.LENGTH_SHORT).show();
            return;
        }
        decorate(toggles.get(category), category);
    }

    private void toggle(BackupCategory category) {
        boolean next = !included(category);
        if (category == BackupCategory.LOCATIONS && next) {
            privacy("Include filenames and locations?",
                "These can reveal media filenames, folders, hosts and shares across included categories. The archive is unencrypted. Media and credentials remain excluded.",
                "Include locations", () -> update(category, true));
            return;
        }
        if (category == BackupCategory.HISTORY && !next) {
            privacy("Exclude Watch history?",
                "Watched states and related personalised behaviour may not be restored. Playback positions are selected independently.",
                "Exclude history", () -> update(category, false));
            return;
        }
        if ((category == BackupCategory.SOURCES || category == BackupCategory.BOOKMARKS) && next
            && !included(BackupCategory.LOCATIONS)) {
            privacy("Locations remain excluded",
                "These definitions can retain unresolved intent, but physical locations cannot be recreated while Filenames and locations is Off. Reconnect and select locations separately.",
                "Keep locations Off", () -> update(category, true));
            return;
        }
        update(category, next);
    }

    private void decorate(TextView view, BackupCategory category) {
        Drawable meaning = new PreviewIcon(category.icon),
                                           check =
                                               new PreviewIcon(included(category) ? "checkbox checked" : "checkbox");
        meaning.setBounds(0, 0, dp(compact ? 12 : 17), dp(compact ? 12 : 17));
        check.setBounds(0, 0, dp(compact ? 12 : 17), dp(compact ? 12 : 17));
        boolean available = present == null || present.contains(category);
        view.setEnabled(available);
        view.setFocusable(available);
        view.setFocusableInTouchMode(available);
        view.setAlpha(available ? 1f : .4f);
        view.setCompoundDrawables(meaning, null, check, null);
        view.setCompoundDrawablePadding(dp(compact ? 2 : 4));
        view.setContentDescription(
            category.label + ". " + (included(category) ? "Included. " : "Excluded. ") + category.description);
    }

    private TextView option(BackupCategory category) {
        TextView view = MenuFoundation.control(getContext(), category.label, null, () -> toggle(category));
        view.setTextSize(13 * TvLayout.scale(getContext()));
        view.setPadding(dp(compact ? 2 : 4), dp(2), dp(compact ? 2 : 4), dp(2));
        view.setSingleLine(false);
        view.setEllipsize(null);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setTag("backup.category." + category.name());
        toggles.put(category, view);
        decorate(view, category);
        view.setOnFocusChangeListener((v, yes) -> {
            if (yes && category != BackupCategory.LOCATIONS)
                lastGrid = ordered.indexOf(category);
        });
        view.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            int index = ordered.indexOf(category), last = ordered.size() - 2;
            if ((key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) && event.getRepeatCount() > 0)
                return true;
            if (category == BackupCategory.LOCATIONS) {
                if (key == KeyEvent.KEYCODE_DPAD_UP) {
                    focus(ordered.get(aboveLocations(last)));
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    detailsButton.requestFocus();
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                    if ((last + 1) % COLUMNS == 0)
                        sidebar.run();
                    else
                        focus(ordered.get(last));
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
                    return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_UP) {
                if (index < COLUMNS)
                    (index < COLUMNS / 2 ? createButton : restoreButton).requestFocus();
                else
                    focus(ordered.get(index - COLUMNS));
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (index / COLUMNS == (last + 1) / COLUMNS)
                    detailsButton.requestFocus();
                else
                    focus(ordered.get(Math.min(index + COLUMNS, last + 1)));
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (index % COLUMNS == 0)
                    sidebar.run();
                else
                    focus(ordered.get(index - 1));
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (index % COLUMNS < COLUMNS - 1)
                    focus(ordered.get(index + 1));
                return true;
            }
            return false;
        });
        return view;
    }

    /** Up from Filenames and locations: where the remote came down from, in the row above it. */
    private int aboveLocations(int last) {
        int under = (last + 1) / COLUMNS * COLUMNS;
        int straightUp = under - COLUMNS + (last + 1) % COLUMNS;
        return lastGrid < under ? Math.max(straightUp, lastGrid) : straightUp;
    }

    /** The same choices, consent and persistence on the main Settings page. */
    public TextView directOption(
        BackupCategory category, Consumer<BackupCategory> focused, Runnable left, Runnable right) {
        TextView view = option(category);
        view.setTextSize(17 * TvLayout.scale(getContext()));
        view.setMinHeight(dp(54));
        view.setPadding(dp(12), dp(12), dp(12), dp(12));
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setBackground(SharedThreePanel.accentFocus(getContext()));
        view.setOnFocusChangeListener((v, yes) -> {
            if (yes) {
                directFocus = view;
                focused.accept(category);
            }
        });
        view.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                left.run();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                right.run();
                return true;
            }
            if ((key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) && event.getRepeatCount() > 0)
                return true;
            return false;
        });
        return view;
    }

    private void focus(BackupCategory category) {
        if (category == BackupCategory.LOCATIONS && present != null && !present.contains(category)) {
            detailsButton.requestFocus();
            return;
        }
        int position = ordered.indexOf(category);
        for (int distance = 0; distance < ordered.size(); distance++) {
            int candidate = position + distance;
            if (candidate < ordered.size()) {
                TextView view = toggles.get(ordered.get(candidate));
                if (view != null && view.isEnabled()) {
                    view.requestFocus();
                    return;
                }
            }
        }
        for (int candidate = position - 1; candidate >= 0; candidate--) {
            TextView view = toggles.get(ordered.get(candidate));
            if (view != null && view.isEnabled()) {
                view.requestFocus();
                return;
            }
        }
        createButton.requestFocus();
    }

    private void divider(LinearLayout parent) {
        View line = new View(getContext());
        line.setBackgroundColor(MenuFoundation.DIVIDER);
        line.setTag("backup.divider");
        parent.addView(line, new LayoutParams(-1, dp(1)));
    }

    private LinearLayout cell(BackupCategory category) {
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(VERTICAL);
        cell.setClipChildren(false);
        cell.setClipToPadding(false);
        cell.addView(option(category), new LayoutParams(-1, -2));
        divider(cell);
        return cell;
    }

    private void showMain() {
        Object restoreTag = previousFocus == null ? null : previousFocus.getTag();
        boolean held = holdFocus();
        removeAllViews();
        toggles.clear();
        information = null;
        LinearLayout actions = new LinearLayout(getContext());
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setClipChildren(false);
        TextView title =
            MenuFoundation.text(getContext(), restoreSelected == null ? "Backup & Restore" : "Restore Backup", 22);
        actions.addView(title, new LayoutParams(0, -2, 1));
        if (compact)
            title.setVisibility(GONE);
        createButton = MenuFoundation.control(getContext(),
            restoreSelected == null ? "Create Backup" : "Review Replacement", "save", () -> create.accept(selection()));
        createButton.setTag("backup.create");
        createButton.setTextSize(13 * TvLayout.scale(getContext()));
        createButton.setPadding(dp(8), dp(4), dp(8), dp(4));
        actions.addView(createButton, new LayoutParams(-2, dp(44)));
        restoreButton = MenuFoundation.control(
            getContext(), restoreSelected == null ? "Restore Backup" : "Cancel", "history", restore);
        restoreButton.setTag("backup.restore");
        restoreButton.setTextSize(13 * TvLayout.scale(getContext()));
        restoreButton.setPadding(dp(8), dp(4), dp(8), dp(4));
        LayoutParams restoreSize = new LayoutParams(-2, dp(44));
        restoreSize.leftMargin = dp(8);
        actions.addView(restoreButton, restoreSize);
        addView(actions, new LayoutParams(-1, dp(44)));
        for (TextView button : new TextView[] {
            createButton, restoreButton
        })
            button.setOnKeyListener((v, key, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN)
                    return false;
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    focus(ordered.get(v == createButton ? 0 : COLUMNS - 1));
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_UP)
                    return true;
                if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                    if (v == createButton)
                        sidebar.run();
                    else
                        createButton.requestFocus();
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    restoreButton.requestFocus();
                    return true;
                }
                return false;
            });
        LinearLayout options = new LinearLayout(getContext());
        options.setTag("backup.options");
        options.setOrientation(VERTICAL);
        options.setGravity(Gravity.CENTER_VERTICAL);
        options.setClipChildren(false);
        options.setClipToPadding(false);
        options.setPadding(dp(compact ? 2 : 8), dp(compact ? 2 : 8), dp(compact ? 2 : 8), dp(compact ? 10 : 20));
        options.setBackground(MenuFoundation.surface(getContext(), false));
        // Filenames and locations ends the list, beside whatever the full rows leave over, or on a row of its own.
        for (int index = 0; index < ordered.size(); index += COLUMNS) {
            LinearLayout row = new LinearLayout(getContext());
            row.setClipChildren(false);
            row.setClipToPadding(false);
            for (int column = 0; column < COLUMNS && index + column < ordered.size(); column++) {
                int position = index + column;
                boolean end = position == ordered.size() - 1;
                LayoutParams size = new LayoutParams(0, -2, end ? COLUMNS - column : 1);
                if (column > 0)
                    size.leftMargin = dp(compact ? 2 : 4);
                row.addView(cell(ordered.get(position)), size);
            }
            LayoutParams size = new LayoutParams(-1, -2);
            if (index > 0)
                size.topMargin = dp(compact ? 0 : 4);
            options.addView(row, size);
        }
        LayoutParams optionsSize = new LayoutParams(-1, 0, 1);
        optionsSize.topMargin = dp(compact ? 2 : 8);
        optionsSize.bottomMargin = dp(compact ? 2 : 8);
        addView(options, optionsSize);
        LinearLayout important = new LinearLayout(getContext());
        important.setTag("backup.important");
        important.setGravity(Gravity.BOTTOM);
        important.setClipChildren(false);
        important.setPadding(dp(compact ? 2 : 8), dp(compact ? 2 : 8), dp(compact ? 2 : 8), dp(compact ? 2 : 8));
        important.setBackground(MenuFoundation.surface(getContext(), false));
        LinearLayout copy = new LinearLayout(getContext());
        copy.setOrientation(VERTICAL);
        copy.addView(MenuFoundation.text(getContext(), "Important Information", 15));
        TextView warning = MenuFoundation.text(getContext(),
            restoreSelected == null
                ? "No media, artwork or credentials.\nHistory can reveal viewing interests."
                : "Only present categories can be selected.\nSelected state is replaced, including empty categories.",
            12);
        warning.setTextColor(MenuFoundation.SECONDARY);
        copy.addView(warning);
        if (compact) {
            ((TextView) copy.getChildAt(0)).setVisibility(GONE);
            warning.setText("No media or credentials.\nHistory reveals interests.");
            warning.setTextSize(11 * TvLayout.scale(getContext()));
        }
        important.addView(copy, new LayoutParams(0, -2, 1));
        detailsButton = MenuFoundation.control(getContext(), "See full details", "info", () -> showInformation(false));
        detailsButton.setTag("backup.details");
        detailsButton.setTextSize(12 * TvLayout.scale(getContext()));
        detailsButton.setPadding(dp(6), dp(3), dp(6), dp(3));
        LayoutParams detailsSize = new LayoutParams(-2, dp(44));
        detailsSize.leftMargin = dp(8);
        important.addView(detailsButton, detailsSize);
        instructionsButton =
            MenuFoundation.control(getContext(), "Restore instructions", "list", () -> showInformation(true));
        instructionsButton.setTag("backup.instructions");
        instructionsButton.setTextSize(12 * TvLayout.scale(getContext()));
        instructionsButton.setPadding(dp(6), dp(3), dp(6), dp(3));
        LayoutParams instructionsSize = new LayoutParams(-2, dp(44));
        instructionsSize.leftMargin = dp(8);
        important.addView(instructionsButton, instructionsSize);
        for (TextView button : new TextView[] {
            detailsButton, instructionsButton
        })
            button.setOnKeyListener((v, key, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN)
                    return false;
                if (key == KeyEvent.KEYCODE_DPAD_UP) {
                    if (present != null && !present.contains(BackupCategory.LOCATIONS)) {
                        for (int i = ordered.size() - 2; i >= 0; i--)
                            if (present.contains(ordered.get(i))) {
                                focus(ordered.get(i));
                                break;
                            }
                    } else
                        focus(BackupCategory.LOCATIONS);
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_DOWN)
                    return true;
                if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                    if (v == detailsButton)
                        sidebar.run();
                    else
                        detailsButton.requestFocus();
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    instructionsButton.requestFocus();
                    return true;
                }
                return false;
            });
        addView(important, new LayoutParams(-1, dp(compact ? 48 : 76)));
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        if (restoreTag != null) {
            View target = findViewWithTag(restoreTag);
            if (target != null)
                target.requestFocus();
        } else if (held)
            createButton.requestFocus();
        setFocusable(false);
        setFocusableInTouchMode(false);
        previousFocus = null;
    }

    void showInformation(boolean instructionsPage) {
        previousFocus = findFocus();
        holdFocus();
        removeAllViews();
        information = instructionsPage ? new ScrollView(getContext()) : new FrameLayout(getContext());
        information.setBackground(MenuFoundation.surface(getContext(), false));
        information.setTag(instructionsPage ? "backup.instructions.page" : "backup.details.page");
        if (information instanceof ScrollView)
            ((ScrollView) information).setFillViewport(true);
        information.setFocusable(true);
        information.setFocusableInTouchMode(true);
        information.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(VERTICAL);
        content.setPadding(dp(16), dp(14), dp(16), dp(20));
        TextView title = MenuFoundation.text(
            getContext(), instructionsPage ? "Restore Instructions" : "Backup & Restore Details", 23);
        content.addView(title);
        for (Paragraph paragraph : instructionsPage ? instructions : details) {
            TextView heading = MenuFoundation.text(getContext(), paragraph.heading, 16);
            LayoutParams headingSize = new LayoutParams(-1, -2);
            headingSize.topMargin = dp(12);
            content.addView(heading, headingSize);
            TextView copy = MenuFoundation.text(getContext(), paragraph.text, 14);
            copy.setTextColor(MenuFoundation.SECONDARY);
            content.addView(copy, new LayoutParams(-1, -2));
        }
        information.addView(content, new FrameLayout.LayoutParams(-1, -2));
        addView(information, new LayoutParams(-1, -1));
        setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        information.requestFocus();
        setFocusable(false);
        setFocusableInTouchMode(false);
    }

    private boolean holdFocus() {
        boolean held = hasFocus();
        if (held) {
            setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
            setFocusableInTouchMode(true);
            setFocusable(true);
            requestFocus();
        }
        return held;
    }

    public boolean back() {
        if (information != null) {
            showMain();
            return true;
        }
        return false;
    }

    public String informationPage() {
        return information == null ? null : String.valueOf(information.getTag());
    }

    public void restoreInformationPage(String page) {
        TextView opener = "backup.details.page".equals(page) ? detailsButton
            : "backup.instructions.page".equals(page) ? instructionsButton
                                                             : null;
        if (opener != null) {
            opener.requestFocus();
            opener.performClick();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_BACK && back())
                return true;
            if (information != null) {
                if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (information instanceof ScrollView)
                        information.scrollBy(0, dp(key == KeyEvent.KEYCODE_DPAD_UP ? -60 : 60));
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
                    || key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void privacy(String title, String message, String accept, Runnable confirm) {
        View opener = directFocus != null ? directFocus : findFocus();
        Dialog dialog = new Dialog(getContext());
        MenuFoundation.WindowPanel panel = new MenuFoundation.WindowPanel(getContext());
        panel.setOrientation(VERTICAL);
        panel.setPadding(dp(18), dp(18), dp(18), dp(18));
        panel.setBackground(MenuFoundation.surface(getContext(), false));
        panel.addView(MenuFoundation.text(getContext(), title, 22));
        TextView copy = MenuFoundation.text(getContext(), message, 16);
        LayoutParams copySize = new LayoutParams(-1, -2);
        copySize.topMargin = dp(12);
        copySize.bottomMargin = dp(16);
        panel.addView(copy, copySize);
        LinearLayout actions = new LinearLayout(getContext());
        actions.setClipChildren(false);
        TextView cancel = MenuFoundation.control(getContext(), "Cancel", "cancel", dialog::dismiss),
                 positive = MenuFoundation.control(getContext(), accept, "checkbox checked", () -> {
                     confirm.run();
                     dialog.dismiss();
                 });
        actions.addView(cancel, new LayoutParams(0, dp(44), 1));
        LayoutParams positiveSize = new LayoutParams(0, dp(44), 1);
        positiveSize.leftMargin = dp(12);
        actions.addView(positive, positiveSize);
        panel.addView(actions);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(Math.min(TvLayout.safeWidth(getContext()), dp(600)), -2);
        }
        dialog.setOnDismissListener(d -> {
            if (opener != null && opener.isAttachedToWindow())
                opener.requestFocus();
        });
        dialog.show();
        if (window != null)
            window.setLayout(Math.min(TvLayout.safeWidth(getContext()), dp(600)), -2);
        cancel.requestFocus();
    }
}
