package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.files.RuleFolderPage;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The rows of a library page of your own that its two panels share (#370, ARR_SPACE_NIGHT.md i08): Customise page on
 * the page itself and the one in Settings › Library. Each change is the page's at once; {@code changed} is told.
 */
final class LibraryPageRows
{
    private static final String[] PLACES = {"First", "Second", "Third", "Fourth"};

    private final Context context;
    private final FloatingPanel panel;
    private final CustomLibraryPage page;
    private final Runnable changed;
    /** Closes the panel for a page of its own (the folder picker), and builds it again after. */
    private final Runnable leave;
    private final Consumer<Consumer<LibraryPageRows>> again;
    private TextView folders;

    LibraryPageRows(Context context, FloatingPanel panel, CustomLibraryPage page, Runnable changed, Runnable leave,
                    Consumer<Consumer<LibraryPageRows>> again)
    {
        this.context = context;
        this.panel = panel;
        this.page = page;
        this.changed = changed;
        this.leave = leave;
        this.again = again;
    }

    /** R90: the one keyboard, under the row; the name is in the row as it is typed (R248). */
    TextView name(String label)
    {
        TextView[] name = {null};
        name[0] = panel.opener("customise.name", "letter-t", label, page.name, () -> {
            View row = (View) name[0].getParent();
            PreviewTextInput.showLiveOver(context, label, page.name, row, typed -> {
                name[0].setText(typed);
                String value = typed.trim();
                if (value.isEmpty() || value.length() > 40)
                {
                    return;
                }
                page.name = value;
                changed.run();
            }).setOnDismissListener(closed -> name[0].setText(page.name));
        });
        return name[0];
    }

    void icon()
    {
        TextView[] value = {null};
        value[0] = panel.opener("customise.icon", "shapes", "Icon", page.icon, () -> IconPicker.show(
            context, page.icon, (View) value[0].getParent(), picked -> {
                page.icon = picked;
                value[0].setText(picked);
                changed.run();
            }));
    }

    void folders()
    {
        folders = panel.opener("customise.folders", "folder", "Folders", folderSummary(page), () -> folderList(null));
    }

    static String folderSummary(CustomLibraryPage page)
    {
        int count = page.folders.size();
        return count == 0 ? "Any" : count == 1 ? page.folders.get(0).name : count + " folders";
    }

    private void folderList(String focus)
    {
        FloatingPanel list = new FloatingPanel(context, "Folders");
        list.note(page.folders.isEmpty() ? "Titles from anywhere in your library."
                                         : "Only titles in these folders are on the page.");
        for (CustomLibraryPage.Folder folder : new ArrayList<>(page.folders))
        {
            list.buttons("page.folder:" + folder.address, "folder", folder.name, folder.where,
                         new String[] {"Remove"}, pressed -> {
                             page.folders.remove(folder);
                             changed.run();
                             folders.setText(folderSummary(page));
                             list.dismiss();
                             folderList("page.folder.add");
                         });
        }
        View add = list.door("page.folder.add", "plus", "Add a folder", "Opens the folder picker", () -> {
            list.dismiss();
            leave.run();
            RuleFolderPage.show(context, "Choose a folder for " + page.name, this::use,
                                () -> again.accept(rows -> rows.folderList(null)));
        });
        add.findViewWithTag("chevron").setVisibility(View.GONE);
        list.under((View) folders.getParent());
        View wanted = focus == null ? null : list.body.findViewWithTag(focus);
        list.show(wanted == null ? add : wanted);
    }

    private void use(RuleFolderPage.Place place)
    {
        if (page.folders.stream().noneMatch(folder -> folder.address.equals(place.address)))
        {
            page.folders.add(new CustomLibraryPage.Folder(place.address, place.name, place.where));
            changed.run();
        }
        again.accept(rows -> rows.folderList("page.folder:" + place.address));
    }

    void tags()
    {
        TextView[] value = {null};
        value[0] = panel.opener("customise.tags", "tag", "Tags", tagSummary(page), () -> tagList(value[0]));
    }

    static String tagSummary(CustomLibraryPage page)
    {
        List<String> names = new ArrayList<>();
        for (Tag tag : page.tagsHere())
        {
            names.add(tag.name);
        }
        return names.isEmpty() ? "Any" : String.join(", ", names);
    }

    private void tagList(TextView value)
    {
        List<Tag> tags = People.of(context).tags();
        FloatingPanel list = new FloatingPanel(context, "Tags");
        list.note(tags.isEmpty() ? "No tags yet. Give a title one from its menu: hold OK, then Tags."
                                 : "Titles with any of the ticked tags are on the page.");
        for (Tag tag : tags)
        {
            View[] row = {null};
            row[0] = list.choice("page.tag:" + tag.id, PickerIcons.mark(tag.icon), tag.name, null,
                                 page.tags.contains(tag.id), () -> {
                                     if (!page.tags.remove(tag.id))
                                     {
                                         page.tags.add(tag.id);
                                     }
                                     FloatingPanel.tick(row[0], page.tags.contains(tag.id));
                                     value.setText(tagSummary(page));
                                     changed.run();
                                 });
        }
        if (tags.isEmpty())
        {
            list.choice("page.tag.none", "back", "Back", null, false, list::dismiss);
        }
        list.under((View) value.getParent());
        list.show(list.first());
    }

    /** In the top bar, as a row on Home, and where among your pages once there are several. */
    void where()
    {
        panel.heading("Where");
        panel.toggle("customise.topbar", PickerIcons.MARK + "Monitor", "In the top bar", null, page.topBar, on -> {
            page.topBar = on;
            changed.run();
        });
        panel.toggle("customise.home", "home", "A row on Home", null, page.home, on -> {
            page.home = on;
            changed.run();
        });
        List<CustomLibraryPage> pages = CustomLibraryPage.all(context);
        int place = CustomLibraryPage.place(pages, page.id);
        if (pages.size() > 1 && place < pages.size())
        {
            String[] places = java.util.Arrays.copyOf(PLACES, pages.size());
            panel.chips("customise.place", "sort", "Place among your pages", places, place, to -> {
                page.save(context, to);
                changed.run();
            });
        }
    }
}
