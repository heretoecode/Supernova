package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.people.SuggestedTags;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.SuggestionReader;
import com.archos.mediacenter.video.people.Suggestions;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.TitleFacts;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.Viewer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Library Care › Tags (USERS_TAGS.md, `users-tags-v8/tv/10`, `16`, `16b`, `27`): new titles that are nobody's yet, and
 * the tags that would suit your titles, each one press. Nothing is tagged without one.
 */
final class CareTags
{
    static final String UNTAGGED = "untagged";
    static final String SUGGESTED = "suggested";
    /** "New" titles are this recent: four weeks. */
    static final long NEW_FOR_MS = TimeUnit.DAYS.toMillis(28);
    /** Rows drawn at once; the next ones come up as these are answered. */
    private static final int ROWS = 40;

    /** The Library Care tab. */
    interface Host
    {
        void redraw();

        void open(String page);

        /** These titles in select mode on their library page, all ticked. */
        void tag(Collection<String> titles);
    }

    private final Context context;
    private final FileRows rows;
    private final Host host;
    /** The suggestions the open page began with, less those answered since. */
    private Suggestions suggestions;
    private List<Suggestions.Suggestion> titles;
    private List<Suggestions.NewTag> newTags;
    private int most = SuggestedTags.USUAL;
    private boolean looking;

    CareTags(Context context, FileRows rows, Host host)
    {
        this.context = context;
        this.rows = rows;
        this.host = host;
    }

    /** The two rows on Library Care itself. */
    void section(LinearLayout column)
    {
        rows.heading(column, "Tags", TagsList.ICON, true);
        if (People.of(context).several())
        {
            List<Entry> untagged = untagged();
            String since = "Added since " + new SimpleDateFormat("d MMM", Locale.UK).format(new Date(since()));
            List<FileRows.Action> actions = new ArrayList<>();
            if (!untagged.isEmpty())
            {
                actions.add(new FileRows.Action("Tag them", TagsList.ICON, () -> host.tag(names(untagged))));
                actions.add(new FileRows.Action("Show them", "list", () -> host.open(UNTAGGED)));
            }
            rows.actionRow(column, PickerIcons.mark(PickerIcons.PERSON), "New titles without a user", since,
                           LibraryCareCounts.pill(untagged.size(), "title", "titles"), actions, !untagged.isEmpty());
        }
        Suggestions found = SuggestionReader.ready(context, library());
        if (found == null)
        {
            look(null);
        }
        int count = found == null ? 0 : found.byTitle.size();
        int fresh = found == null ? 0 : found.newTags.size();
        String pill = found == null ? "Looking…"
            : count == 0 && fresh > 0 ? LibraryCareCounts.pill(fresh, "new tag", "new tags")
                                      : LibraryCareCounts.pill(count, "title", "titles");
        rows.row(column, "sparkle", "Suggested tags", "Titles that look like a tag you use", pill,
                 count + fresh > 0 ? () -> host.open(SUGGESTED) : null, false);
    }

    private static Snapshot library()
    {
        return PreviewLibraryLoader.memoryCache();
    }

    private void look(Consumer<Suggestions> then)
    {
        Snapshot library = library();
        if (library == null || looking)
        {
            return;
        }
        looking = true;
        SuggestionReader.read(context, library, found -> {
            looking = false;
            if (then != null)
            {
                then.accept(found);
            }
            host.redraw();
        });
    }

    static long since()
    {
        return System.currentTimeMillis() - NEW_FOR_MS;
    }

    /** Titles that came in the last four weeks and are nobody's; a show counts from its first episode here. */
    private List<Entry> untagged()
    {
        Snapshot library = library();
        if (library == null)
        {
            return Collections.emptyList();
        }
        Snapshot whole = library.whole == null ? library : library.whole;
        Map<Long, Long> came = new HashMap<>();
        for (Entry episode : whole.episodes)
        {
            came.merge(episode.show, episode.added, Math::min);
        }
        People people = People.of(context);
        List<Entry> found = new ArrayList<>();
        for (Entry entry : UserViews.everything(library))
        {
            long added = entry.media instanceof Tvshow ? came.getOrDefault(entry.show, entry.added) : entry.added;
            String title = TimeUnit.SECONDS.toMillis(added) < since() ? null : Titles.of(entry);
            if (title != null && people.usersOf(title).isEmpty())
            {
                found.add(entry);
            }
        }
        found.sort(Comparator.comparingLong(entry -> -entry.added));
        return found;
    }

