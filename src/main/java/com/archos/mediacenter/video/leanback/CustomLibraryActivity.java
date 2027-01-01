package com.archos.mediacenter.video.leanback;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.data.LibraryNews;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import java.util.concurrent.*;

/**
 * Your own library page (page sheet LIBRARY.md), backed by the ordinary library snapshot: the same page and code as
 * Movies and TV Shows. Before it is set up it says "Make this page your own"; Customise page opens the floating side
 * panel on the right, and every change saves and shows at once (no Save button; Back closes the panel). The old Edit
 * Page panel never opens from here.
 */
public final class CustomLibraryActivity extends LeanbackActivity {
    static final String NEW_PAGE_NAME = "New Page";
    private static final String PAGE = "page";

    /** Opens one of your pages; null makes a new one. */
    static android.content.Intent of(android.content.Context context, CustomLibraryPage page) {
        return new android.content.Intent(context, CustomLibraryActivity.class)
            .putExtra(PAGE, page == null ? "" : page.id);
    }

    /** Where this page's name is in the bar; the page after the last while it isn't kept yet. */
    private int inTheBar() {
        return TopNavigation.OWN + CustomLibraryPage.place(CustomLibraryPage.all(this), workspace.draft.id);
    }

    private Workspace workspace;
    private TopNavigation navigation;
    /** Where the library is read (tests hold the read back to see the page before it loads). */
    static java.util.function.Supplier<ExecutorService> workers = Executors::newSingleThreadExecutor;
    private final ExecutorService worker = workers.get();
    /** The library is read again when the page is back in front, and when it changes while the page is there. */
    private LibraryNews news;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        workspace = new Workspace();
        navigation = new TopNavigation(this, workspace, index -> TopNavigation.leave(this, index),
                                       () -> workspace.atTop());
        navigation.selectTab(inTheBar());
        setContentView(navigation);
        PageBack.ask(this, this::back);
        Snapshot cache = PreviewLibraryLoader.memoryCache();
        if (cache != null)
            workspace.snapshot = cache;
        workspace.freshEntry = state == null;
        if (state != null)
            workspace.restoreFocus = state.getString("focus", "");
        workspace.render();
        news = new LibraryNews(this, this::read);
    }

    /** RULES §16: from anywhere on the page Back goes to its name in the top bar; from there it leaves. */
    private boolean back() {
        return workspace.sharedLibrary != null && workspace.sharedLibrary.browserBack() || navigation.focusNavigation();
    }

    @Override
    public void onResume() {
        super.onResume();
        news.start();
        read();
    }

    @Override
    public void onPause() {
        super.onPause();
        news.stop();
    }

    private void read() {
        PreviewLibraryLoader.whole(this, worker, library -> {
            if (!isDestroyed())
                applySnapshot(library);
        });
    }

    /** A snapshot update is a data refresh, not a new library view lifecycle. */
    void applySnapshot(Snapshot library) {
        workspace.snapshot = library;
        if (workspace.sharedLibrary != null)
            workspace.sharedLibrary.setSnapshot(library);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        workspace.rememberFocus();
        state.putString("focus", workspace.restoreFocus);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        workspace.closePanel();
        super.onDestroy();
    }

    private final class Workspace extends FrameLayout implements TopNavigation.ContentFocus {
        CustomLibraryPage draft;
        /** P71: null until the library is known (memory or loaded): the page shows "Loading…", never "Nothing". */
        Snapshot snapshot;
        LinearLayout libraryBody;
        String restoreFocus = "";
        PreviewPages sharedLibrary;
        android.app.Dialog panel;
        /** True only for the first library mount of a newly opened page (not a restore or panel return). */
        boolean freshEntry;

        Workspace() {
            super(CustomLibraryActivity.this);
            String asked = getIntent().getStringExtra(PAGE);
            CustomLibraryPage saved = asked == null ? CustomLibraryPage.load(getContext())
                                                    : CustomLibraryPage.load(getContext(), asked);
            draft = saved != null ? saved : fresh();
        }

        private CustomLibraryPage fresh() {
            CustomLibraryPage page = CustomLibraryPage.another(getContext());
            if (page == null)
                page = CustomLibraryPage.load(getContext());
            page.name = NEW_PAGE_NAME;
            return page;
        }

        boolean unset() {
            return CustomLibraryPage.load(getContext(), draft.id) == null;
        }

        @Override
        public boolean focusFromNavigation() {
            return sharedLibrary != null && sharedLibrary.focusFromNavigation();
        }

        boolean atTop() {
            return sharedLibrary == null || sharedLibrary.atTop();
        }

        void rememberFocus() {
            View focused = findFocus();
            if (focused != null && focused.getTag() instanceof String)
                restoreFocus = (String)focused.getTag();
        }

        void render() {
            rememberFocus();
            removeAllViews();
            library();
            navigation.updateCustomPage();
            // R2: the bar was built before this page's PreviewPages existed; let the page run behind it now.
            navigation.refreshScrollingContent();
        }

        /** Customise page: the floating panel; each change saves the page and shows it at once. */
        void customise() {
            customise(null);
        }

        private void customise(java.util.function.Consumer<LibraryPageRows> then) {
            closePanel();
            panel = LibraryCustomisePanel.show(getContext(),
                                               sharedLibrary.libraryHost(this::saveDraft, this::delete,
                                                                         this::closePanel, this::customise),
                                               sharedLibrary.findFocus(), then);
            panel.setOnDismissListener(d -> {
                panel = null;
                if (sharedLibrary != null)
                    sharedLibrary.focusCustomControl(unset() ? "empty" : "edit");
            });
        }

        void closePanel() {
            if (panel != null) {
                android.app.Dialog open = panel;
                panel = null;
                open.dismiss();
            }
        }

        private void saveDraft() {
            if (draft.validation() != null)
                return;
            boolean wasUnset = unset();
            if (!draft.save(getContext()))
                return;
            if (wasUnset)
                sharedLibrary.setCustomUnset(false);
            sharedLibrary.configureCustomLibrary(draft, this::customise);
            navigation.selectTab(inTheBar());
        }

        /**
         * Delete page (LIBRARY.md, library-pages/tv/64–65): no pop-up; OK deletes at once and the shared Undo notice
         * ("Documentaries page deleted" · Understood · Undo) brings it back. The top bar shows + and "Make this page
         * your own".
         */
        void delete() {
            CustomLibraryPage kept = CustomLibraryPage.load(getContext(), draft.id);
            int place = CustomLibraryPage.place(CustomLibraryPage.all(getContext()), draft.id);
            if (!CustomLibraryPage.delete(getContext(), draft.id)) {
                PreviewDialog.read(getContext(), "Page not deleted", "Try again from the page.");
                return;
            }
            closePanel();
            draft = fresh();
            sharedLibrary.configureCustomLibrary(draft, this::customise);
            sharedLibrary.setCustomUnset(true);
            navigation.selectTab(inTheBar());
            if (kept == null)
                return;
            UndoNotice.show(getContext(), kept.mark(), kept.name + " page deleted", () -> {
                if (!kept.save(getContext(), place))
                    return;
                draft = kept;
                sharedLibrary.setCustomUnset(false);
                sharedLibrary.configureCustomLibrary(draft, this::customise);
                navigation.selectTab(inTheBar());
            });
        }

        void library() {
            setBackground(null);
            setPadding(0, 0, 0, 0);
            libraryBody = new LinearLayout(getContext());
            libraryBody.setOrientation(LinearLayout.VERTICAL);
            addView(libraryBody, new FrameLayout.LayoutParams(-1, -1));
            if (sharedLibrary == null) {
                sharedLibrary = new PreviewPages(getContext(),
                                                 (holder, item)
                                                     -> new VideoViewClickedListener(CustomLibraryActivity.this)
                                                            .onItemClicked(holder, item, null, null));
                sharedLibrary.configureCustomLibrary(draft, this::customise);
                sharedLibrary.setCustomUnset(unset());
                // Same charcoal fade under the top bar as Home, Movies and TV Shows, driven by the real scroll.
                sharedLibrary.setScrollOffsetListener(offset -> {
                    if (navigation != null)
                        navigation.setScrollOffset(offset);
                });
            }
            if (sharedLibrary.getParent() instanceof ViewGroup)
                ((ViewGroup)sharedLibrary.getParent()).removeView(sharedLibrary);
            if (snapshot != null)
                sharedLibrary.setSnapshot(snapshot);
            libraryBody.addView(sharedLibrary, new LinearLayout.LayoutParams(-1, -1));
            if (freshEntry) {
                // Opening the page from the top bar behaves like Movies / TV Shows: focus stays on this page's own
                // name in the bar; Down enters the page through TopNavigation's content-focus route.
                freshEntry = false;
                navigation.post(navigation::focusSelectedTab);
            } else {
                sharedLibrary.focusFromNavigation();
            }
            if (restoreFocus != null && restoreFocus.startsWith("custom.control.")) {
                String control = restoreFocus.substring("custom.control.".length());
                sharedLibrary.post(() -> sharedLibrary.focusCustomControl(control));
            }
        }
    }
}
