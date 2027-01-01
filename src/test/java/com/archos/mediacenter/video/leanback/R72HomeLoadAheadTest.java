package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.Test;

/**
 * R72 (owner, 11 Dec): Home rows get R24's cure: card-sized copies, the next cards loaded ahead both ways along a row,
 * the next row down laid out before it shows, and a fade only when a picture is genuinely late.
 */
public class R72HomeLoadAheadTest
{
    @Test
    public void theNextCardsAlongComeFirstThenTheOnesBehind()
    {
        assertEquals(Arrays.asList(4, 5, 6, 7, 8, 2, 1), HomeLoadAhead.along(3, 20));
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), HomeLoadAhead.along(0, 20));
        assertEquals(Arrays.asList(8, 7), HomeLoadAhead.along(9, 10));
        assertEquals(Arrays.asList(), HomeLoadAhead.along(0, 1));
    }

    @Test
    public void rowCardsReadCardSizedCopiesAndFadeOnlyWhenLate() throws Exception
    {
        String card = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/presenter/PreviewCardPresenter.java")));
        assertTrue(card.contains(
            "final boolean sizedCopy = style == Style.POSTER || style == Style.ROW || style == Style.CONTINUE;"));
        assertTrue(card.contains("request = rowRequest(uri, c.width, c.height, letterbox);"));
        assertTrue(card.contains("rowRequest(card, width, height, !landscape[0]).priority(Picasso.Priority.LOW)"));
        assertTrue(card.contains("if (sizedCopy && lateFade("));
    }

    @Test
    public void homeLoadsAlongEachRowAndTheNextRowDown() throws Exception
    {
        String pages = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java")));
        assertTrue(pages.contains("PreviewCardPresenter.loadRowAhead(getContext(), next, ofShow());"));
        assertTrue(pages.contains("extraLayoutSpace[1] = Math.max(extraLayoutSpace[1], dp(HomeLoadAhead.ROW_DP));"));
        assertTrue(pages.contains("extraLayoutSpace[0] = Math.max(extraLayoutSpace[0], dp(HomeLoadAhead.ROW_DP));"));
    }
}