    private static List<String> names(List<Entry> entries)
    {
        List<String> names = new ArrayList<>();
        entries.forEach(entry -> names.add(Titles.of(entry)));
        return names;
    }

    /** A page is opened from its row: the suggestions are looked at afresh. */
    void opened()
    {
        suggestions = null;
        titles = null;
        newTags = null;
        most = SuggestedTags.USUAL;
    }

    /** Draws one of its two pages, the path to it first; false when the page isn't one of them. */
    boolean page(LinearLayout column, String page)
    {
        if (page.equals(UNTAGGED))
        {
            untaggedPage(column);
            return true;
        }
        if (page.equals(SUGGESTED))
        {
            suggestedPage(column);
            return true;
        }
        return false;
    }

    /** "Library Care › Suggested tags · 48 titles", the page's own name bright. */
    private void crumb(LinearLayout column, String name, String count)
    {
        String path = "Library Care › ";
        SpannableString words = new SpannableString(path + name + (count.isEmpty() ? "" : " · " + count));
        int from = path.length();
        words.setSpan(new ForegroundColorSpan(Color.WHITE), from, from + name.length(),
                      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.setSpan(new StyleSpan(Typeface.BOLD), from, from + name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView crumb = rows.text("", 15, FilesPage.SECOND_LINE);
        crumb.setTag("care.crumb");
        crumb.setText(words);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
        size.bottomMargin = SupernovaStyle.dp(context, 12);
        column.addView(crumb, size);
    }

    private void untaggedPage(LinearLayout column)
    {
        List<Entry> untagged = untagged();
        crumb(column, "New titles without a user", count(untagged.size(), "title"));
        if (untagged.isEmpty())
        {
            column.addView(rows.text("Every new title has a user", 16, Color.WHITE));
            return;
        }
        SimpleDateFormat day = new SimpleDateFormat("d MMM", Locale.UK);
        for (Entry entry : untagged.subList(0, Math.min(ROWS, untagged.size())))
        {
            boolean show = entry.media instanceof Tvshow;
            String line = (show ? "TV show" : (entry.year() > 0 ? entry.year() + " · " : "") + "Movie") + " · added "
                + day.format(new Date(TimeUnit.SECONDS.toMillis(entry.added)));
            FileRows.Action tag = new FileRows.Action("Tags", TagsList.ICON, () -> TagsList.forAll(
                context, Collections.singletonList(Titles.of(entry)), host::redraw));
            rows.actionRow(column, show ? "tv" : "film", PreviewPages.displayName(entry), line, null,
                           Collections.singletonList(tag), false);
        }
        more(column, untagged.size());
    }

    /** What is left of a long list, under it. */
    private void more(LinearLayout column, int count)
    {
        if (count > ROWS)
        {
            note(column, "and " + (count - ROWS) + " more, as these are done");
        }
    }

    private void note(LinearLayout column, String words)
    {
        TextView note = rows.text(words, 14, FilesPage.SECOND_LINE);
        note.setSingleLine(false);
        note.setPadding(SupernovaStyle.dp(context, 14), SupernovaStyle.dp(context, 14), 0, 0);
        column.addView(note);
    }

    private static String count(int count, String what)
    {
        return count + " " + what + (count == 1 ? "" : "s");
    }

    private void suggestedPage(LinearLayout column)
    {
        if (titles == null)
        {
            Suggestions ready = SuggestionReader.ready(context, library());
            if (ready == null)
            {
                crumb(column, "Suggested tags", "");
                column.addView(rows.text("Looking at your titles…", 16, Color.WHITE));
                look(null);
                return;
            }
            suggestions = ready;
            titles = ready.strongest();
            newTags = new ArrayList<>(ready.newTags);
        }
        String fresh = newTags.isEmpty() ? "" : count(newTags.size(), "new tag");
        crumb(column, "Suggested tags", titles.isEmpty() ? fresh
            : (fresh.isEmpty() ? "" : fresh + " · ") + count(titles.size(), "title"));
        if (titles.isEmpty() && newTags.isEmpty())
        {
            column.addView(rows.text("Nothing to suggest just now", 16, Color.WHITE));
            return;
        }
        rows.heading(column, "Every Title", "sparkle", false);
        column.addView(everyTitle());
        if (!newTags.isEmpty())
        {
            rows.heading(column, "New Tags", "plus", true);
            newTags.forEach(tag -> newTag(column, tag));
        }
        if (!titles.isEmpty())
        {
            rows.heading(column, "Titles", "sparkle", true);
            titles.subList(0, Math.min(ROWS, titles.size())).forEach(one -> title(column, one));
            more(column, titles.size());
        }
        note(column, "Nothing is tagged until you press; a skipped suggestion doesn't come back. Folder rules you set "
            + "apply on their own.");
    }

    /** The strongest few for all of them, shown before anything is added. */
    private TransferRow everyTitle()
    {
        TransferRow all = new TransferRow(context, "care.every", "sparkle", null);
        TransferRow.Look look = new TransferRow.Look();
        look.name = "Add top suggestions for every title";
        look.second = "Shows what it will add first; Undo afterwards";
        all.show(look);
        all.setTag("files.row.first");
        all.setContentDescription(look.name);
        all.stepped(move -> {
            most = Math.max(1, Math.min(SuggestedTags.MOST, most + move));
            all.value("Top " + most);
        });
        all.value("Top " + most);
        all.setOnClickListener(pressed -> SuggestedTags.preview(context, library(), null, most, () -> {
            opened();
            host.redraw();
        }));
        all.setLayoutParams(new LinearLayout.LayoutParams(-1, SupernovaStyle.dp(context, TransferRow.HEIGHT_DP)));
        return all;
    }

    private void newTag(LinearLayout column, Suggestions.NewTag tag)
    {
        FileRows.Action make = new FileRows.Action("Make tag", "plus", () -> {
            newTags.remove(tag);
            make(tag);
        });
        FileRows.Action skip = new FileRows.Action("Skip", "close", () -> {
            newTags.remove(tag);
            People.of(context).skip(Suggestions.NEW, tag.what, true);
            Diagnostics.event("suggestion_skipped", "kind", "new_tag");
            host.redraw();
        });
        rows.actionRow(column, PickerIcons.mark(tag.icon), tag.name, tag.why, null, Arrays.asList(make, skip), false);
    }

    /** `16c`: made and given to its titles at once; Undo takes both back. */
    private void make(Suggestions.NewTag wanted)
    {
        People people = People.of(context);
        List<String> members = new ArrayList<>();
        for (TitleFacts one : wanted.titles)
        {
            members.add(one.title);
        }
        Tag made = people.addTag(wanted.name, wanted.icon, Viewer.id(context));
        people.tag(members, made.id, true);
        Diagnostics.event("tag_made", "titles", members.size(), "suggested", true);
        host.redraw();
        UndoNotice.show(context, wanted.name + " made · " + wanted.titles.size() + " titles tagged; rename or change its "
                                     + "icon in Edit users and tags.", () -> {
                                         people.deleteTag(made.id);
                                         newTags.add(0, wanted);
                                         host.redraw();
                                     });
    }

    private void title(LinearLayout column, Suggestions.Suggestion one)
    {
        FileRows.Action add = new FileRows.Action("Add " + one.name(), "check", () -> answer(one, true));
        FileRows.Action skip = new FileRows.Action("Skip", "close", () -> answer(one, false));
        String line = (one.title.show ? "TV show" : (one.title.year > 0 ? one.title.year + " · " : "") + "Movie")
            + " · " + one.why;
        rows.actionRow(column, PickerIcons.mark(one.icon()), one.title.name, line, null, Arrays.asList(add, skip),
                       false);
    }

    private void answer(Suggestions.Suggestion one, boolean add)
    {
        titles.remove(one);
        People people = People.of(context);
        if (!add)
        {
            people.skip(one.title.title, one.what(), true);
        }
        else if (one.tag != null)
        {
            people.tag(Collections.singletonList(one.title.title), one.tag.id, true);
        }
        else
        {
            people.giveTo(Collections.singletonList(one.title.title), one.user.id, true);
        }
        Diagnostics.event(add ? "suggestion_added" : "suggestion_skipped", "kind", one.tag != null ? "tag" : "user");
        host.redraw();
    }
}
