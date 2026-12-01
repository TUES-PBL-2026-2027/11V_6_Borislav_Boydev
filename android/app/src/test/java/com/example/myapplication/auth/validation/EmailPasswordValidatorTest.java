package com.example.myapplication.auth.validation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EmailPasswordValidatorTest {
    private final EmailPasswordValidator validator = new EmailPasswordValidator();
    @Test
    public void signIn_acceptsAnyNonEmptyPassword() {
        assertTrue(validator.validateSignIn("ana@sipy.bg", "x").isValid());
    }
    @Test
    public void signIn_flagsEmptyAndMalformedEmail() {
        assertEquals(ValidationError.REQUIRED, validator.validateSignIn("  ", "x").email());
        assertEquals(ValidationError.INVALID_EMAIL, validator.validateSignIn("ana@sipy", "x").email());
    }
    @Test
    public void signUp_requiresMinimumLengthAndMatchingConfirmation() {
        ValidationResult shortPw = validator.validateSignUp("ana@sipy.bg", "short", "short");
        assertEquals(ValidationError.PASSWORD_TOO_SHORT, shortPw.password());
        ValidationResult mismatch = validator.validateSignUp("ana@sipy.bg", "longenough", "longenougH");
        assertNull(mismatch.password());
        assertEquals(ValidationError.PASSWORDS_DONT_MATCH, mismatch.confirmation());
        assertTrue(validator.validateSignUp("ana@sipy.bg", "longenough", "longenough").isValid());
    }
}
