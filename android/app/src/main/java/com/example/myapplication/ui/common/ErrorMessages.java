package com.example.myapplication.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.auth.AuthFailure;
import com.example.myapplication.auth.validation.EmailPasswordValidator;
import com.example.myapplication.auth.validation.ValidationError;
import com.example.myapplication.data.DataError;
import com.example.myapplication.domain.validation.InputError;
import com.example.myapplication.domain.validation.NameRules;

/** Turns error codes from the domain and data layers into text for the user. */
public final class ErrorMessages {

    private final Context context;

    public ErrorMessages(@NonNull Context context) {
        this.context = context;
    }

    @NonNull
    public String of(@NonNull DataError error) {
        switch (error) {
            case NETWORK:
                return context.getString(R.string.error_network);
            case NOT_SIGNED_IN:
                return context.getString(R.string.error_not_signed_in);
            case NOT_FOUND:
                return context.getString(R.string.error_not_found);
            default:
                return context.getString(R.string.error_unknown);
        }
    }

    @NonNull
    public String of(@NonNull AuthFailure failure) {
        switch (failure) {
            case INVALID_CREDENTIALS:
                return context.getString(R.string.auth_error_invalid_credentials);
            case ACCOUNT_EXISTS:
                return context.getString(R.string.auth_error_account_exists);
            case NETWORK:
                return context.getString(R.string.error_network);
            default:
                return context.getString(R.string.error_unknown);
        }
    }

    @Nullable
    public String of(@Nullable ValidationError error) {
        if (error == null) {
            return null;
        }
        switch (error) {
            case REQUIRED:
                return context.getString(R.string.error_required);
            case INVALID_EMAIL:
                return context.getString(R.string.error_invalid_email);
            case PASSWORD_TOO_SHORT:
                return context.getString(R.string.error_password_too_short,
                        EmailPasswordValidator.MIN_PASSWORD_LENGTH);
            case PASSWORDS_DONT_MATCH:
                return context.getString(R.string.error_passwords_mismatch);
            default:
                throw new IllegalArgumentException("Unhandled " + error);
        }
    }

    @Nullable
    public String of(@Nullable InputError error) {
        if (error == null) {
            return null;
        }
        switch (error) {
            case REQUIRED:
                return context.getString(R.string.error_required);
            case TOO_LONG:
                return context.getString(R.string.error_too_long, NameRules.MAX_LENGTH);
            case INVALID_FORMAT:
                return context.getString(R.string.error_invalid_format);
            default:
                throw new IllegalArgumentException("Unhandled " + error);
        }
    }
}
