package com.archos.mediacenter.video.leanback;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.IntConsumer;

/** Content-sized Nova menus. The caller still owns every real action and selection. */
public final class PreviewDialog {
    private static final Map<Context, List<WeakReference<Dialog>>> WINDOWS =
        new WeakHashMap<>();
    private static final long FOCUS_SETTLE_MS = 450;
    private static final Map<Dialog, String> KINDS = new WeakHashMap<>();

    /** Shared child-dialog lifetime: Back restores the opener in the parent window. */
    public static Dialog create(Context context) {
        return create(context, "dialog");
    }

    public static Dialog create(Context context, String kind) {
        Context owner = owner(context);
        View opener = anchor(context);
        Lifecycle lifetime = owner instanceof LifecycleOwner
                                                    ? ((LifecycleOwner)owner).getLifecycle()
                                                    : null;
        LifecycleEventObserver[] cleanup = {null};
        String restorationToken = Diagnostics.focusEntry(opener, "dialog");
        WeakReference<View> previous = new WeakReference<>(opener);
        WeakReference<View> previousRoot =
            new WeakReference<>(opener == null ? null : opener.getRootView());
        FocusReturn back = new FocusReturn(opener);
        Dialog dialog = new Dialog(context) {
            /** An answer from another thread may come after its page has closed: there is nothing to show it on. */
            @Override
            public void show() {
                if (owner instanceof Activity && (((Activity)owner).isFinishing() || ((Activity)owner).isDestroyed())) {
                    Diagnostics.event("dialog_after_page", "kind", kind);
                    return;
                }
                super.show();
            }
            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                return OnePress.underAPanel(owner, this, event) || super.dispatchKeyEvent(event);
            }
            @Override
            protected void onStart() {
                super.onStart();
                List<WeakReference<Dialog>> windows =
                    WINDOWS.computeIfAbsent(owner, k -> new ArrayList<>());
                windows.removeIf(reference -> reference.get() == null || reference.get() == this);
                windows.add(new WeakReference<>(this));
                modalState(windows);
                // Not "showing" yet while it starts, so it is named as the top window.
                stackLook(windows, this);
                clipToPanel(this);
                EveningMode.dress(owner, getWindow());
            }
            @Override
            public void dismiss() {
                if (lifetime != null && cleanup[0] != null) {
                    lifetime.removeObserver(cleanup[0]);
                    cleanup[0] = null;
                }
                boolean showing = isShowing();
                super.dismiss();
                List<WeakReference<Dialog>> windows = WINDOWS.get(owner);
                if (windows != null) {
                    windows.removeIf(reference -> reference.get() == null || reference.get() == this);
                    if (windows.isEmpty())
                        WINDOWS.remove(owner);
                }
                modalState(windows);
                stackLook(windows, null);
                if (!showing)
                    return;
                View root = previousRoot.get(), requested = previous.get(), target = requested;
                boolean fallback = false;
                if (root == null || !root.isAttachedToWindow())
                    return;
                Dialog parent = top(owner);
                if (parent != null && parent.getWindow() != null && parent.getWindow().getDecorView() != root)
                    return;
                if (!FocusReturn.usable(target)) {
                    // R273 and #337: the same control drawn afresh, or the row that took its place, is no slip.
                    target = back.instead(root);
                    fallback = !back.inItsPlace(target);
                }
                boolean restored = target != null && target.requestFocus();
                if (!fallback && restored) {
                    Diagnostics.focusRestored(restorationToken, requested, target, false, true);
                    return;
                }
                // R273: the player hides its controls under a panel and puts focus back itself a moment later, so a
                // slip is judged once that has happened, by where the remote ended up.
                root.postDelayed(() -> {
                    View landed = root.findFocus();
                    boolean same = back.same(requested, landed)
                        || !FocusReturn.usable(requested) && back.inItsPlace(landed);
                    Diagnostics.focusRestored(restorationToken, requested, landed, !same, landed != null);
                }, FOCUS_SETTLE_MS);
            }
        };
        if (lifetime != null) {
            cleanup[0] = (source, event) -> {
                if (event == Lifecycle.Event.ON_DESTROY)
                    dialog.dismiss();
            };
            lifetime.addObserver(cleanup[0]);
        }
        KINDS.put(
            dialog,
            Arrays.asList("dialog", "choice", "reader", "review", "artwork_picker", "trailer").contains(kind)
                ? kind
                : "dialog");
        return dialog;
    }

    /**
     * P98 (RULES §9): the list's first row level with the row that opened it, kept on screen. Pure.
     * {@code rowTop} is the opener's top, {@code inset} the panel's top padding.
     */
    static int levelWith(int rowTop, int listHeight, int highest, int lowestBottom, int inset) {
        int y = rowTop - inset;
        if (y + listHeight > lowestBottom)
            y = lowestBottom - listHeight;
        return Math.max(highest, y);
    }

    /**
     * P94/P98 (0.158.20): no square corners outside the rounded outline. A pop-up fills its window, so the panel's
     * outward shadow had no room and darkened the square corners; the panel is clipped to its rounded outline.
     */
    static void clipToPanel(Dialog dialog) {
        if (dialog.getWindow() == null)
            return;
        View content = dialog.getWindow().getDecorView().findViewById(android.R.id.content);
        if (content instanceof ViewGroup && ((ViewGroup)content).getChildCount() > 0)
            SupernovaStyle.clipToRadius(((ViewGroup)content).getChildAt(0));
    }

    /** The panel behind a list: darkened to about 45% brightness and pushed back to 96% (RULES §11). */
    public static final float BEHIND_SCALE = 0.96f;
    public static final int BEHIND_SHADE = 0x8C000000;

    /** Only the top window is at full size and brightness; every window under it is pushed back. */
    private static void stackLook(List<WeakReference<Dialog>> windows, Dialog starting) {
        if (windows == null)
            return;
        Dialog top = starting;
        if (top == null)
            for (WeakReference<Dialog> reference : windows)
                if (reference.get() != null && reference.get().isShowing())
                    top = reference.get();
        for (WeakReference<Dialog> reference : windows) {
            Dialog dialog = reference.get();
            if (dialog == null || dialog.getWindow() == null)
                continue;
            View root = dialog.getWindow().getDecorView();
            boolean behind = top != null && dialog != top;
            float scale = behind ? BEHIND_SCALE : 1f;
            root.animate().scaleX(scale).scaleY(scale).setDuration(180).start();
            shadeBehind(root, behind);
        }
    }

    /** R82: the darkening sits on the panel itself, inside its rounded shape (never a square over its window). */
    static void shadeBehind(View root, boolean behind) {
        View content = root.findViewById(android.R.id.content);
        View panel = content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0
            ? ((ViewGroup) content).getChildAt(0)
            : null;
        root.setForeground(null);
        if (panel == null) {
            root.setForeground(behind ? SupernovaStyle.behindShade(root, BEHIND_SHADE) : null);
            return;
        }
        View card = card(panel);
        if (card instanceof SupernovaStyle.ShadowRoom) {
            // #290: only the card itself is darkened; over its shadow too, it was a solid slab with a hard edge.
            SupernovaStyle.ShadowRoom shadowed = (SupernovaStyle.ShadowRoom) card;
            android.graphics.Rect room = shadowed.shadowRoom();
            Drawable shade = new SupernovaStyle.RoundShade(BEHIND_SHADE, shadowed.cardRadius());
            card.setForeground(behind ? new android.graphics.drawable.InsetDrawable(shade, room.left, room.top,
                                                                                    room.right, room.bottom)
                                      : null);
            return;
        }
        card.setForeground(behind ? SupernovaStyle.behindShade(card, BEHIND_SHADE) : null);
    }

    /** The panel itself, inside the frames that only hold it. */
    private static View card(View content) {
        View at = content;
        while (!(at instanceof SupernovaStyle.ShadowRoom) && !(at.getBackground() instanceof SupernovaStyle.Box)
               && at instanceof ViewGroup && ((ViewGroup) at).getChildCount() == 1)
            at = ((ViewGroup) at).getChildAt(0);
        return at instanceof SupernovaStyle.ShadowRoom || at.getBackground() instanceof SupernovaStyle.Box ? at
                                                                                                             : content;
    }

    private static void modalState(List<WeakReference<Dialog>> windows) {
        List<String> kinds = new ArrayList<>();
        if (windows != null)
            for (WeakReference<Dialog> reference : windows) {
                Dialog dialog = reference.get();
                if (dialog != null)
                    kinds.add(KINDS.getOrDefault(dialog, "dialog"));
            }
        Diagnostics.modalState(kinds.size(),
                                                                        TextUtils.join(",", kinds));
    }

    private static Context owner(Context context) {
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            Context base = ((ContextWrapper)context).getBaseContext();
            if (base == context)
                break;
            context = base;
        }
        return context;
    }

    /** Every dialog this page has open. */
    static List<Dialog> open(Context context) {
        List<Dialog> open = new ArrayList<>();
        List<WeakReference<Dialog>> windows = WINDOWS.get(owner(context));
        if (windows != null)
            for (WeakReference<Dialog> window : windows)
                if (window.get() != null && window.get().isShowing())
                    open.add(window.get());
        return open;
    }

    public static Dialog top(Context context) {
        List<WeakReference<Dialog>> windows = WINDOWS.get(owner(context));
        if (windows != null)
            for (int i = windows.size() - 1; i >= 0; i--) {
                Dialog dialog = windows.get(i).get();
                if (dialog != null && dialog.isShowing())
                    return dialog;
            }
        return null;
    }

    /** Presentation only for retained credential/artwork dialogs; original listeners and inputs remain. */
    public static void styleNative(Dialog dialog) {
        Context c = dialog.getContext();
        Window window = dialog.getWindow();
        if (window == null)
            return;
        window.setBackgroundDrawable(dialogSurface(c));
        window.setDimAmount(.45f);
        trackNative(dialog);
        window.setLayout(TvLayout.dialogWidth(c), WindowManager.LayoutParams.WRAP_CONTENT);
        styleNativeChildren(window.getDecorView(), c);
    }

    /** Observe retained native windows without replacing their cancel/dismiss/action listeners. */
    private static void trackNative(Dialog dialog) {
        if (KINDS.containsKey(dialog))
            return;
        Context context = owner(dialog.getContext());
        Dialog parent = top(context);
        View opener = anchor(context);
        WeakReference<View> previous = new WeakReference<>(opener);
        String token = Diagnostics.focusEntry(opener, "native_dialog");
        KINDS.put(dialog, "native_dialog");
        View decor = dialog.getWindow().getDecorView();
        View.OnAttachStateChangeListener observer = new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                List<WeakReference<Dialog>> windows =
                    WINDOWS.computeIfAbsent(context, k -> new ArrayList<>());
                windows.removeIf(reference -> reference.get() == null || reference.get() == dialog);
                windows.add(new WeakReference<>(dialog));
                modalState(windows);
            }
            @Override
            public void onViewDetachedFromWindow(View view) {
                List<WeakReference<Dialog>> windows = WINDOWS.get(context);
                if (windows != null) {
                    windows.removeIf(reference -> reference.get() == null || reference.get() == dialog);
                    if (windows.isEmpty())
                        WINDOWS.remove(context);
                }
                modalState(windows);
                View target = previous.get();
                boolean restored = top(context) == parent && target != null && target.isAttachedToWindow() &&
                                   target.isShown() && target.isFocusable() && target.requestFocus();
                Diagnostics.focusRestored(
                    token, target, restored ? target : null, false, restored);
            }
        };
        decor.addOnAttachStateChangeListener(observer);
        if (decor.isAttachedToWindow())
            observer.onViewAttachedToWindow(decor);
    }

    private static void styleNativeChildren(View view, Context c) {
        if (view instanceof TextView) {
            TextView text = (TextView)view;
            if (!(view instanceof EditText)) {
                text.setTextColor(0xffd6e5ef);
                int title = c.getResources().getIdentifier("alertTitle", "id", "android");
                boolean heading =
                    view.getId() == androidx.appcompat.R.id.alertTitle || title != 0 && view.getId() == title;
                text.setTextSize(heading ? 24 : 16);
            }
            if (view instanceof Button) {
                TvButton.style(text, false);
                text.setSingleLine(false);
            }
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                styleNativeChildren(((ViewGroup)view).getChildAt(i), c);
    }

    public static Dialog read(Context c, String title, String body) {
        return read(c, title, body, null);
    }

    public static Dialog read(Context c, String title, String body, Bitmap referenceImage) {
        return readInternal(c, title, body, referenceImage, null, null);
    }

    /**
     * R224 (owner, 18 Dec; `full-description-0159-2/tv/01`, option 1): Full description is easier to read: a box
     * about 960 px wide (at 1080p) with a heading, the title in bold, then age badge · year · runtime · genres in the
     * soft label colour (30 px), then the text at 28 px on 46 px lines. The page behind is blurred; Back closes.
     */
    public static Dialog readDescription(Context c, String title, CharSequence facts, String body) {
        Dialog dialog = create(c, "reader");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll = new FadeBands.List(c); // P53: fades where it scrolls
        scroll.setBackground(dialogSurface(c));
        scroll.setFocusable(true);
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 28), dp(c, 24), dp(c, 28), dp(c, 26));
        TextView heading = new TextView(c);
        heading.setTag("description.title");
        heading.setText(title);
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(15);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setIncludeFontPadding(false);
        box.addView(heading);
        if (facts != null && facts.length() > 0) {
            TextView line = new TextView(c);
            line.setTag("description.facts");
            line.setText(facts);
            line.setTextColor(0xFFC9D3E6);
            line.setTextSize(15);
            line.setIncludeFontPadding(false);
            LinearLayout.LayoutParams lineSize = new LinearLayout.LayoutParams(-1, -2);
            lineSize.topMargin = dp(c, 8);
            box.addView(line, lineSize);
        }
        TextView text = new TextView(c);
        text.setTag("description.text");
        text.setText(body);
        text.setTextColor(Color.WHITE);
        text.setTextSize(14);
        androidx.core.widget.TextViewCompat.setLineHeight(text, dp(c, 23));
        LinearLayout.LayoutParams textSize = new LinearLayout.LayoutParams(-1, -2);
        textSize.topMargin = dp(c, 16);
        box.addView(text, textSize);
        scroll.addView(box);
        dialog.setContentView(scroll);
        dialog.show();
        Window w = dialog.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setDimAmount(.35f);
        int width = Math.min(dp(c, 480), c.getResources().getDisplayMetrics().widthPixels - dp(c, 48));
        int maximum = Math.round(TvLayout.safeHeight(c) * .8f);
        box.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        w.setLayout(width, Math.min(maximum, box.getMeasuredHeight()));
        BlurBehind.under(dialog);
        scroll.requestFocus();
        return dialog;
    }

    public static Dialog review(Context c, String title, String body, String confirmation, Runnable accepted) {
        return readInternal(c, title, body, null, confirmation, accepted);
    }

    private static Dialog readInternal(Context c, String title, String body, Bitmap referenceImage,
                                       String confirmation, Runnable accepted) {
        return readInternal(c, title, body, referenceImage, confirmation, accepted, null, -1);
    }

    private static Dialog readInternal(Context c, String title, String body, Bitmap referenceImage,
                                       String confirmation, Runnable accepted, String closeWord,
                                       int codePixels) {
        Dialog dialog = create(c, accepted == null ? "reader" : "review");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        panel.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 16));
        panel.setBackground(dialogSurface(c));
        TextView heading = new TextView(c);
        heading.setText(title);
        heading.setTextSize(24);
        heading.setTextColor(Color.WHITE);
        panel.addView(heading);
        ScrollView scroll = new FadeBands.List(c); // P53: fades where it scrolls
        TextView text = new TextView(c);
        text.setText(body);
        text.setTextColor(0xffd2e1ed);
        text.setTextSize(16);
        text.setPadding(0, dp(c, 14), 0, dp(c, 14));
        View content = text;
        if (referenceImage != null) {
            LinearLayout reference = new LinearLayout(c);
            reference.setGravity(Gravity.CENTER_VERTICAL);
            reference.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView image = new ImageView(c);
            image.setImageBitmap(referenceImage);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setContentDescription(closeWord == null
                                            ? "QR containing only report reference, category and timestamp"
                                            : "QR code to " + title);
            image.setTag("dialog.code");
            int side = codePixels > 0 ? codePixels : dp(c, 180);
            LinearLayout.LayoutParams picture = new LinearLayout.LayoutParams(side, side);
            picture.setMargins(dp(c, 16), dp(c, 12), 0, dp(c, 12));
            reference.addView(image, picture);
            content = reference;
        }
        scroll.addView(content);
        scroll.setFocusable(true);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout actions = new LinearLayout(c);
        String[] actionLabels;
        if (closeWord != null)
            actionLabels = confirmation == null ? new String[] {closeWord} : new String[] {closeWord, confirmation};
        else
            actionLabels = confirmation == null ? new String[] {"Close", "Copy"} : new String[] {"Back", confirmation};
        for (int index = 0; index < actionLabels.length; index++) {
            final int action = index;
            String label = actionLabels[index];
            TextView button = TvButton.create(c, label, () -> {}, false);
            // P83 (0.158.21): buttons inside a pop-up take the panel's colour, not the page's black.
            SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
            button.setSingleLine(false);
            button.setOnClickListener(v -> {
                if (action == 0)
                    dialog.dismiss();
                else if (accepted != null) {
                    if (dialog.isShowing()) {
                        dialog.dismiss();
                        accepted.run();
                    }
                } else {
                    ClipboardManager clipboard =
                        (ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null)
                        clipboard.setPrimaryClip(ClipData.newPlainText(title, body));
                    Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
            if (index > 0)
                size.leftMargin = dp(c, 10);
            actions.addView(button, size);
        }
        panel.addView(actions);
        dialog.setContentView(panel);
        dialog.show();
        Window w = dialog.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setDimAmount(.35f);
        int width = TvLayout.dialogWidth(c), maximum = Math.min(dp(c, 360), Math.round(TvLayout.safeHeight(c) * .8f));
        int inner = View.MeasureSpec.makeMeasureSpec(width - dp(c, 40), View.MeasureSpec.EXACTLY),
            natural = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        heading.measure(inner, natural);
        content.measure(inner, natural);
        actions.measure(inner, natural);
        int chrome = dp(c, 32) + heading.getMeasuredHeight() + actions.getMeasuredHeight(),
            contentHeight = Math.min(content.getMeasuredHeight(), Math.max(dp(c, 40), maximum - chrome));
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, contentHeight));
        w.setLayout(width, chrome + contentHeight);
        if (closeWord != null)
            actions.getChildAt(actions.getChildCount() - 1).requestFocus();
        else if (accepted == null)
            scroll.requestFocus();
        else
            actions.getChildAt(0).requestFocus();
        return dialog;
    }

    /**
     * A floating list where OK ticks and unticks, staying open (scanning rules `02` v2: Skip folders named), each row
     * with its own icon; "— " labels are headings and NOTE labels plain help lines.
     */
    public static Dialog chooseMany(Context c, String title, String[] labels, String[] icons, Set<Integer> checked,
                                    IntConsumer action) {
        return choose(c, title, labels, icons, -1, checked, false, null, action);
    }

    public static Dialog choose(Context c, String title, String[] labels, int selected, IntConsumer action) {
        return choose(c, title, labels, selected,
                      selected < 0 ? Collections.emptySet() : Collections.singleton(selected),
                      action);
    }

    public static Dialog choose(Context c, String title, String[] labels, int selected, Set<Integer> checked,
                                IntConsumer action) {
        return choose(c, title, labels, selected, checked, true, action);
    }

    public static Dialog choose(Context c, String title, String[] labels, int selected, Set<Integer> checked,
                                boolean dismissOnSelect, IntConsumer action) {
        return choose(c, title, labels, null, selected, checked, dismissOnSelect, null, action);
    }

    /** As {@link #choose(Context, String, String[], int, Set, IntConsumer)}, with an icon of its own per item. */
    public static Dialog choose(Context c, String title, String[] labels, String[] icons, int selected,
                                IntConsumer action) {
        return choose(c, title, labels, icons, selected, Collections.emptySet(), true, null, action);
    }

    /**
     * A menu beside the button that opened it (RULES §10; D1, F6, F16): an icon per item (no two alike), the tick on
     * the right for the current choice, as wide as its longest item. Labels starting with "— " are group headings.
     */
    public static Dialog menu(Context c, View anchor, String title, String[] labels, String[] icons, int ticked,
                              IntConsumer action) {
        Set<Integer> checked = ticked < 0 ? Collections.emptySet() : Collections.singleton(ticked);
        return choose(c, title, labels, icons, ticked, checked, true, anchor, action);
    }

    /** As above, with any number of ticks; the focus is on {@code focus}. */
    public static Dialog menu(Context c, View anchor, String title, String[] labels, String[] icons, int focus,
                              Set<Integer> ticked, IntConsumer action) {
        return choose(c, title, labels, icons, focus, ticked, true, anchor, action);
    }

    /**
     * A floating list that stays open behind the pop-up an item opens (About's Services and licences, `18`, `19`):
     * an icon per item, "— " headings, "name\tdetail" rows, the search line when long. Back closes it.
     */
    public static Dialog list(Context c, String title, String[] labels, String[] icons, IntConsumer action) {
        return choose(c, title, labels, icons, -1, Collections.emptySet(), false, null, action);
    }

    /**
     * A menu that drops down under the toolbar button that opened it (library pages: "menus open under the button
     * pressed"), with any number of ticks and the focus on {@code focus}. A label of just "— " is a plain line that
     * sets the foot action apart (RULES §10).
     */
    public static Dialog menuBelow(Context c, View anchor, String title, String[] labels, String[] icons,
                                   Set<Integer> ticked, int focus, boolean dismissOnSelect, IntConsumer action) {
        return menuBelow(c, anchor, title, labels, icons, ticked, focus, dismissOnSelect, false, action);
    }

    /** As above; {@code searchable} lists (genres, services) gain the search line above 12 items (RULES §9). */
    public static Dialog menuBelow(Context c, View anchor, String title, String[] labels, String[] icons,
                                   Set<Integer> ticked, int focus, boolean dismissOnSelect, boolean searchable,
                                   IntConsumer action) {
        dropBelow = true;
        menuSearch = searchable;
        try {
            return choose(c, title, labels, icons, focus, ticked, dismissOnSelect, anchor, action);
        } finally {
            dropBelow = false;
            menuSearch = true;
        }
    }

    /** Where a pop-up sits on the screen, from its own window's settings. */
    public static android.graphics.Rect frameOf(Dialog dialog) {
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        int screen = dialog.getContext().getResources().getDisplayMetrics().widthPixels;
        boolean fromRight = (at.gravity & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.RIGHT;
        int left = fromRight ? screen - at.x - at.width : at.x;
        return new android.graphics.Rect(left, at.y, left + at.width, at.y + at.height);
    }

    /**
     * R257 (owner, 19 Dec; replaces R86 and 13 Nov's "beside the panel"): a list opened from a side panel or menu
     * opens on top of it, over the same spot: its top, and at least its width; the panel stays darkened behind. A
     * wider list keeps the panel's right edge at the right of the screen, else its left. {x, y, width}. Pure.
     */
    static int[] onTop(android.graphics.Rect panel, int width, int screenWidth, int margin, boolean docked) {
        int wide = Math.max(width, panel.width());
        int x = docked ? panel.right - wide : Math.min(panel.left, screenWidth - margin - wide);
        return new int[] {Math.max(margin, x), panel.top, wide};
    }

    /** Where the side panel on top is, for a picker that opens on it (R257); null when none is open. */
    static android.graphics.Rect panelBehind(Context c) {
        Dialog under = top(c);
        return under != null && under.getWindow() != null && sidePanel(under) ? frameOf(under) : null;
    }

    private static boolean sidePanel(Dialog dialog) {
        return dialog.getWindow().getDecorView().findViewWithTag("floating.panel") != null;
    }

    /** Set only while {@link #menuBelow} builds its menu. */
    private static boolean dropBelow;
    /** Grouped menus such as Sort never get the search line (RULES §9). */
    private static boolean menuSearch = true;

    private static Dialog choose(Context c, String title, String[] labels, String[] icons, int selected,
                                 Set<Integer> checked, boolean dismissOnSelect, View anchor, IntConsumer action) {
        // P98 (RULES §9): the shared choice list floats on the right, level with the row that opened it.
        View opener = anchor == null ? anchor(c) : null;
        // R257: a list opened from a row of a side panel, or of the Filters menu, opens on top of it.
        View from = anchor == null ? opener : anchor;
        Dialog under = top(c);
        boolean inside = from != null && under != null && under.getWindow() != null
            && from.getRootView() == under.getWindow().getDecorView();
        boolean onTop = inside && (sidePanel(under) || dropBelow && anchor == null);
        android.graphics.Rect panelAt = onTop ? frameOf(under) : null;
        Dialog d = create(c, "choice");
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = dp(c, 12);
        panel.setPadding(pad, pad, Math.round(pad * 1.2f), pad);
        // Shared choice list: the one panel surface, charcoal at 95% with the faint edge (RULES §9, §11).
        panel.setBackground(SupernovaStyle.glass(c));
        panel.setClipChildren(false);
        panel.setClipToPadding(false);
        // Approved global rule (2 Nov 2026): pop-up menus have no title; the title only names the menu for accessibility.
        panel.setContentDescription(title);
        ScrollView scroll = new FadeBands.List(c) {
            @Override
            protected void dispatchDraw(Canvas canvas) {
                // The surrounding panel permits outward focus glow, but scrolling rows must
                // remain inside this viewport and never paint over fixed header/footer controls.
                int checkpoint = canvas.save();
                canvas.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
                super.dispatchDraw(canvas);
                canvas.restoreToCount(checkpoint);
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout rows = new LinearLayout(c);
        rows.setOrientation(android.widget.LinearLayout.VERTICAL);
        rows.setTag(CHOICE_ROWS);
        scroll.addView(rows);
        TextView search = menuSearch && ChoiceListSearch.shown(labels) ? searchRow(c, title) : null;
        if (search != null)
            panel.addView(search, new LinearLayout.LayoutParams(-1, dp(c, 37)));
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        View initial = null;
        int height = search == null ? 60 : 97;
        int footerHeight = 0;
        java.util.List<ViewGroup> paths = new java.util.ArrayList<>();
        boolean[] opens = new boolean[labels.length];
        for (int i = 0; i < labels.length; i++) {
            opens[i] = labels[i].startsWith(OPENS);
            if (opens[i]) {
                labels[i] = labels[i].substring(OPENS.length());
            }
        }
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            if (labels[i].startsWith(NOTE)) {
                // A plain line of help at the foot (Restore's "Backups from another device…"): wraps, never a heading.
                TextView note = new TextView(c);
                note.setTag(i);
                note.setText(labels[i].substring(NOTE.length()));
                note.setTextColor(SupernovaStyle.TEXT_SECONDARY);
                note.setTextSize(11);
                int inset = SupernovaStyle.dp(c, SupernovaStyle.ROW_INSET_DP);
                note.setPadding(inset, dp(c, 4), inset, dp(c, 6));
                rows.addView(note, new LinearLayout.LayoutParams(-1, -2));
                height += 16 * (1 + labels[i].length() / 48) + 10;
                continue;
            }
            boolean group = labels[i].startsWith("— ");
            if (labels[i].equals("— ")) {
                // A single action at the foot is set apart by a plain line, no heading (RULES §10).
                View line = new View(c);
                line.setTag(i);
                line.setBackgroundColor(SupernovaStyle.HEADING_LINE);
                LinearLayout.LayoutParams lineSize = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1) / 2));
                lineSize.topMargin = dp(c, 6);
                lineSize.bottomMargin = dp(c, 6);
                rows.addView(line, lineSize);
                height += 13;
                continue;
            }
            boolean enabled = !group && !labels[i].endsWith(" — unavailable");
            if (group) {
                View heading = SupernovaStyle.groupHeading(c, labels[i].substring(2), 11);
                heading.setTag(i);
                if (MenuPath.is(labels[i]))
                    paths.add((ViewGroup)heading);
                rows.addView(i == 0 ? SupernovaStyle.topHeading(heading) : heading);
                height += Math.round(SupernovaStyle.headingDp(c, i == 0));
                continue;
            }
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(SupernovaStyle.dp(c, SupernovaStyle.ROW_INSET_DP), 0,
                           SupernovaStyle.dp(c, SupernovaStyle.ROW_INSET_DP), 0);
            row.setBackground(focus(c));
            row.setFocusable(enabled);
            row.setFocusableInTouchMode(enabled);
            row.setEnabled(enabled);
            row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            row.setAlpha(enabled ? 1f : group ? 1f : .4f);
            Diagnostics.semantic(row, "dialog.choice." + i);
            // R190: an empty icon name means a value that needs no icon (a list of values, RULES §15 note).
            boolean noIcon = icons != null && i < icons.length && icons[i] != null && icons[i].isEmpty();
            if (!group && !noIcon) {
                ImageView icon = new ImageView(c);
                String iconLabel = title.equals(c.getString(com.archos.mediacenter.video.R.string.menu_audio)) ? "Audio"
                                   : title.equals(c.getString(com.archos.mediacenter.video.R.string.menu_subtitles))
                                       ? "Subtitles"
                                       : labels[i];
                boolean own = icons != null && i < icons.length && icons[i] != null;
                icon.setImageDrawable(PreviewIcon.of(own ? icons[i] : iconLabel));
                row.addView(icon, new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
            }
            // P98: a label "first\nsecond" is a two-line row: the second line quieter and smaller (Restore's backups).
            // 18, 19 (About's lists): "name\tdetail" puts a quieter detail in a second column (e.g. the licence).
            String[] columns = (group ? labels[i].substring(2) : labels[i]).split("\t", 2);
            String[] lines = columns[0].split("\n", 2);
            TextView label = new TextView(c);
            label.setText(lines[0]);
            label.setTag("preview-label:" + i);
            label.setTextSize(group ? 11 : 14);
            label.setTextColor(group ? 0xff8aaec5 : Color.WHITE);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.leftMargin = group ? 0 : dp(c, 10);
            if (lines.length > 1) {
                LinearLayout both = new LinearLayout(c);
                both.setOrientation(LinearLayout.VERTICAL);
                both.addView(label, new LinearLayout.LayoutParams(-1, -2));
                TextView second = new TextView(c);
                second.setText(lines[1]);
                second.setTag("preview-second:" + i);
                second.setTextSize(12);
                second.setTextColor(SupernovaStyle.TEXT_SECONDARY);
                second.setSingleLine(true);
                second.setEllipsize(TextUtils.TruncateAt.END);
                both.addView(second, new LinearLayout.LayoutParams(-1, -2));
                row.addView(both, lp);
            } else
                row.addView(label, lp);
            boolean value = columns.length > 1 && columns[1].startsWith("\t");
            if (value) {
                TextView shown = new TextView(c);
                shown.setText(columns[1].trim());
                shown.setTag("preview-value:" + i);
                shown.setTextSize(14);
                shown.setTextColor(SupernovaStyle.TEXT_SECONDARY);
                shown.setGravity(Gravity.END);
                LinearLayout.LayoutParams room = new LinearLayout.LayoutParams(0, -2, 1);
                room.leftMargin = dp(c, 16);
                room.rightMargin = dp(c, 4);
                row.addView(shown, room);
                lp.width = -2;
                lp.weight = 0;
            } else if (columns.length > 1) {
                TextView detail = new TextView(c);
                detail.setText(columns[1]);
                detail.setTag("preview-detail:" + i);
                detail.setTextSize(12);
                detail.setTextColor(SupernovaStyle.TEXT_SECONDARY);
                detail.setSingleLine(true);
                detail.setEllipsize(TextUtils.TruncateAt.END);
                row.addView(detail, new LinearLayout.LayoutParams(0, -2, 1));
            }
            if (opens[i]) {
                TextView chevron = new TextView(c);
                chevron.setTag("preview-opens:" + i);
                chevron.setText("›");
                chevron.setTextSize(16);
                chevron.setTextColor(Color.WHITE);
                chevron.setGravity(Gravity.CENTER);
                row.addView(chevron, new LinearLayout.LayoutParams(dp(c, 18), -2));
            } else if (!group) {
                ImageView check = new ImageView(c);
                check.setTag("preview-check:" + i);
                check.setImageDrawable(new PreviewIcon("check"));
                check.setVisibility(checked.contains(i) ? View.VISIBLE : View.INVISIBLE);
                row.addView(check, new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
            }
            row.setTag(i);
            if (!group)
                whiteFillFocus(c, row);
            if (!group)
                Marquee.follow(row, rowLines(row));
            row.setContentDescription(labels[i].replaceAll("\t+", ", ") + (checked.contains(i) ? ", selected" : ""));
            row.setOnClickListener(v -> {
                if (dismissOnSelect && !opens[index])
                    d.dismiss();
                action.accept(index);
            });
            int rh = group ? 25 : labels[i].contains("\n") ? 54 : 37;
            height += rh;
            if (i == labels.length - 1 && labels[i].equals("Done")) {
                View doneDivider = new View(c);
                doneDivider.setBackgroundColor(0x50426a80);
                LinearLayout.LayoutParams dividerSize = new LinearLayout.LayoutParams(-1, dp(c, 1));
                dividerSize.topMargin = dp(c, 10);
                dividerSize.bottomMargin = dp(c, 8);
                panel.addView(doneDivider, dividerSize);
                panel.addView(row, new LinearLayout.LayoutParams(-1, dp(c, rh)));
                footerHeight = dp(c, rh + 19);
                height += 19;
            } else
                rows.addView(row, new LinearLayout.LayoutParams(-1, dp(c, rh)));
            if (enabled && (initial == null || i == selected))
                initial = row;
        }
        d.setContentView(panel);
        d.show();
        Window w = d.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(.32f);
        Paint measure = new Paint();
        measure.setTextSize(14 * c.getResources().getDisplayMetrics().scaledDensity);
        int longest = 0;
        for (String label : labels)
            if (label.contains(VALUE))
                // What a title is tagged with never widens the menu; only "None yet" is sure of its room.
                longest = Math.max(longest, (int)Math.ceil(measure.measureText(
                    label.contains(WHOLE_VALUE) ? label.replace(WHOLE_VALUE, "      ")
                                                : label.substring(0, label.indexOf(VALUE)) + "      None yet")));
            else if (!label.startsWith("— ") && !label.startsWith(NOTE))
                for (String line : label.split("\n")) {
                    // A second line's letters are 12 to the first line's 14.
                    float share = label.indexOf(line) > 0 ? 12f / 14 : line.contains("\t") ? 1.6f : 1f;
                    longest = Math.max(longest,
                                       (int)Math.ceil(measure.measureText(line.replace("\t", "      ")) * share));
                }
        // Approved global rule: width = longest item (icon + text + tick) + breathing room, between 360px and 40% of the screen.
        int sides = pad + Math.round(pad * 1.2f);
        int width = SupernovaStyle.menuWidth(c, Math.max(longest + dp(c, 18 + 10 + 18 + 6), MenuPath.wanted(paths)),
                                             sides);
        MenuPath.fit(paths, width - sides);
        int chrome = pad * 2;
        int maxHeight = c.getResources().getDisplayMetrics().heightPixels - dp(c, 48);
        // P98 (owner, 6 Dec; RULES §11): sized to what it holds, measured, so the space under the last line is the
        // panel's own padding, the same as above the first (a wrapped note used to leave about 90 px spare).
        rows.measure(View.MeasureSpec.makeMeasureSpec(width - pad - Math.round(pad * 1.2f), View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int searchLine = search == null ? 0 : dp(c, 37);
        int content = rows.getMeasuredHeight() + searchLine + footerHeight + chrome;
        int menuHeight = Math.min(content, maxHeight);
        // Docked at the right below the top bar, sized to its content (owner rule: long lists open the side panel).
        int screenWidth = c.getResources().getDisplayMetrics().widthPixels;
        int screenHeight = c.getResources().getDisplayMetrics().heightPixels;
        int top = Math.round(screenHeight * 56f / 540f);
        menuHeight = Math.min(menuHeight, screenHeight - top - dp(c, 20));
        WindowManager.LayoutParams params = w.getAttributes();
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = Math.max(dp(c, 14), screenWidth - width - Math.round(screenWidth * 28f / 960f));
        params.y = top;
        if (!dropBelow && anchor == null && opener != null && opener.isAttachedToWindow()) {
            int[] at = new int[2];
            opener.getLocationOnScreen(at);
            params.y = levelWith(at[1], menuHeight, top, screenHeight - dp(c, 20), pad);
        }
        if (onTop) {
            int[] place = onTop(panelAt, width, screenWidth, dp(c, 14), sidePanel(under));
            params.x = place[0];
            params.y = place[1];
            width = place[2];
            menuHeight = Math.min(content, screenHeight - place[1] - dp(c, 20));
        } else if (dropBelow && anchor != null && anchor.isAttachedToWindow()) {
            // Under the toolbar button pressed, its left edge on the button's (library pages).
            int[] at = new int[2];
            anchor.getLocationOnScreen(at);
            int below = at[1] + anchor.getHeight() + dp(c, 6);
            params.x = Math.max(dp(c, 14), Math.min(at[0], screenWidth - width - dp(c, 14)));
            params.y = below;
            menuHeight = Math.min(menuHeight, screenHeight - below - dp(c, 14));
        } else if (anchor != null && anchor.isAttachedToWindow()) {
            // Beside its button, never in a corner (D1): to the right if there is room, else left, below, above.
            // R73: from what is seen (a focused card's grown artwork and its ring), with the hero More menu's gap.
            int[] seen = PreviewMenuPlacement.visibleFrame(anchor);
            int[] place = PreviewMenuPlacement.place(width, menuHeight, seen[0], seen[1], seen[2], seen[3],
                                                     screenWidth, screenHeight, dp(c, 14),
                                                     dp(c, Math.round(PreviewMenuPlacement.GAP_DP)));
            params.x = place[0];
            params.y = place[1];
            menuHeight = Math.min(menuHeight, place[3]);
        }
        w.setAttributes(params);
        w.setDimAmount(.35f);
        // The search line sits above the list, so the list's own area is that much shorter.
        int searchHeight = search == null ? 0 : dp(c, 37);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            -1, Math.max(dp(c, 30), menuHeight - chrome - footerHeight - searchHeight)));
        w.setLayout(width, menuHeight);
        if (search != null) {
            final int listLeft = params.x;
            search.setOnClickListener(v -> {
                String query = search.getTag() instanceof String ? (String)search.getTag() : "";
                PreviewTextInput.showLive(c, ChoiceListSearch.prompt(title), query, listLeft - dp(c, 12), typed -> {
                    search.setTag(typed);
                    search.setText(typed.trim().isEmpty() ? ChoiceListSearch.prompt(title) : typed);
                    filterRows(rows, labels, typed);
                });
            });
        }
        if (initial != null)
            initial.requestFocus();
        return d;
    }

    /** Every line of words in a choice row (label, second line, detail), for P123's scrolling. */
    static TextView[] rowLines(ViewGroup row) {
        java.util.List<TextView> lines = new java.util.ArrayList<>();
        collectLines(row, lines);
        return lines.toArray(new TextView[0]);
    }

    private static void collectLines(ViewGroup group, java.util.List<TextView> lines) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView && child.getTag() instanceof String
                && ((String) child.getTag()).startsWith("preview-"))
                lines.add((TextView) child);
            else if (child instanceof ViewGroup)
                collectLines((ViewGroup) child, lines);
        }
    }

    /** The search line at the top of a long choice list: OK opens the keyboard beside the list. */
    private static TextView searchRow(Context c, String title) {
        TextView search = new TextView(c);
        search.setText(ChoiceListSearch.prompt(title));
        search.setTag("");
        search.setTextSize(14);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        search.setEllipsize(TextUtils.TruncateAt.END);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(SupernovaStyle.dp(c, SupernovaStyle.ROW_INSET_DP), 0,
                          SupernovaStyle.dp(c, SupernovaStyle.ROW_INSET_DP), 0);
        search.setCompoundDrawablePadding(dp(c, 10));
        PreviewIcon icon = new PreviewIcon("search");
        icon.setBounds(0, 0, dp(c, 18), dp(c, 18));
        search.setCompoundDrawables(icon, null, null, null);
        search.setBackground(focus(c));
        search.setFocusable(true);
        search.setFocusableInTouchMode(true);
        Diagnostics.semantic(search, "dialog.choice.search");
        return search;
    }

    /** Shows only the rows that match; group headings hide while a search is typed. */
    private static void filterRows(LinearLayout rows, String[] labels, String query) {
        boolean searching = query != null && !query.trim().isEmpty();
        for (int n = 0; n < rows.getChildCount(); n++) {
            View child = rows.getChildAt(n);
            if (!(child.getTag() instanceof Integer))
                continue;
            int index = (Integer)child.getTag();
            if (index < 0 || index >= labels.length)
                continue;
            boolean visible = ChoiceListSearch.heading(labels[index])
                ? !searching
                : ChoiceListSearch.matches(labels[index], query);
            child.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private static View anchor(Context c) {
        Dialog parent = top(c);
        if (parent != null && parent.getCurrentFocus() != null)
            return parent.getCurrentFocus();
        Context owner = owner(c);
        return owner instanceof Activity ? ((Activity)owner).getCurrentFocus() : null;
    }

    /**
     * P86 (RULES §11; 0.158.20): the focused row of a menu or list is filled white with black text and icons, never a
     * white outline. Every text and icon in the row follows the row's focus.
     */
    public static void whiteFillFocus(Context c, ViewGroup row) {
        row.setBackground(SupernovaStyle.focusFill(c, SupernovaStyle.SMALL_BOX_RADIUS_DP));
        View.OnFocusChangeListener before = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((view, focused) -> {
            paintRow(row, focused);
            if (before != null)
                before.onFocusChange(view, focused);
        });
        paintRow(row, row.isFocused());
    }

    private static void paintRow(ViewGroup row, boolean focused) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child instanceof TextView) {
                TextView text = (TextView)child;
                Object rest = text.getTag(com.archos.mediacenter.video.R.id.supernova_rest_colour);
                if (rest == null) {
                    rest = text.getCurrentTextColor();
                    text.setTag(com.archos.mediacenter.video.R.id.supernova_rest_colour, rest);
                }
                // A quieter value (Tags) stays quieter; Filters' white ones are black there, as the row's name is.
                boolean quiet = (Integer)rest == SupernovaStyle.TEXT_SECONDARY && text.getTag() instanceof String &&
                                ((String)text.getTag()).startsWith("preview-value:");
                text.setTextColor(!focused ? (Integer)rest
                                  : quiet ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : SupernovaStyle.FOCUS_TEXT);
            } else if (child instanceof ImageView && keepsColour(child)) {
                continue;
            } else if (child instanceof ImageView) {
                if (focused)
                    ((ImageView)child).setColorFilter(SupernovaStyle.FOCUS_TEXT,
                                                      android.graphics.PorterDuff.Mode.SRC_IN);
                else
                    ((ImageView)child).clearColorFilter();
            } else if (child instanceof ViewGroup) {
                paintRow((ViewGroup)child, focused);
            }
        }
    }

    /** R89: logos (streaming services) keep their colours; the focus colour never reaches them. */
    static boolean keepsColour(View view) {
        return Boolean.TRUE.equals(view.getTag(com.archos.mediacenter.video.R.id.supernova_keep_colour));
    }

    public static Drawable menuSurface(Context c) {
        return SupernovaStyle.glass(c);
    }

    /** Membership states use a plain white plus/check rather than a second generic row icon. */
    public static void updateMembership(Dialog dialog, Set<Integer> checked, int count) {
        if (dialog == null || dialog.getWindow() == null)
            return;
        View root = dialog.getWindow().getDecorView();
        for (int i = 0; i < count; i++) {
            ImageView mark = root.findViewWithTag("preview-check:" + i);
            if (mark == null)
                continue;
            android.view.ViewGroup row = (android.view.ViewGroup)mark.getParent();
            if (row.getChildCount() > 0 && row.getChildAt(0) instanceof ImageView)
                row.getChildAt(0).setVisibility(View.GONE);
            mark.setImageDrawable(new PreviewIcon(checked.contains(i) ? "check" : "plus"));
            mark.setColorFilter(Color.WHITE);
            mark.setVisibility(View.VISIBLE);
            TextView label = root.findViewWithTag("preview-label:" + i);
            row.setContentDescription(label.getText() + (checked.contains(i) ? ", selected" : ", not selected"));
        }
    }

    private static final String CHOICE_ROWS = "choice.rows";
    /** A label starting with this is a plain wrapping line of help, not a choice or heading. */
    public static final String NOTE = "\u2139 ";
    /** A label starting with this opens a list on top of its menu, which stays open: › in place of the tick. */
    /** #278 (owner, 25 Dec): between a row's name and the value at its right, quieter and cut short with "…". */
    public static final String VALUE = "\t\t";
    /** The same for a value of fixed words, which the menu is wide enough for ("For the whole show"). */
    public static final String WHOLE_VALUE = "\t\t\t";
    public static final String OPENS = "\u203a ";

    /**
     * A folder's name as a row's words. One that happens to begin the way a heading or a note does ("— Films") stays a
     * row that can be pressed: a mark nobody sees goes before it.
     */
    public static String name(String name)
    {
        boolean marked = name.startsWith("— ") || name.startsWith(NOTE) || name.startsWith(OPENS);
        return (marked ? "\u2060" : "") + name.replace('\t', ' ').replace('\n', ' ');
    }
    private static final String CHOSEN_HEADING = "choice.chosen.heading";
    private static final String ALL_HEADING = "choice.all.heading";

    /**
     * R258 (owner, 19 Dec; replaces RULES §9's glide): in a list where you can tick several, what is ticked comes first
     * under "Chosen", A–Z, then everything else under {@code everything} ("All Genres"). Called once, when the list
     * opens: ticking changes only the tick, so nothing moves under the remote until the list is next opened. The
     * first {@code pinned} rows (Match) stay on top.
     */
    public static void chosenFirst(Dialog dialog, Set<Integer> checked, String[] labels, String everything,
                                   int pinned) {
        if (dialog == null || dialog.getWindow() == null || checked.isEmpty() && pinned == 0)
            return;
        View found = dialog.getWindow().getDecorView().findViewWithTag(CHOICE_ROWS);
        if (!(found instanceof LinearLayout))
            return;
        LinearLayout rows = (LinearLayout)found;
        View focused = rows.findFocus();
        List<View> first = new ArrayList<>();
        List<View> chosen = new ArrayList<>();
        List<View> others = new ArrayList<>();
        for (int n = 0; n < rows.getChildCount(); n++) {
            View child = rows.getChildAt(n);
            int index = child.getTag() instanceof Integer ? (Integer)child.getTag() : Integer.MAX_VALUE;
            (index < pinned ? first : child.isFocusable() && checked.contains(index) ? chosen : others).add(child);
        }
        chosen.sort((a, b) -> labels[(Integer)a.getTag()].compareToIgnoreCase(labels[(Integer)b.getTag()]));
        rows.removeAllViews();
        for (View row : first)
            rows.addView(row);
        int added = 0;
        if (!chosen.isEmpty()) {
            View heading = sectionHeading(rows.getContext(), "Chosen", CHOSEN_HEADING);
            added += Math.round(SupernovaStyle.headingDp(rows.getContext(), first.isEmpty()));
            rows.addView(first.isEmpty() ? SupernovaStyle.topHeading(heading) : heading);
        }
        for (View row : chosen)
            rows.addView(row);
        if (!others.isEmpty()) {
            View heading = sectionHeading(rows.getContext(), everything, ALL_HEADING);
            added += Math.round(SupernovaStyle.headingDp(rows.getContext(), rows.getChildCount() == 0));
            rows.addView(rows.getChildCount() == 0 ? SupernovaStyle.topHeading(heading) : heading);
        }
        for (View row : others)
            rows.addView(row);
        grow(dialog, rows, dp(rows.getContext(), added));
        View start = pinned > 0 || chosen.isEmpty() ? focused : chosen.get(0);
        if (start != null)
            start.requestFocus();
    }

    private static View sectionHeading(Context c, String title, String tag) {
        View heading = SupernovaStyle.groupHeading(c, title, SupernovaStyle.GROUP_HEADING_SP);
        heading.setTag(tag);
        return heading;
    }

    /** Makes a list's window taller by what was added to it, as far as the screen allows. */
    private static void grow(Dialog dialog, LinearLayout rows, int more) {
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        int foot = rows.getResources().getDisplayMetrics().heightPixels - dp(rows.getContext(), 20);
        int growth = Math.max(0, Math.min(more, foot - at.y - at.height));
        View scroll = (View)rows.getParent();
        if (growth == 0 || at.height <= 0 || scroll.getLayoutParams() == null)
            return;
        scroll.getLayoutParams().height += growth;
        scroll.requestLayout();
        dialog.getWindow().setLayout(at.width, at.height + growth);
    }

    public static void updateChecks(Dialog dialog, Set<Integer> checked) {
        if (dialog == null || dialog.getWindow() == null)
            return;
        updateChecks(dialog.getWindow().getDecorView(), checked);
    }

    private static void updateChecks(View view, Set<Integer> checked) {
        Object tag = view.getTag();
        if (tag instanceof String && ((String)tag).startsWith("preview-check:")) {
            int index = Integer.parseInt(((String)tag).substring(14));
            view.setVisibility(checked.contains(index) ? View.VISIBLE : View.INVISIBLE);
            View parent = (View)view.getParent();
            CharSequence description = parent.getContentDescription();
            if (description != null)
                parent.setContentDescription(description.toString().replace(", selected", "") +
                                             (checked.contains(index) ? ", selected" : ""));
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                updateChecks(((ViewGroup)view).getChildAt(i), checked);
    }

    /**
     * R87 (owner, 11 Dec: Match as two chips, Any · All, P79's rule for two choices): adds the chips to row
     * {@code index} of a choice list, right-aligned; Left / Right or OK moves between them and reports the choice.
     * The chosen chip is filled (dark on the focused white row, soft white at rest); the other is plain.
     */
    public static View inlineChips(Dialog dialog, int index, String[] names, int chosen, IntConsumer changed) {
        if (dialog == null || dialog.getWindow() == null)
            return null;
        View label = dialog.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
        if (label == null || !(label.getParent() instanceof LinearLayout))
            return null;
        LinearLayout row = (LinearLayout) label.getParent();
        Context c = row.getContext();
        LinearLayout chips = new LinearLayout(c);
        chips.setTag("preview-chips:" + index);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        int[] picked = {chosen};
        Runnable paint = () -> {
            boolean focused = row.hasFocus() || row.isFocused();
            for (int n = 0; n < chips.getChildCount(); n++) {
                TextView chip = (TextView) chips.getChildAt(n);
                boolean on = n == picked[0];
                GradientDrawable fill = new GradientDrawable();
                fill.setCornerRadius(dp(c, 7));
                fill.setColor(on ? (focused ? SupernovaStyle.FOCUS_TEXT : FloatingPanel.CHIP_REST) : Color.TRANSPARENT);
                chip.setBackground(fill);
                chip.setTextColor(on && focused ? Color.WHITE : focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            }
        };
        for (String name : names) {
            TextView chip = new TextView(c);
            chip.setText(name);
            chip.setTag("preview-chip:" + name);
            chip.setTextSize(13);
            chip.setSingleLine(true);
            chip.setIncludeFontPadding(false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(c, 10), 0, dp(c, 10), 0);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, dp(c, 23));
            size.leftMargin = dp(c, 4);
            chips.addView(chip, size);
        }
        View check = row.findViewWithTag("preview-check:" + index);
        int at = check == null ? row.getChildCount() : row.indexOfChild(check);
        row.addView(chips, at, new LinearLayout.LayoutParams(-2, -1));
        if (check != null)
            check.setVisibility(View.GONE);
        View.OnFocusChangeListener before = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((v, has) -> {
            if (before != null)
                before.onFocusChange(v, has);
            paint.run();
        });
        row.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
                return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                int next = key == KeyEvent.KEYCODE_DPAD_LEFT ? 0 : names.length - 1;
                if (next != picked[0]) {
                    picked[0] = next;
                    paint.run();
                    changed.accept(next);
                }
            }
            return true;
        });
        chips.setTag(com.archos.mediacenter.video.R.id.panel_button_picked, picked);
        paint.run();
        return chips;
    }

    /**
     * R249, R250: gives row {@code index} of a choice list a value on the right stepped with Left / Right, "‹ 1994 ›":
     * the arrows soft at rest, in the row's ink while it is focused.
     */
    public static void inlineStepper(Dialog dialog, int index, String value, IntConsumer step) {
        View label = dialog == null || dialog.getWindow() == null ? null
            : dialog.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
        if (label == null || !(label.getParent() instanceof LinearLayout))
            return;
        LinearLayout row = (LinearLayout) label.getParent();
        Context c = row.getContext();
        TextView shown = new TextView(c);
        shown.setTag("preview-step:" + index);
        shown.setTextSize(14);
        shown.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        shown.setSingleLine(true);
        shown.setIncludeFontPadding(false);
        shown.setContentDescription(value);
        View check = row.findViewWithTag("preview-check:" + index);
        int at = check == null ? row.getChildCount() : row.indexOfChild(check);
        row.addView(shown, at, new LinearLayout.LayoutParams(-2, -2));
        if (check != null)
            check.setVisibility(View.GONE);
        View.OnFocusChangeListener before = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((v, has) -> {
            if (before != null)
                before.onFocusChange(v, has);
            paintStep(row, shown);
        });
        row.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
                return false;
            if (event.getAction() == KeyEvent.ACTION_DOWN)
                step.accept(key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            return true;
        });
        paintStep(row, shown);
    }

    /** The value of a row that opens a list, beside its › ({@link #OPENS}); set again whenever it changes. */
    static void value(Dialog dialog, int index, String value) {
        View root = dialog == null || dialog.getWindow() == null ? null : dialog.getWindow().getDecorView();
        View chevron = root == null ? null : root.findViewWithTag("preview-opens:" + index);
        if (chevron == null)
            return;
        LinearLayout row = (LinearLayout) chevron.getParent();
        TextView label = row.findViewWithTag("preview-label:" + index);
        TextView shown = row.findViewWithTag("preview-value:" + index);
        if (shown == null) {
            shown = new TextView(row.getContext());
            shown.setTag("preview-value:" + index);
            shown.setTextSize(14);
            shown.setTextColor(Color.WHITE);
            shown.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
            shown.setSingleLine(true);
            shown.setEllipsize(TextUtils.TruncateAt.END);
            shown.setMaxWidth(dp(row.getContext(), 130));
            row.addView(shown, row.indexOfChild(chevron), new LinearLayout.LayoutParams(-2, -2));
        }
        shown.setText(value);
        row.setContentDescription(label.getText() + ", " + value);
        paintRow(row, row.isFocused());
    }

    /** The words of a menu's {@link #NOTE}; null hides it. */
    public static void updateNote(Dialog dialog, int index, String words) {
        View note = dialog == null || dialog.getWindow() == null ? null
            : dialog.getWindow().getDecorView().findViewWithTag(index);
        if (note instanceof TextView) {
            ((TextView) note).setText(words == null ? "" : words);
            note.setVisibility(words == null ? View.GONE : View.VISIBLE);
        }
    }

    /** Changes the value of a stepped row ({@link #inlineStepper}). */
    public static void setStep(Dialog dialog, int index, String value) {
        View shown = dialog == null || dialog.getWindow() == null ? null
            : dialog.getWindow().getDecorView().findViewWithTag("preview-step:" + index);
        if (!(shown instanceof TextView))
            return;
        shown.setContentDescription(value);
        paintStep((View) shown.getParent(), (TextView) shown);
    }

    private static void paintStep(View row, TextView shown) {
        boolean focused = row.isFocused();
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        android.text.SpannableString text =
            new android.text.SpannableString("‹  " + shown.getContentDescription() + "  ›");
        int arrows = focused ? ink : FloatingPanel.ARROW_REST;
        text.setSpan(new android.text.style.ForegroundColorSpan(arrows), 0, 1, 0);
        text.setSpan(new android.text.style.ForegroundColorSpan(arrows), text.length() - 1, text.length(), 0);
        shown.setText(text);
        shown.setTextColor(ink);
    }

    /** R87: the chip a row's inline chips have chosen (for tests and OK presses), or -1. */
    public static int chipChosen(Dialog dialog, int index) {
        View chips = dialog == null || dialog.getWindow() == null ? null
            : dialog.getWindow().getDecorView().findViewWithTag("preview-chips:" + index);
        Object state = chips == null ? null : chips.getTag(com.archos.mediacenter.video.R.id.panel_button_picked);
        return state instanceof int[] ? ((int[]) state)[0] : -1;
    }

    /** OK on a row with chips: moves to {@code chosen} exactly as Left / Right does, so the change is reported. */
    static void pressChip(Dialog dialog, int index, int chosen) {
        View chips = dialog == null || dialog.getWindow() == null ? null
            : dialog.getWindow().getDecorView().findViewWithTag("preview-chips:" + index);
        if (chips == null)
            return;
        int key = chosen == 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        ((View) chips.getParent()).dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
    }

    public static void updateLabel(Dialog dialog, int index, String label) {
        if (dialog == null || dialog.getWindow() == null)
            return;
        View view = dialog.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
        if (view instanceof TextView) {
            ((TextView)view).setText(label);
            ((View)view.getParent()).setContentDescription(label);
        }
    }

    /**
     * The delete warning (RULES §7b): Supernova's own design, left-aligned, the safe choice named and focused first
     * ("Keep file"), the deletion second.
     */
    public static Dialog warning(Context c, String title, String message, String keep, String delete,
                                 Runnable action) {
        Dialog dialog = message(c, title, message, false, new String[] {keep, delete}, 0, index -> {
            if (index == 1)
                action.run();
        });
        TextView remove = dialog.findViewById(android.R.id.content).findViewWithTag("semantic:dialog.action.1");
        if (remove != null)
            remove.setTextColor(SupernovaStyle.destructiveContent());
        return dialog;
    }

    /** Content-driven, centred information/welcome/confirmation variant. Choices retain their menu. */
    public static Dialog message(Context c, String title, String body, boolean welcome, String[] labels, int initial,
                                 IntConsumer action) {
        Dialog dialog = create(c, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int width = TvLayout.dialogWidth(c), padding =
                                                 Math.max(dp(c, 20), Math.min(dp(c, 32), Math.round(width * .075f)));
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(padding, dp(c, 24), padding, dp(c, 24));
        panel.setBackground(SupernovaStyle.glass(c));
        ScrollView scroll = new FadeBands.List(c); // P53: fades where it scrolls
        scroll.setFocusable(true);
        LinearLayout content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        if (welcome) {
            ImageView icon = new ImageView(c);
            icon.setImageResource(com.archos.mediacenter.video.R.drawable.foundation_icon);
            icon.setContentDescription("Supernova");
            LinearLayout.LayoutParams image = new LinearLayout.LayoutParams(dp(c, 56), dp(c, 56));
            image.gravity = Gravity.CENTER;
            content.addView(icon, image);
            TextView brand = SharedThreePanel.text(c, "SUPERNOVA", 14);
            brand.setLetterSpacing(.06f);
            brand.setGravity(Gravity.CENTER);
            brand.setPadding(0, dp(c, 12), 0, dp(c, 8));
            content.addView(brand);
        }
        TextView heading = SharedThreePanel.text(c, title, 24);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        content.addView(heading);
        TextView copy = SharedThreePanel.text(c, body, 16);
        copy.setTextColor(0xffc7d8e5);
        copy.setGravity(Gravity.CENTER);
        copy.setPadding(0, dp(c, 16), 0, dp(c, 20));
        copy.setLineSpacing(dp(c, 4), 1);
        content.addView(copy);
        LinearLayout actions = new LinearLayout(c);
        actions.setOrientation(LinearLayout.VERTICAL);
        panel.addView(actions);
        View selected = null;
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView button = TvButton.create(c, labels[i], () -> {
                dialog.dismiss();
                action.accept(index);
            }, false);
            button.setSingleLine(false);
            button.setMinHeight(dp(c, 48));
            Diagnostics.semantic(button, "dialog.action." + i);
            button.setTag("semantic:dialog.action." + i);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
            size.topMargin = i == 0 ? 0 : dp(c, 10);
            actions.addView(button, size);
            if (i == initial)
                selected = button;
        }
        dialog.setContentView(panel);
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.CENTER);
        window.setDimAmount(.45f);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        if (Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.setBlurBehindRadius(dp(c, 6));
            window.setAttributes(attributes);
        }
        int exact = View.MeasureSpec.makeMeasureSpec(width - 2 * padding, View.MeasureSpec.EXACTLY),
            free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        actions.measure(exact, free);
        content.measure(exact, free);
        int chrome = 2 * dp(c, 24) + actions.getMeasuredHeight();
        int available = Math.max(dp(c, 32), Math.round(TvLayout.safeHeight(c) * .8f) - chrome);
        int bodyHeight = Math.min(content.getMeasuredHeight(), available);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, bodyHeight));
        window.setLayout(width, chrome + bodyHeight);
        if (selected != null)
            selected.requestFocus();
        return dialog;
    }

    public static Drawable dialogSurface(Context c) {
        return SupernovaStyle.glass(c);
    }

    public static int dp(Context c, int v) {
        return TvLayout.dimension(c, v);
    }

    public static StateListDrawable focus(Context c) {
        return new PreviewContentFocus(c);
    }

    /** The shared glass as a GradientDrawable (approved 2 Nov 2026: one material for every pop-up and panel). */
    public static GradientDrawable surface(Context c, boolean ignored) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(SupernovaStyle.GLASS);
        g.setCornerRadius(SupernovaStyle.dp(c, SupernovaStyle.PANEL_RADIUS_DP));
        g.setStroke(SupernovaStyle.panelEdgeWidth(c), SupernovaStyle.PANEL_EDGE);
        return g;
    }
}
