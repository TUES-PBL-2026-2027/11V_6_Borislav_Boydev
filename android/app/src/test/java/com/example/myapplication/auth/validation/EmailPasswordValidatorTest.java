package tues.sipy.app.auth.validation;

import static org.junit.Assert.assertEquals;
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
    public void signIn_requiresAPassword() {
        assertEquals(ValidationError.REQUIRED, validator.validateSignIn("ana@sipy.bg", "").password());
    }
}
