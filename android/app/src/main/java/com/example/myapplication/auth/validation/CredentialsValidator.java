package com.example.myapplication.auth.validation;

import androidx.annotation.NonNull;

/**
 * Checks form input before it is sent. Separate from the presenter (Single Responsibility),
 * and an interface so the rules can be swapped, for example to match a stricter Cognito
 * password policy (Open/Closed).
 */
public interface CredentialsValidator {

    @NonNull
    ValidationResult validateSignIn(@NonNull String email, @NonNull String password);

    @NonNull
    ValidationResult validateSignUp(@NonNull String email, @NonNull String password, @NonNull String confirmation);
}
