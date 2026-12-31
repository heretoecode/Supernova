package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;

import com.archos.mediacenter.video.people.Person;

import org.junit.Test;

import java.util.List;

/** #285: "OK on Watching as …" put a user's name in the report. */
public class DiagnosticUsersTest
{
    private static final List<Person> USERS = List.of(
        new Person(1, Person.PERSON, "Alex", "Person", List.of()),
        new Person(2, Person.PERSON, "Al", "Person", List.of()),
        new Person(3, Person.GROUP, "Alex & Al (film night)", "Two people", List.of(1L, 2L)),
        new Person(4, Person.GUEST, "Guest", "Guest", List.of()));

    @Test public void usersAreNumbered()
    {
        assertEquals("Watching as User 1", DiagnosticUsers.hidden(USERS, "Watching as Alex"));
        assertEquals("User 1's history", DiagnosticUsers.hidden(USERS, "Alex's history"));
        assertEquals("User 2", DiagnosticUsers.hidden(USERS, "Al"));
        assertEquals("a group's own number", "Delete User 3?",
                     DiagnosticUsers.hidden(USERS, "Delete Alex & Al (film night)?"));
        assertEquals("Guest is nobody's name", "Watching as Guest", DiagnosticUsers.hidden(USERS, "Watching as Guest"));
        assertEquals("only whole words", "Alien, Alexandria", DiagnosticUsers.hidden(USERS, "Alien, Alexandria"));
    }

    /** Check 14: Settings shows the names the owner signs in with, and a sketch of the page went in the report. */
    @Test public void accountNamesAreLeftOut()
    {
        List<String> accounts = java.util.Arrays.asList("filmfan22", "", null);
        assertEquals("Signed in as an account name",
                     DiagnosticUsers.withoutAccounts(accounts, "Signed in as filmfan22"));
        assertEquals("an account name   ›", DiagnosticUsers.withoutAccounts(accounts, "filmfan22   ›"));
        assertEquals("Not signed in   ›", DiagnosticUsers.withoutAccounts(accounts, "Not signed in   ›"));
    }
}
