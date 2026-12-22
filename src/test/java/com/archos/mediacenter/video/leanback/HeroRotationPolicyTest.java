package com.archos.mediacenter.video.leanback;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/** Checks hero pool eligibility, balance and idle rotation timing. */
public class HeroRotationPolicyTest {
    private HeroRotationPolicy.Candidate<String> title(String id, boolean tv) {
        return new HeroRotationPolicy.Candidate<>(id, tv, id);
    }
    private List<List<HeroRotationPolicy.Candidate<String>>> sources() {
        List<List<HeroRotationPolicy.Candidate<String>>> result = new ArrayList<>();
        for (int i = 0; i < 4; i++)
            result.add(new ArrayList<>());
        return result;
    }
    @Test
    public void balancedUniquePoolIncludesEveryApprovedSourceWithoutForcedAlternation() {
        List<List<HeroRotationPolicy.Candidate<String>>> sources = sources();
        for (int i = 0; i < 20; i++)
            sources.get(0).add(title("recent" + i, i % 2 == 0));
        sources.get(1).add(title("trending-film", false));
        sources.get(2).add(title("popular-show", true));
        sources.get(3).add(title("because-film", false));
        sources.get(1).add(title("recent0", true));
        List<HeroRotationPolicy.Selection<String>> selected =
            HeroRotationPolicy.select(sources, Collections.emptyList(), row -> true);
        assertEquals(10, selected.size());
        assertEquals(5, selected.stream().filter(row -> row.candidate.television).count());
        HashSet<String> ids = new HashSet<>();
        for (HeroRotationPolicy.Selection<String> row : selected)
            assertTrue(ids.add(row.candidate.identity));
        assertTrue(ids.containsAll(Arrays.asList("trending-film", "popular-show", "because-film")));
        assertEquals(selected.get(0).candidate.identity,
            HeroRotationPolicy.select(sources, Collections.emptyList(), row -> true).get(0).candidate.identity);
    }
    @Test
    public void typeShortageFillsFromOtherTypeAndNeverDuplicatesOrAddsIneligibleTitles() {
        List<List<HeroRotationPolicy.Candidate<String>>> sources = sources();
        for (int i = 0; i < 8; i++)
            sources.get(0).add(title("movie" + i, false));
        sources.get(1).add(title("tv0", true));
        sources.get(2).add(title("movie0", false));
        sources.get(3).add(title("watched", true));
        List<HeroRotationPolicy.Candidate<String>> fallback =
            Arrays.asList(title("movie9", false), title("resume", true));
        List<HeroRotationPolicy.Selection<String>> result = HeroRotationPolicy.select(
            sources, fallback, row -> !row.identity.equals("watched") && !row.identity.equals("resume"));
        assertEquals(10, result.size());
        assertEquals(1, result.stream().filter(row -> row.candidate.television).count());
        assertFalse(result.stream().anyMatch(
            row -> row.candidate.identity.equals("watched") || row.candidate.identity.equals("resume")));
        assertTrue(result.stream().anyMatch(row -> row.candidate.identity.equals("movie9") && row.source == 4));
    }
    @Test
    public void fallbackSuppliesMissingBalanceBeforeQuotaAndSmallLibrariesStaySmall() {
        List<List<HeroRotationPolicy.Candidate<String>>> sources = sources();
        for (int i = 0; i < 12; i++)
            sources.get(0).add(title("movie" + i, false));
        List<HeroRotationPolicy.Candidate<String>> fallback = new ArrayList<>();
        for (int i = 0; i < 5; i++)
            fallback.add(title("tv" + i, true));
        assertEquals(5,
            HeroRotationPolicy.select(sources, fallback, row -> true)
                .stream()
                .filter(row -> row.candidate.television)
                .count());
        List<List<HeroRotationPolicy.Candidate<String>>> tiny = sources();
        tiny.get(0).add(title("one", true));
        tiny.get(1).add(title("one", true));
        assertEquals(1, HeroRotationPolicy.select(tiny, Collections.emptyList(), row -> true).size());
        assertTrue(HeroRotationPolicy.select(sources, Collections.emptyList(), row -> false).isEmpty());
    }
    /** R40 (owner, 10 Dec): the first change one interval after the last key press (it was 30 s), then each interval. */
    @Test
    public void r40FirstChangeOneIntervalAfterTheLastPressThenEveryInterval() {
        HeroRotationPolicy.Clock clock = new HeroRotationPolicy.Clock();
        clock.resume(100);
        assertFalse(clock.due(8_099, true, true, 10));
        assertTrue("8 s after the last press", clock.due(8_100, true, true, 10));
        assertFalse(clock.due(16_099, true, true, 10));
        assertTrue("then every interval", clock.due(16_100, true, true, 10));
        clock.input(17_000);
        assertFalse("a press starts the wait again", clock.due(24_999, true, true, 10));
        assertTrue(clock.due(25_000, true, true, 10));
        clock.interval(12_000);
        clock.input(30_000);
        assertFalse(clock.due(41_999, true, true, 10));
        assertTrue("the chosen interval, 12 s", clock.due(42_000, true, true, 10));
    }

    @Test
    public void lifecycleHiddenHeroReducedMotionAndSingleTitleNeverAutoAdvance() {
        HeroRotationPolicy.Clock clock = new HeroRotationPolicy.Clock();
        clock.resume(0);
        clock.suspend();
        assertFalse(clock.due(30000, true, true, 10));
        clock.resume(40000);
        assertFalse(clock.due(70000, false, true, 10));
        assertFalse(clock.due(70000, true, false, 10));
        assertFalse(clock.due(70000, true, true, 1));
        assertTrue(clock.due(70000, true, true, 10));
        clock.resume(80000);
        assertFalse(clock.due(87999, true, true, 10));
    }
}
