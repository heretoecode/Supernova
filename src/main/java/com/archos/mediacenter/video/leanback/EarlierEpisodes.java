package com.archos.mediacenter.video.leanback;

import java.util.ArrayList;
import java.util.List;

/**
 * The earlier episodes of the season that can go with one (DETAILS.md › Delete episode file, `details-v3/tv/28`):
 * "Also delete ‹ None · Watched only · All earlier ›", each naming its episodes, so nothing goes unnamed.
 */
final class EarlierEpisodes
{
    /** Longer than this and it wouldn't fit beside "Also delete". */
    private static final int ROOM = 26;

    /** One of them with all its copies: watched once any copy is. */
    record Episode(int number, boolean watched, List<DeleteWarning.File> files)
    {
    }

    /** One choice, and the files it adds. */
    record Step(String words, List<DeleteWarning.File> files)
    {
    }

    private EarlierEpisodes()
    {
    }

    /** The choices for these, in the order of their numbers; none when there is nothing earlier. */
    static List<Step> steps(List<Episode> earlier)
    {
        List<Step> steps = new ArrayList<>();
        if (earlier.isEmpty())
        {
            return steps;
        }
        steps.add(new Step("None", List.of()));
        List<Episode> watched = new ArrayList<>(earlier);
        watched.removeIf(episode -> !episode.watched());
        if (!watched.isEmpty())
        {
            steps.add(step("Watched only", watched, earlier));
        }
        steps.add(step("All earlier", earlier, earlier));
        return steps;
    }

    /** The choice it starts on: Watched only where there is one, else None. */
    static int first(List<Step> steps)
    {
        return steps.size() > 2 ? 1 : 0;
    }

    private static Step step(String name, List<Episode> these, List<Episode> earlier)
    {
        List<DeleteWarning.File> files = new ArrayList<>();
        for (Episode episode : these)
        {
            files.addAll(episode.files());
        }
        return new Step(name + " · " + range(numbers(these), numbers(earlier)), files);
    }

    private static List<Integer> numbers(List<Episode> episodes)
    {
        List<Integer> numbers = new ArrayList<>();
        for (Episode episode : episodes)
        {
            numbers.add(episode.number());
        }
        return numbers;
    }

    /**
     * "E3", "E1 and E2", "E1 – E10", "E1 – E10 except E7"; "6 of E1 – E10" when there would be too much to name.
     *
     * @param all what the library has: an episode it never had isn't an exception
     */
    static String range(List<Integer> chosen, List<Integer> all)
    {
        int count = chosen.size();
        int first = chosen.get(0);
        int last = chosen.get(count - 1);
        if (count < 3)
        {
            return "E" + first + (count == 2 ? " and E" + last : "");
        }
        List<Integer> staying = new ArrayList<>(all);
        staying.removeAll(chosen);
        staying.removeIf(number -> number < first || number > last);
        String span = "E" + first + " – E" + last;
        if (staying.isEmpty())
        {
            return span;
        }
        String except = span + " except E" + staying.get(0) + (staying.size() == 2 ? " and E" + staying.get(1) : "");
        return staying.size() > 2 || except.length() > ROOM ? count + " of " + span : except;
    }
}
