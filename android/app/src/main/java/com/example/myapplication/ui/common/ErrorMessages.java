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
        switch (error) {
            case NETWORK:
                return context.getString(R.string.error_network);
            case NOT_SIGNED_IN:
                return context.getString(R.string.error_not_signed_in);
            case NOT_FOUND:
                return context.getString(R.string.error_not_found);
            case INVALID_DEVICE_CODE:
                return context.getString(R.string.error_invalid_device_code);
            case DEVICE_ALREADY_CLAIMED:
                return context.getString(R.string.error_device_already_claimed);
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
