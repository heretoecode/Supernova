// Copyright 2026 Courville Software
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.leanback.settings;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceFragmentCompat;
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat;
import androidx.leanback.preference.LeanbackSettingsFragmentCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.utils.VideoPreferencesCommon;

/** Displays TV Settings preference screens and their dialogs. */
public class VideoSettingsFragment extends LeanbackSettingsFragmentCompat {
    private PrefsFragment mPrefsFragment;


    @Override
    public void onPreferenceStartInitialScreen() {
        mPrefsFragment = new PrefsFragment();
        startPreferenceFragment(mPrefsFragment);
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, Preference pref) {
        return false;
    }

    @Override
    public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen pref) {
        mPrefsFragment = new PrefsFragment();
        final Bundle args = new Bundle(1);
        args.putString(PreferenceFragmentCompat.ARG_PREFERENCE_ROOT, pref.getKey());
        mPrefsFragment.setArguments(args);
        startPreferenceFragment(mPrefsFragment);
        return true;
    }

    public static class PrefsFragment extends LeanbackPreferenceFragmentCompat {
        SettingsWorkspace workspace;
        private Bundle workspaceState;
        private BackupSettingsController backupController;
        private Bundle backupViewState;

        @Override
        public void onCreate(Bundle state) {
            super.onCreate(state);
            workspaceState = state;
            backupController = new BackupSettingsController(this);
            backupViewState = state == null ? null : state.getBundle("supernova_backup_view");
        }

        @Override
        public void onDisplayPreferenceDialog(Preference pref) {
            if (PreviewPreferenceDialogs.show(this, pref))
                return;
            super.onDisplayPreferenceDialog(pref);
        }

        @Override
        public RecyclerView onCreateRecyclerView(
            LayoutInflater inflater, ViewGroup parent, Bundle state) {
            return PreviewSettings.grid(requireContext());
        }

        @Override
        public View onCreateView(
            LayoutInflater inflater, ViewGroup container, Bundle state) {
            View nativeView = super.onCreateView(inflater, container, state);
            RecyclerView list = getListView();
            if (list.getParent() instanceof ViewGroup)
                ((ViewGroup) list.getParent()).removeView(list);
            FrameLayout full = new FrameLayout(requireContext());
            int pad = Math.round(28 * getResources().getDisplayMetrics().density);
            full.setPadding(pad, 0, pad, pad);
            full.addView(list, new FrameLayout.LayoutParams(-1, -1));
            return full;
        }

        @Override
        protected RecyclerView.Adapter onCreateAdapter(PreferenceScreen screen) {
            return PreviewSettings.adapter(screen);
        }

        private VideoPreferencesCommon mPreferencesCommon = new VideoPreferencesCommon(this);

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            mPreferencesCommon.onCreatePreferences(savedInstanceState, rootKey);
            PreviewSettings.organise(this);
        }

        @Override
        public void onViewCreated(View view, Bundle savedInstanceState) {
            super.onViewCreated(view, savedInstanceState);
            // Apply theme background color to the preference list (RecyclerView)
            // This colors only the right-side content area, not the entire window
            final RecyclerView list = getListView();
            if (list != null) {
                list.setBackgroundColor(Color.TRANSPARENT);
            }
            ViewGroup host = (ViewGroup) getListView().getParent();
            host.setPadding(0, 0, 0, 0);
            getListView().setVisibility(View.GONE);
            workspace = new SettingsWorkspace(this, backupController, workspaceState);
            host.addView(workspace, new FrameLayout.LayoutParams(-1, -1));
            workspaceState = null;
            if (backupController != null && backupViewState != null) {
                backupController.restoreViewState(backupViewState);
                backupViewState = null;
            }
            // Note: Header color is now handled by the theme (MyLeanbackTheme.Preferences.Black)

            // Fix for #1898: on phones (touch input), tapping a row never gives it Android
            // view focus, so the leanback GridLayoutManager has no focused child to anchor
            // its scroll position to and snaps back to the top on the next layout pass
            // (e.g. after a CheckBoxPreference toggle). On Android TV this does not happen
            // since dpad navigation always keeps a row focused. Requesting focus on the
            // touched row restores that anchor without affecting dpad navigation.
            if (list != null) {
                list.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
                    @Override
                    public boolean onInterceptTouchEvent(RecyclerView recyclerView, MotionEvent event) {
                        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                            View child = recyclerView.findChildViewUnder(event.getX(), event.getY());
                            if (child != null && !child.hasFocus())
                                child.requestFocus();
                        }
                        return false;
                    }

                    @Override
                    public void onTouchEvent(RecyclerView recyclerView, MotionEvent event) {
                    }

                    @Override
                    public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {
                    }
                });
            }
        }

        @Override
        public void onDestroyView() {
            if (workspace != null) {
                workspace.dispose();
                workspace = null;
            }
            super.onDestroyView();
        }

        @Override
        public void onDestroy() {
            mPreferencesCommon.onDestroy();
            super.onDestroy();
        }

        @Override
        public void onSaveInstanceState(Bundle outState) {
            if (workspace != null)
                workspace.save(outState);
            if (backupController != null)
                outState.putBundle("supernova_backup_view", backupController.saveViewState());
            super.onSaveInstanceState(outState);
            mPreferencesCommon.onSaveInstanceState(outState);
        }
    }
}
