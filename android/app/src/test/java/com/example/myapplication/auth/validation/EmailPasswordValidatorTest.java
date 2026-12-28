package tues.sipy.app.auth.validation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EmailPasswordValidatorTest {

    private static final String STRONG = "Secret-12";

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

    @Test
    public void signUp_acceptsAPasswordThatMeetsTheCognitoPolicy() {
        assertTrue(validator.validateSignUp("ana@sipy.bg", STRONG, STRONG).isValid());
    }

    @Test
    public void signUp_rejectsPasswordsMissingAnyRule() {
        String[] weak = {"Sec-12", "secret-12", "SECRET-12", "Secret-ab", "Secret123"};
        for (String password : weak) {
            assertEquals(password, ValidationError.WEAK_PASSWORD,
                    validator.validateSignUp("ana@sipy.bg", password, password).password());
        }
    }

    @Test
    public void signUp_requiresMatchingRepeat() {
        ValidationResult result = validator.validateSignUp("ana@sipy.bg", STRONG, "Secret-13");
        assertEquals(ValidationError.PASSWORDS_MISMATCH, result.repeat());
        assertNull(result.password());
        assertEquals(ValidationError.REQUIRED, validator.validateSignUp("ana@sipy.bg", STRONG, "").repeat());
    }

    @Test
    public void code_mustBeSixDigits() {
        assertNull(validator.validateCode(" 012345 "));
        assertEquals(ValidationError.REQUIRED, validator.validateCode(""));
        assertEquals(ValidationError.INVALID_CODE, validator.validateCode("12345"));
        assertEquals(ValidationError.INVALID_CODE, validator.validateCode("1234567"));
        assertEquals(ValidationError.INVALID_CODE, validator.validateCode("12a456"));
    }
}
