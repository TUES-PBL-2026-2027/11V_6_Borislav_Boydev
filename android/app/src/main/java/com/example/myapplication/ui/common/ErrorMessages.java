package tues.sipy.app.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.R;
import tues.sipy.app.auth.AuthFailure;
import tues.sipy.app.auth.validation.EmailPasswordValidator;
import tues.sipy.app.auth.validation.ValidationError;
import tues.sipy.app.data.DataError;
import tues.sipy.app.domain.validation.InputError;
import tues.sipy.app.domain.validation.NameRules;

public final class ErrorMessages {

    private final Context context;

    public ErrorMessages(@NonNull Context context) {
        this.context = context;
    }

    @NonNull
    public String of(@NonNull DataError error) {
        if (error.message() != null) {
            return error.message();
        }
        switch (error.kind()) {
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
        if (failure.message() != null) {
            return failure.message();
        }
        switch (failure.kind()) {
            case INVALID_CREDENTIALS:
                return context.getString(R.string.auth_error_invalid_credentials);
            case NOT_CONFIRMED:
                return context.getString(R.string.auth_error_not_confirmed);
            case ACCOUNT_EXISTS:
                return context.getString(R.string.auth_error_account_exists);
            case INVALID_PASSWORD:
                return context.getString(R.string.error_weak_password, EmailPasswordValidator.MIN_PASSWORD_LENGTH);
            case WRONG_CODE:
                return context.getString(R.string.auth_error_wrong_code);
            case CODE_EXPIRED:
                return context.getString(R.string.auth_error_code_expired);
            case TOO_MANY_ATTEMPTS:
                return context.getString(R.string.auth_error_too_many_attempts);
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
            case WEAK_PASSWORD:
                return context.getString(R.string.error_weak_password, EmailPasswordValidator.MIN_PASSWORD_LENGTH);
            case PASSWORDS_MISMATCH:
                return context.getString(R.string.error_passwords_mismatch);
            case INVALID_CODE:
                return context.getString(R.string.error_invalid_code, EmailPasswordValidator.CODE_LENGTH);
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
