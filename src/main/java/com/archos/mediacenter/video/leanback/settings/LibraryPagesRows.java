package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;

import com.archos.mediacenter.video.leanback.CustomLibraryPage;
import com.archos.mediacenter.video.leanback.LibraryPagePanel;
import com.archos.mediacenter.video.leanback.people.GuestNotice;

import java.util.List;

/**
 * Settings › Library › Library Pages (#370, ARR_SPACE_NIGHT.md i07): a row for each page of your own, named as the page
 * is, and Add a page while there are fewer than four.
 */
final class LibraryPagesRows
{
    private static final String PAGE = "supernova_library_page_";
    static final String ADD = PAGE + "add";

    private LibraryPagesRows()
    {
    }

    static String[] keys()
    {
        String[] keys = new String[CustomLibraryPage.MOST + 1];
        for (int place = 0; place < CustomLibraryPage.MOST; place++)
        {
            keys[place] = PAGE + (place + 1);
        }
        keys[CustomLibraryPage.MOST] = ADD;
        return keys;
    }

    static void install(Context context, PreferenceGroup into)
    {
        for (String key : keys())
        {
            Preference row = new Preference(context);
            row.setKey(key);
            row.setPersistent(false);
            row.setTitle(key.equals(ADD) ? SettingsLayout.copy(ADD)[0] : "");
            into.addPreference(row);
        }
    }

    static void refresh(PreferenceGroup within)
    {
        List<CustomLibraryPage> pages = CustomLibraryPage.all(within.getContext());
        for (int place = 0; place < CustomLibraryPage.MOST; place++)
        {
            Preference row = within.findPreference(PAGE + (place + 1));
            if (row == null)
            {
                continue;
            }
            row.setVisible(place < pages.size());
            if (place < pages.size())
            {
                row.setTitle(pages.get(place).name);
                row.setSummary(LibraryPagePanel.line(pages.get(place)));
            }
        }
        Preference add = within.findPreference(ADD);
        if (add != null)
        {
            add.setVisible(pages.size() < CustomLibraryPage.MOST);
        }
    }

    /** The page this row is for; null for any other row. */
    private static CustomLibraryPage page(Context context, String key)
    {
        if (key == null || !key.startsWith(PAGE) || key.equals(ADD))
        {
            return null;
        }
        List<CustomLibraryPage> pages = CustomLibraryPage.all(context);
        int place = Integer.parseInt(key.substring(PAGE.length())) - 1;
        return place < pages.size() ? pages.get(place) : null;
    }

    static String icon(Context context, String key)
    {
        CustomLibraryPage page = page(context, key);
        return page == null ? null : page.mark();
    }

    /** Opens the page's panel, or the one for a new page; false for any other row. */
    static boolean press(Context context, String key, Runnable closed)
    {
        CustomLibraryPage page = page(context, key);
        if (page == null && !ADD.equals(key))
        {
            return false;
        }
        if (GuestNotice.locks(context))
        {
            return true;
        }
        if (page != null)
        {
            LibraryPagePanel.edit(context, page, closed);
        }
        else
        {
            LibraryPagePanel.add(context, closed);
        }
        return true;
    }
}
