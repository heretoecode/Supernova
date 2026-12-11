package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.foundation.FoundationAboutWorkspace;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
import org.slf4j.LoggerFactory;

/** Actual production preference hierarchy and root D-pad dispatch, including reverse entry. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class SettingsShieldNavigationTest {
    private ActivityController<TopNavigationTest.Host> host;
    private VideoSettingsFragment.PrefsFragment settings;
    private View root;

    @Before
    public void install() {
        ReflectionHelpers.setStaticField(
            ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        PreviewAsyncFixtures.offlineTransport();
        Application app = RuntimeEnvironment.getApplication();
        ReflectionHelpers.setStaticField(CustomApplication.class, "systemLocale", Locale.getDefault());
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(
            CustomApplication.class, "log", LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().putBoolean("try_new_ui", true).commit();
        try {
            Picasso.get();
        } catch (IllegalStateException absent) {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        settings = new VideoSettingsFragment.PrefsFragment();
        host.get().getSupportFragmentManager().beginTransaction().replace(android.R.id.content, settings).commitNow();
        root = settings.requireView();
        settle();
    }

    @After
    public void close() throws Exception {
        if (host != null)
            host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    private void settle() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        int width = root.getResources().getConfiguration().screenWidthDp;
        int height = root.getResources().getConfiguration().screenHeightDp;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250));
    }

    private View semantic(String value) {
        View found = root.findViewWithTag("semantic:settings:" + value);
        assertNotNull(value, found);
        return found;
    }

    private void key(int code) {
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        settle();
    }

    private void openDiagnostics() {
        settings.workspace.open(5, null);
        settle();
    }

    private <T> T findType(View view, Class<T> type) {
        if (type.isInstance(view))
            return type.cast(view);
        if (view instanceof ViewGroup)
            for (int n = 0; n < ((ViewGroup) view).getChildCount(); n++) {
                T found = findType(((ViewGroup) view).getChildAt(n), type);
                if (found != null)
                    return found;
            }
        return null;
    }

    private void capture(String name) {
        try {
            File output = new File("build/reports/preview-ui/" + name + ".png");
            output.getParentFile().mkdirs();
            Bitmap bitmap = Bitmap.createBitmap(
                root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bitmap));
            try (FileOutputStream file = new FileOutputStream(output)) {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, file));
            }
        } catch (IOException failed) {
            throw new AssertionError(failed);
        }
    }

    @Test
    public void aboutIsATabAndSystemShowsDiagnosticsUnderItsHeading() {
        settings.workspace.open(7, null);
        settle();
        assertNotNull(findType(root, SettingsAboutPage.class));
        openDiagnostics();
        assertNull(findType(root, SettingsAboutPage.class));
        assertEquals("tabs, the line under them, content", 3, ((ViewGroup) root.findViewWithTag("settings.category")).getChildCount());
        assertNotNull(root.findViewWithTag("settings.heading.Diagnostics"));
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(String.valueOf(root.findFocus().getTag()).startsWith("settings.preference."));
        capture("0143-diagnostics");
    }

    @Test
    public void diagnosticLoggingLevelAndExportAreReachableByRootKeyDispatch() {
        openDiagnostics();
        View diagnostics = root.findViewWithTag("settings.tab.5");
        assertTrue(diagnostics.requestFocus());
        settle();
        assertNotNull(
            "Clear diagnostic data is offered", settings.findPreference("supernova_diagnostic_clear"));
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        Set<String> reached = new HashSet<>();
        for (int n = 0; n < 24; n++) {
            View focused = root.findFocus();
            if (focused != null
                && focused.getTag(com.archos.mediacenter.video.R.id.preview_diagnostic_semantic) != null)
                reached.add(
                    String.valueOf(focused.getTag(com.archos.mediacenter.video.R.id.preview_diagnostic_semantic)));
            key(KeyEvent.KEYCODE_DPAD_DOWN);
        }
        for (String pref : new String[] {
            Diagnostics.KEY, "export_diagnostic_report"
        }) {
            boolean seen = reached.stream().anyMatch(tag -> tag.contains(pref));
            assertTrue("D-pad must reach " + pref + "; saw " + reached, seen);
        }
    }

    /**
     * 0.158.17 (SETTINGS.md, owner 27 Nov): the old Back up and restore page is gone. The Backup shortcut lands on
     * System's Backup rows (What to back up, Back up automatically, Backups folder, Back up now, Restore), at 1080p
     * and at the smallest size, and none of the old page's actions or Android's file chooser appear.
     */
    @Test
    public void backupShortcutLandsOnTheNewBackupRows() {
        assertTrue(PreviewSettings.enterBackup(settings));
        settle();
        for (String key : new String[] {"supernova_backup_what", "supernova_backup_auto", "supernova_backups_folder",
                                        "supernova_backup_now", "supernova_restore"})
            assertNotNull(key, root.findViewWithTag("settings.preference." + key));
        for (String old : new String[] {"backup.action.export", "backup.action.restore", "backup.preset"})
            assertNull("the old Back up and restore page never opens: " + old, root.findViewWithTag(old));
        assertNull("no Android file chooser", Shadows.shadowOf(host.get()).getNextStartedActivity());
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    public void compactBackupShortcutLandsOnTheNewBackupRows() {
        backupShortcutLandsOnTheNewBackupRows();
    }
}
