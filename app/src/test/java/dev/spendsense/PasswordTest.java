package dev.spendsense;

import org.junit.Test;
import static org.junit.Assert.*;

public class PasswordTest {
    @Test public void acceptsOnlyTheOriginalPassword() {
        String stored=Password.hash("correct horse ₹");
        assertTrue(Password.matches("correct horse ₹",stored));
        assertFalse(Password.matches("Correct horse ₹",stored));
        assertFalse(Password.matches("",stored));
    }
    @Test public void saltsEveryHashAndHidesThePassword() {
        String first=Password.hash("same-password"),second=Password.hash("same-password");
        assertNotEquals(first,second);
        assertFalse(first.contains("same-password"));
    }
    @Test public void rejectsMissingHash() { assertFalse(Password.matches("anything","")); }
}
