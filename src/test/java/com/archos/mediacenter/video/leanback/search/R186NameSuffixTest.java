package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;

import org.junit.Test;

/**
 * R186 (owner, 14 Dec): Search › People in your library showed a person named "Jr.)" with the initial "J": a credited
 * name split at the comma before "Jr.", and a role with a comma in it split inside its brackets. Suffixes stay with
 * their name and stray brackets go.
 */
public class R186NameSuffixTest
{
    @Test
    public void aNameEndingJrStaysWhole()
    {
        assertEquals(Arrays.asList("Robert Downey Jr.", "Mara Ellison"),
                     SearchLanding.names("Robert Downey, Jr. (Tony Stark), Mara Ellison (Herself)"));
    }

    @Test
    public void aRoleWithACommaNeverMakesAPerson()
    {
        assertEquals(Arrays.asList("Ada Lovelace", "Tom Finch"),
                     SearchLanding.names("Ada Lovelace (Herself, Jr.), Tom Finch"));
    }

    @Test
    public void strayBracketsAreDropped()
    {
        assertEquals(Arrays.asList("Kit Ward", "Sam Hale III"),
                     SearchLanding.names("Kit Ward), Sam Hale, III|"));
    }
}
