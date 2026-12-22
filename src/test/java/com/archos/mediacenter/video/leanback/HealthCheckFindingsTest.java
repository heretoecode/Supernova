package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaScannerConnection;
import android.net.Uri;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.mediacenter.video.leanback.details.SelectableListRowPresenter;
import com.archos.mediacenter.video.utils.OnlineSubtitles;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.video.VideoStoreImportService;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 0.160.3: faults the code scanners found in the app; each of these ended in a crash or an open file. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class HealthCheckFindingsTest
{
    /** Settings looks rows up by name; one row without a name stopped the whole page. */
    @Test
    public void aSettingWithoutANameDoesNotStopTheSearch() throws Exception
    {
        Context app = RuntimeEnvironment.getApplication();
        PreferenceScreen page = new PreferenceManager(app).createPreferenceScreen(app);
        page.addPreference(new Preference(app));
        Preference wanted = new Preference(app);
        wanted.setTitle("Hide spoilers");
        page.addPreference(wanted);
        Class<?> registry = Class.forName("com.archos.mediacenter.video.leanback.settings.SettingsRegistry");
        Method find = null;
        for (Method method : registry.getDeclaredMethods())
            if (method.getName().equals("findTitle"))
                find = method;
        find.setAccessible(true);
        assertSame(wanted, find.invoke(null, page, "Hide spoilers"));
    }

    /** A page takes its settings from the app's one copy; it never looks for the files on the disk itself. */
    @Test
    public void aPageTakesItsSettingsFromTheApp()
    {
        Application app = RuntimeEnvironment.getApplication();
        List<String> looked = new ArrayList<>();
        SettingsPage page = new SettingsPage();
        page.attachBaseContext(new ContextWrapper(app) {
            @Override
            public SharedPreferences getSharedPreferences(String name, int mode)
            {
                looked.add(name);
                return super.getSharedPreferences(name, mode);
            }
        });
        assertSame(PreferenceManager.getDefaultSharedPreferences(app),
                   PreferenceManager.getDefaultSharedPreferences(page));
        page.getSharedPreferences("files_library_care", Context.MODE_PRIVATE);
        assertEquals(List.of(), looked);
    }

    /** Any of the app's own pages, before it draws anything. */
    public static final class SettingsPage extends LeanbackActivity
    {
        @Override
        protected void attachBaseContext(Context base)
        {
            super.attachBaseContext(base);
        }
    }

    /** A folder Android already knew is read all the same, once Android has looked through every folder. */
    @Test
    public void aFolderAndroidAlreadyKnewIsRead()
    {
        Application app = RuntimeEnvironment.getApplication();
        List<MediaScannerConnection.OnScanCompletedListener> asked = new ArrayList<>();
        try (MockedStatic<MediaScannerConnection> android = mockStatic(MediaScannerConnection.class))
        {
            android.when(() -> MediaScannerConnection.scanFile(any(), any(), any(), any()))
                .thenAnswer(call -> asked.add(call.getArgument(3)) ? null : null);
            PreviewLibraryScan.readFolders(app, Set.of("/storage/emulated/0/Films", "/storage/emulated/0/Series"));
        }
        asked.get(0).onScanCompleted("/storage/emulated/0/Films", null);
        assertNull(shadowOf(app).getNextStartedService());
        asked.get(0).onScanCompleted("/storage/emulated/0/Series", null);
        Intent started = shadowOf(app).getNextStartedService();
        assertEquals(VideoStoreImportService.class.getName(), started.getComponent().getClassName());
        assertEquals(ArchosMediaIntent.ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED, started.getAction());
    }

    /** A row asked to choose a card before its cards arrive waits for them. */
    @Test
    public void aRowWithoutCardsYetIsLeftAlone()
    {
        ListRowPresenter.ViewHolder row = mock(ListRowPresenter.ViewHolder.class);
        when(row.getGridView()).thenReturn(new HorizontalGridView(RuntimeEnvironment.getApplication()));
        SelectableListRowPresenter rows = new SelectableListRowPresenter();
        rows.setSelectedPosition(row, 2);
        rows.setSelectedPosition(null, 2);
        assertTrue(row.getGridView().getSelectedPosition() <= 0);
    }

    /** Trying whether a folder takes a subtitle: the test file is closed even when the drive refuses it. */
    @Test
    public void aDriveThatRefusesTheTestFileLeavesNothingOpen() throws Exception
    {
        OutputStream refused = mock(OutputStream.class);
        org.mockito.Mockito.doThrow(new IOException("read-only")).when(refused).write(0);
        FileEditor beside = mock(FileEditor.class);
        when(beside.getOutputStream()).thenReturn(refused);
        Activity host = Robolectric.buildActivity(Activity.class).get();
        Method canCreate = OnlineSubtitles.class.getDeclaredMethod("canCreate", Activity.class, String.class,
                                                                   BooleanSupplier.class);
        canCreate.setAccessible(true);
        try (MockedStatic<FileEditorFactory> editors = mockStatic(FileEditorFactory.class))
        {
            editors.when(() -> FileEditorFactory.getFileEditorForUrl(any(Uri.class), any())).thenReturn(beside);
            BooleanSupplier never = () -> false;
            assertFalse((Boolean) canCreate.invoke(null, host, "/storage/usb/Film.srt", never));
        }
        verify(refused).close();
    }
}
