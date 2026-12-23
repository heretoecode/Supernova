package com.archos.mediacenter.video.leanback;
import android.app.*;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import org.junit.*;
import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** Checks shared workspace geometry, focus, draft handling, provider marks and library health states. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SupernovaWorkspaceUiTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void panelsKeepApprovedGeometryAndFocusOutline() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            SharedThreePanel panels = new SharedThreePanel(host.get());
            TextView left = SharedThreePanel.action(host.get(), "Subtitles", () -> {});
            TextView middle = SharedThreePanel.action(host.get(), "Subtitle size", () -> {});
            TextView right = SharedThreePanel.text(host.get(), "Choose your subtitle appearance", 16);
            panels.panels(left, middle, right);
            host.get().setContentView(panels);
            PreviewPagesTest.layout(panels);
            assertEquals(16, middle.getLeft() - left.getRight());
            assertEquals(16, right.getLeft() - middle.getRight());
            assertEquals(.24, left.getWidth() / 928d, .003);
            assertEquals(.38, middle.getWidth() / 928d, .003);
            assertEquals(20, left.getPaddingLeft());
            assertEquals(18, left.getTextSize(), .01);
            assertEquals(16, right.getTextSize(), .01);
            assertTrue(middle.requestFocus());
            assertFalse(right.isFocusable());
            PreviewPagesTest.capture(panels, "0135-panel-geometry");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void providerConsumersShareTransparentMarksWithoutOpaqueColourTiles() {
        ImageView icon = new ImageView(RuntimeEnvironment.getApplication());
        PreviewProviderIcons.bind(icon, null, 0, "provider.choice");
        assertNull(icon.getColorFilter());
        assertNotNull(icon.getDrawable());
        PreviewProviderIcons.bind(icon, null, 0, "details.related");
        assertNull(icon.getColorFilter());
        assertNull(icon.getBackground());
    }

    @Test
    public void settingsExpansionKeepsParentThenDownEntersChildAndRightEntersOptions() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            host.get().setTheme(com.archos.mediacenter.video.R.style.MyLeanbackTheme);
            PreviewSettingsEntryTest.NestedSettings settings = new PreviewSettingsEntryTest.NestedSettings();
            host.get().getSupportFragmentManager().beginTransaction().add(android.R.id.content, settings).commitNow();
            View root = settings.requireView();
            PreviewPagesTest.layout(root);
            View playback = root.findViewWithTag("semantic:settings:category:Playback");
            playback.requestFocus();
            playback.performClick();
            PreviewPagesTest.layout(root);
            assertSame(playback, root.findFocus());
            assertNotNull(root.findViewWithTag("semantic:settings:section:first"));
            assertNotNull(root.findViewWithTag("semantic:settings:category:About"));
            root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            View child = root.findViewWithTag("semantic:settings:section:first");
            assertSame(child, root.findFocus());
            root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            PreviewPagesTest.layout(root);
            assertTrue(settings.getListView().hasFocus());
            PreviewPagesTest.capture(root, "0135-settings-expanded");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void libraryHealthEmptyStateAndSourceOnlyProblemAreDistinct() throws Exception {
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        var host = Robolectric.buildActivity(LibraryHealthActivity.class).setup().visible();
        try {
            LibraryHealthActivity.Workspace workspace = host.get().new Workspace();
            host.get().setContentView(workspace);
            workspace.update(new PreviewLibraryLoader.Snapshot());
            PreviewPagesTest.layout(workspace);
            assertNotNull(
                PreviewPagesTest.findText(workspace, "Your library is healthy\n\nNo issues need your attention."));
            assertEquals(5, workspace.categoryRows.size());
            PreviewPagesTest.capture(workspace, "0135-library-health-empty");
            host.get()
                .getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0)
                .edit()
                .putLong("offline:smb://nas/Movies", 42)
                .commit();
            workspace.update(new PreviewLibraryLoader.Snapshot());
            PreviewPagesTest.layout(workspace);
            assertNull(
                PreviewPagesTest.findText(workspace, "Your library is healthy\n\nNo issues need your attention."));
            workspace.categoryRows.get(4).requestFocus();
            workspace.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertTrue(workspace.issues.hasFocus());
            workspace.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertEquals("Scan Library", ((TextView)workspace.findFocus()).getText().toString());
            workspace.update(new PreviewLibraryLoader.Snapshot());
            assertEquals("Scan Library", ((TextView)workspace.findFocus()).getText().toString());
            workspace.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
            assertTrue(workspace.issues.hasFocus());
            PreviewPagesTest.layout(workspace);
            PreviewPagesTest.capture(workspace, "0135-library-health-source-problem");
        } finally {
            host.pause().stop().destroy();
        }
    }
}
