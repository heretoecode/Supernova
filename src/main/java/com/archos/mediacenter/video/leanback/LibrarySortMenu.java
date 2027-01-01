package com.archos.mediacenter.video.leanback;

import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** The grouped Sort menu under its button (`library-pages/25`): no search row, a tick on the current choice. */
final class LibrarySortMenu {
    private LibrarySortMenu() {
    }

    static void show(View anchor, List<LibraryPageModel.SortItem> items, String current, Consumer<String> chosen) {
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        String group = "";
        int tick = -1;
        for (LibraryPageModel.SortItem item : items) {
            if (!item.group.equals(group)) {
                group = item.group;
                labels.add("— " + group);
                icons.add(null);
                keys.add(null);
            }
            if (item.key.equals(current))
                tick = labels.size();
            labels.add(item.label);
            icons.add(item.icon);
            keys.add(item.key);
        }
        PreviewDialog.menuBelow(anchor.getContext(), anchor, "Sort", labels.toArray(new String[0]),
                                icons.toArray(new String[0]),
                                tick < 0 ? Collections.emptySet() : Collections.singleton(tick), Math.max(1, tick),
                                true, n -> {
                                    if (keys.get(n) != null)
                                        chosen.accept(keys.get(n));
                                });
    }
}
