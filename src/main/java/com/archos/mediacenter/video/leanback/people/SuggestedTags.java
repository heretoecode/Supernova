package com.archos.mediacenter.video.leanback.people;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.TypefaceSpan;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.SuggestionReader;
import com.archos.mediacenter.video.people.Suggestions;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.TitleFacts;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * "Add suggested tags" (USERS_TAGS.md, `users-tags-v8/tv/26`): the strongest few for each title, shown before anything
 * is changed. From select mode for the ticked titles, from Library Care for every title.
 */
public final class SuggestedTags
{
    /** Tags per title to begin with, and at most. */
    public static final int USUAL = 2;
    public static final int MOST = 5;
    /** 1060 px at 1080p. */
    private static final int WIDTH_DP = 530;
    private static final int TOP_DP = 100;
    private static final int EXAMPLES = 3;
    private final Context context;
    private final Suggestions suggestions;
    private final Collection<String> titles;
    private final Runnable applied;
    private final FloatingPanel panel;
    private Suggestions.Plan plan;
    private TextView sum;
    private TextView more;
    private final List<View> examples = new ArrayList<>();

    private SuggestedTags(Context context, Suggestions suggestions, Collection<String> titles, Runnable applied)
    {
        this.context = context;
        this.suggestions = suggestions;
        this.titles = titles;
        this.applied = applied;
        panel = new FloatingPanel(context, "Add suggested tags");
    }

    /** Works out what would suit these titles (null: every title) and shows it; {@code applied} once it is done. */
    public static void preview(Context context, Snapshot library, Collection<String> titles, int most,
                               Runnable applied)
    {
        if (GuestNotice.locks(context))
        {
            return;
        }
        SuggestionReader.read(context, library, found -> new SuggestedTags(context, found, titles, applied).show(most));
    }

    private void show(int most)
    {
        Sheet.text(panel, "suggested.title", "Add suggested tags", 16, Color.WHITE, 9);
        TextView note = Sheet.text(panel, "suggested.note", "From TMDB keywords, collections and studios, and your own "
            + "tags. Only your tags, and new ones shared by 5 or more titles.", 11, SupernovaStyle.TEXT_SECONDARY, 4);
        ((View) note).setPadding(0, 0, 0, panel.dp(4));
        String[] steps = new String[MOST];
        for (int n = 0; n < MOST; n++)
        {
            steps[n] = String.valueOf(n + 1);
        }
        panel.chips("suggested.most", "layers", "Top tags per title", "The strongest suggestions only", steps, most - 1,
                    at -> fill(at + 1));
        panel.line();
        sum = Sheet.text(panel, "suggested.sum", "", 14, Color.WHITE, 8);
        for (int n = 0; n < EXAMPLES; n++)
        {
            panel.fact("suggested.title." + n, "film", " ", " ", "");
            examples.add(panel.body.findViewWithTag("suggested.title." + n));
        }
        more = Sheet.text(panel, "suggested.more", "", 11.5f, SupernovaStyle.TEXT_SECONDARY, 4);
        View apply = panel.foot("suggested.choice", new String[] {"Apply", "Cancel"}, new String[] {"check", "close"},
                                which -> {
                                    panel.dismiss();
                                    if (which == 0)
                                    {
                                        apply();
                                    }
                                });
        fill(most);
        int width = panel.dp(WIDTH_DP);
        int left = (context.getResources().getDisplayMetrics().widthPixels - width) / 2;
        panel.over(new Rect(left, panel.dp(TOP_DP), left + width, 0));
        panel.dimPage();
        panel.show(plan.adds.isEmpty() ? panel.body.findViewWithTag("suggested.choice.1") : apply);
    }

    /** What this many a title would add. */
    private void fill(int most)
    {
        plan = suggestions.plan(titles, most);
        SpannableStringBuilder words = new SpannableStringBuilder();
        if (plan.adds.isEmpty())
        {
            words.append("Nothing to suggest for ").append(titles == null ? "your titles" : "these titles")
                .append(" yet");
        }
        else
        {
            words.append("Adds ");
            strong(words, count(plan.tags, "tag"));
            words.append(" across ").append(count(plan.adds.size(), "title"));
            if (!plan.newTags.isEmpty())
            {
                words.append(" · ");
                strong(words, count(plan.newTags.size(), "new tag"));
                List<String> names = new ArrayList<>();
                plan.newTags.forEach(tag -> names.add(tag.name));
                words.append(": ").append(String.join(", ", names));
            }
        }
        sum.setText(words);
        List<Map.Entry<TitleFacts, List<Object>>> adds = new ArrayList<>(plan.adds.entrySet());
        for (int n = 0; n < EXAMPLES; n++)
        {
            boolean there = n < adds.size();
            examples.get(n).setVisibility(there ? View.VISIBLE : View.GONE);
            if (there)
            {
                say(examples.get(n), "label", adds.get(n).getKey().name);
                say(examples.get(n), "second", names(adds.get(n).getValue()));
                examples.get(n).setContentDescription(adds.get(n).getKey().name + ", " + names(adds.get(n).getValue()));
            }
        }
        int rest = adds.size() - EXAMPLES;
        more.setText(adds.isEmpty() ? "" : (rest > 0 ? "and " + rest + " more · n" : "N") + "othing changes until Apply");
        panel.body.findViewWithTag("suggested.choice.0").setVisibility(adds.isEmpty() ? View.GONE : View.VISIBLE);
        panel.refit();
    }

    private static void say(View row, String tag, String words)
    {
        ((TextView) row.findViewWithTag(tag)).setText(words);
    }

    /** "Classics · Ghibli (new)". */
    private static String names(List<Object> tags)
    {
        List<String> names = new ArrayList<>();
        for (Object tag : tags)
        {
            names.add(tag instanceof Tag ? ((Tag) tag).name : ((Suggestions.NewTag) tag).name + " (new)");
        }
        return String.join(" · ", names);
    }

    private static void strong(SpannableStringBuilder words, String part)
    {
        int from = words.length();
        words.append(part);
        words.setSpan(new TypefaceSpan("sans-serif-medium"), from, words.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static String count(int count, String what)
    {
        return count + " " + what + (count == 1 ? "" : "s");
    }

    private void apply()
    {
        People people = People.of(context);
        List<String> changing = new ArrayList<>();
        plan.adds.keySet().forEach(title -> changing.add(title.title));
        People.Kept kept = people.keep(changing);
        List<Tag> made = plan.apply(people, Viewer.id(context));
        Diagnostics.event("suggested_tags_added", "tags", plan.tags, "titles", plan.adds.size(), "new_tags",
                          made.size());
        applied.run();
        Dialog notice = UndoNotice.show(context, count(plan.tags, "tag") + " added to "
                                                     + count(plan.adds.size(), "title"), () -> {
                                                         people.putBack(kept);
                                                         made.forEach(tag -> people.deleteTag(tag.id));
                                                         applied.run();
                                                     });
        notice.setTitle("Suggested tags added");
    }
}
