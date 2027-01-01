package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;
import com.archos.filecorelibrary.ExtStorageManager;
import com.archos.filecorelibrary.ExtStorageReceiver;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.overlay.Overlay;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.utils.PrivateModeUIHelper;
import java.util.ArrayList;
import java.util.List;

/**
 * The main screen: the top bar and Supernova's own pages (Home, Movies, TV Shows, Files) with the one library read
 * behind them. 0.159.4 (REVIEW_0159_1, item 8): NOVA's old home, which sat sealed and hidden underneath with its rows
 * and loaders, is gone.
 */
public class MainFragment extends Fragment implements LoaderManager.LoaderCallbacks<Cursor>
{
    private String currentLocale;
    private Overlay mOverlay;
    private TopNavigation mNavigation;
    private PreviewPages mPreviewPages;
    private int mActiveTab;
    private boolean mPreviewHasResumed;
    private Context viewingReceiverContext;
    private Context storageReceiverContext;

    @Override
    public void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        currentLocale = CustomApplication.getUiLocale(getContext());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state)
    {
        mNavigation = null;
        FrameLayout pages = new FrameLayout(requireContext());
        // Library items open their Details. Drives, folders and network places open inside Files, never here.
        mPreviewPages = new PreviewPages(requireContext(),
            (holder, item) -> new VideoViewClickedListener(requireActivity()).onItemClicked(holder, item, null, null));
        // Before anything is in memory, the pages fetch the copy kept from the last run by themselves.
        if (PreviewLibraryLoader.memoryCache() != null)
            showLibrary(mPreviewPages);
        pages.addView(mPreviewPages, new FrameLayout.LayoutParams(-1, -1));
        mNavigation = new TopNavigation(
            requireContext(), pages, this::navigateTop, () -> mPreviewPages == null || mPreviewPages.atTop());
        mPreviewPages.setScrollOffsetListener(mNavigation::setScrollOffset);
        // Reopen where the owner was when Android ended the app, unless a page was asked for by name.
        ReopenMemory.Place reopen = requireActivity().getIntent().hasExtra("preview_tab")
            ? null
            : ReopenMemory.load(requireContext());
        if (reopen != null)
        {
            mActiveTab = reopen.tab;
        }
        int requestedTab = requireActivity().getIntent().getIntExtra("preview_tab", mActiveTab);
        if (requestedTab >= 0 && requestedTab < 4) {
            mActiveTab = requestedTab;
            mPreviewPages.setTab(requestedTab);
            mNavigation.selectTab(requestedTab);
            mNavigation.setEmbeddedScanStatus(requestedTab == 3);
        }
        mPreviewPages.reopenAt(reopen);
        requireActivity().getIntent().removeExtra("preview_tab");
        int startTab = mActiveTab;
        Diagnostics.startedOn(pageName(startTab));
        // P7 (owner, 27 Nov): when Supernova opens on Home, focus sits on Home in the top bar, not the hero's More
        // (a deliberate exception, RULES §4). So it does on a page asked for by name, or left with the remote in the
        // bar: on that page's word, never on whatever stands first in the bar.
        boolean startInBar = startTab == 0 || reopen == null || reopen.cell == null;
        FrameLayout composed = new FrameLayout(requireContext());
        composed.addView(mNavigation, new FrameLayout.LayoutParams(-1, -1));
        View launch = new View(requireContext());
        launch.setBackground(new PreviewStartupSurface(requireContext()));
        launch.setClickable(true);
        composed.addView(launch, new FrameLayout.LayoutParams(-1, -1));
        com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeStep("waiting for the library");
        mPreviewPages.setReadyListener(() -> {
            if (launch.getParent() == null)
            {
                com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeStep("start-up surface already gone");
                return;
            }
            com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeStep("library read, composing Home");
            composed.post(new Runnable() {
                @Override
                public void run() {
                    if (launch.getParent() == null || mPreviewPages == null || mNavigation == null)
                        return;
                    if (!mPreviewPages.hasComposedContent()) {
                        com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeStep("waiting for Home's rows");
                        composed.postOnAnimation(this);
                        return;
                    }
                    composed.getViewTreeObserver().addOnPreDrawListener(
                        new ViewTreeObserver.OnPreDrawListener() {
                            @Override
                            public boolean onPreDraw() {
                                composed.getViewTreeObserver().removeOnPreDrawListener(this);
                                // Diagnostics upgrade: launch to Home drawn, then to the first focus.
                                com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeReady(composed);
                                // Setting up starts on Start fresh instead (ONBOARDING.md, first launch).
                                if (startInBar && mActiveTab == startTab && mNavigation != null &&
                                    !mPreviewPages.focusSetUp())
                                    mNavigation.focusSelectedTab();
                                launch.animate()
                                    .alpha(0f)
                                    .setDuration(160)
                                    .withEndAction(() -> composed.removeView(launch))
                                    .start();
                                return true;
                            }
                        });
                    com.archos.mediacenter.video.diagnostics.DiagnosticTimings.homeStep("waiting for Home's first draw");
                    composed.invalidate();
                }
            });
        });
        new WindowInsetsControllerCompat(requireActivity().getWindow(), composed)
            .hide(WindowInsetsCompat.Type.systemBars());
        requireActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        return composed;
    }

    public void consumePreviewNavigation() {
        if (mPreviewPages == null || !requireActivity().getIntent().hasExtra("preview_tab"))
            return;
        int tab = requireActivity().getIntent().getIntExtra("preview_tab", mActiveTab);
        requireActivity().getIntent().removeExtra("preview_tab");
        if (tab < 0 || tab >= 4)
            return;
        navigateTop(tab);
        // P72 (REVIEW_0158_18): arriving from your own page by the top bar, focus sits on the page asked for, not
        // on the tab left behind (the window kept it, and focus "jumped back" to Documentaries).
        focusArrivedTab(mNavigation, getView());
    }

    /** P72: focus on the page just arrived at, now and once the window has its focus back. */
    static void focusArrivedTab(TopNavigation navigation, View root) {
        if (navigation == null)
            return;
        navigation.focusSelectedTab();
        if (root != null)
            root.post(navigation::focusSelectedTab);
    }

    /** P55: Home at its top, focus on Home in the top bar. */
    void openHomeAfterLongAway() {
        navigateTop(0);
        mPreviewPages.toTopOfPage();
        if (mNavigation != null)
            mNavigation.focusSelectedTab();
    }

    private static final String[] PAGE_NAMES = {"home", "movies", "tv", "files"};

    private static String pageName(int tab) {
        return tab >= 0 && tab < PAGE_NAMES.length ? PAGE_NAMES[tab] : "page_" + tab;
    }

    private void navigateTop(int tab) {
        if (tab == 4) {
            startActivity(new Intent(
                requireContext(), SettingsActivity.class));
        } else if (tab == 5) {
            Intent search = new Intent(requireContext(), VideoSearchActivity.class);
            search.putExtra(VideoSearchActivity.EXTRA_SEARCH_MODE, VideoSearchActivity.SEARCH_MODE_ALL);
            startActivity(search);
        } else {
            if (mPreviewPages != null && tab != mActiveTab)
                com.archos.mediacenter.video.diagnostics.DiagnosticTimings.pageSwitch(
                    mPreviewPages, pageName(mActiveTab), pageName(tab));
            mActiveTab = tab;
            if (mNavigation != null) {
                mNavigation.selectTab(tab);
                mNavigation.setEmbeddedScanStatus(tab == 3);
            }
            if (mPreviewPages != null)
                mPreviewPages.setTab(tab);
        }
    }

    public boolean browserBack() {
        return mPreviewPages != null && mPreviewPages.browserBack();
    }

    public boolean focusTopNavigation() {
        return mNavigation != null && mNavigation.focusNavigation();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState)
    {
        CustomApplication.loadLocale(getResources());
        super.onViewCreated(view, savedInstanceState);
        PrivateModeUIHelper.addPrivateModeIndicator(requireActivity(), view);
        mOverlay = new Overlay(this);
        mPreviewPages.setFiles(drives());
        LoaderManager.getInstance(this).initLoader(PreviewLibraryLoader.ID, null, this);
        mPreviewHasResumed = false;
        viewingReceiverContext = requireContext().getApplicationContext();
        ContextCompat.registerReceiver(viewingReceiverContext, viewingReceiver,
            new IntentFilter(viewingReceiverContext.getPackageName() + ".VIEWING_STATE_CHANGED"),
            ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onDestroyView()
    {
        if (viewingReceiverContext != null)
        {
            viewingReceiverContext.unregisterReceiver(viewingReceiver);
            viewingReceiverContext = null;
        }
        mPreviewPages = null;
        if (mOverlay != null)
            mOverlay.destroy();
        super.onDestroyView();
    }

    private final BroadcastReceiver viewingReceiver = new BroadcastReceiver()
    {
        @Override
        public void onReceive(Context context, Intent intent)
        {
            if (mPreviewPages == null || !isAdded())
                return;
            Loader<Cursor> loader = LoaderManager.getInstance(MainFragment.this).getLoader(PreviewLibraryLoader.ID);
            if (loader != null)
                loader.onContentChanged();
        }
    };

    /** A drive plugged in, taken out or changed: Files shows what is there now. */
    private final BroadcastReceiver storageReceiver = new BroadcastReceiver()
    {
        @Override
        public void onReceive(Context context, Intent intent)
        {
            if (mPreviewPages != null && isAdded())
                mPreviewPages.setFiles(drives());
        }
    };

    @Override
    public void onResume()
    {
        super.onResume();
        consumePreviewNavigation();
        // P55 (RULES §16 Reopening): back after more than 30 minutes away while the app was still running: Home,
        // focus on Home in the top bar (a fresh start already opens there).
        if (ReopenMemory.takeHomeNext() && mPreviewPages != null && mPreviewHasResumed)
            openHomeAfterLongAway();
        Loader<Cursor> library = LoaderManager.getInstance(this).getLoader(PreviewLibraryLoader.ID);
        if (library == null)
            LoaderManager.getInstance(this).initLoader(PreviewLibraryLoader.ID, null, this);
        else if (mPreviewHasResumed)
            library.forceLoad();
        mPreviewHasResumed = true;
        CustomApplication.loadLocale(getResources());
        // A language chosen in Settings: every word on the page is drawn again.
        if (!currentLocale.equals(CustomApplication.getUiLocale(getContext())))
            requireActivity().recreate();
        mOverlay.resume();
        PrivateModeUIHelper.updatePrivateModeIndicator(getView());
        mPreviewPages.setFiles(drives());
        mPreviewPages.setInFront(true);
        IntentFilter storage = new IntentFilter(ExtStorageReceiver.ACTION_MEDIA_MOUNTED);
        storage.addAction(ExtStorageReceiver.ACTION_MEDIA_UNMOUNTED);
        storage.addAction(ExtStorageReceiver.ACTION_MEDIA_CHANGED);
        storage.addDataScheme("file");
        storage.addDataScheme(ExtStorageReceiver.ARCHOS_FILE_SCHEME);
        storageReceiverContext = requireActivity();
        ContextCompat.registerReceiver(
            storageReceiverContext, storageReceiver, storage, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onPause()
    {
        super.onPause();
        mOverlay.pause();
        if (mPreviewPages != null)
            mPreviewPages.setInFront(false);
        if (storageReceiverContext != null)
        {
            storageReceiverContext.unregisterReceiver(storageReceiver);
            storageReceiverContext = null;
        }
        Activity activity = getActivity();
        if (mPreviewPages == null || activity == null)
            return;
        // Leaving with Back starts on Home next time; otherwise remember the page and the focused item.
        if (activity.isFinishing())
            ReopenMemory.clear(requireContext());
        else
            ReopenMemory.save(requireContext(), mPreviewPages.reopenPlace());
    }

    /**
     * #283 (25 Dec report): straight after a start the hero list waited a second for the files it asks, on the screen's
     * own thread. What it asks is made ready first, behind the start-up picture.
     */
    private void showLibrary(PreviewPages pages)
    {
        Context app = requireContext().getApplicationContext();
        BackgroundWork.read(() -> PreviewPages.madeReady(app, PreviewLibraryLoader.memoryCache()), library -> {
            // Read afresh meanwhile: the newest one it is.
            if (pages == mPreviewPages && library != null && library == PreviewLibraryLoader.memoryCache())
                pages.setSnapshot(library);
        });
    }

    @Override
    public void onStop()
    {
        super.onStop();
        if (mPreviewPages != null)
            mPreviewPages.unseen();
    }

    /** Files' places: the network, this device, then every card and drive that is plugged in. */
    private List<Box> drives()
    {
        List<Box> places = new ArrayList<>();
        places.add(new Box(Box.ID.NETWORK, getString(R.string.network_storage), R.drawable.filetype_new_server));
        places.add(new Box(Box.ID.FOLDERS, getString(R.string.internal_storage), R.drawable.filetype_new_folder));
        ExtStorageManager storage = ExtStorageManager.getExtStorageManager();
        if (!storage.hasExtStorage())
            return places;
        addDrives(places, storage.getExtSdcards(), Box.ID.SDCARD, R.string.sd_card_storage,
                  R.drawable.filetype_new_sdcard);
        addDrives(places, storage.getExtUsbStorages(), Box.ID.USB, R.string.usb_host_storage,
                  R.drawable.filetype_new_usb);
        addDrives(places, storage.getExtOtherStorages(), Box.ID.OTHER, R.string.other_storage,
                  R.drawable.filetype_new_folder);
        return places;
    }

    private void addDrives(List<Box> places, List<String> paths, Box.ID kind, int name, int icon)
    {
        for (String path : paths)
            places.add(new Box(kind, getString(name) + describe(path), icon, path));
    }

    /** ": Films (Backup drive)": the drive's label first, its description after it when it has both. */
    private static String describe(String path)
    {
        ExtStorageManager storage = ExtStorageManager.getExtStorageManager();
        String label = storage.getVolumeLabel(path);
        String description = storage.getVolumeDesc(path);
        boolean labelled = label != null && !label.isEmpty();
        boolean described = description != null && !description.isEmpty();
        if (labelled)
            return ": " + (described ? label + " (" + description + ")" : label);
        return described ? ": " + description : "";
    }

    @NonNull
    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args)
    {
        return new PreviewLibraryLoader(requireContext());
    }

    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor cursor)
    {
        if (getActivity() == null)
            return;
        PreviewLibraryLoader library = (PreviewLibraryLoader) loader;
        if (mPreviewPages != null)
            mPreviewPages.setSnapshot(library.snapshot);
        if (library.loadWarning != null)
            PreviewNotice.show(requireContext(), library.loadWarning, true);
    }

    @Override
    public void onLoaderReset(@NonNull Loader<Cursor> loader)
    {
        // The pages keep the last library they were given.
    }
}
