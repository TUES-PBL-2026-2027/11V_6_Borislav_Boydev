package tues.sipy.app.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

public final class AuthFailure {

    public enum Kind {
        INVALID_CREDENTIALS,
        NOT_CONFIRMED,
        ACCOUNT_EXISTS,
        INVALID_PASSWORD,
        INVALID_PARAMETER,
        WRONG_CODE,
        CODE_EXPIRED,
        TOO_MANY_ATTEMPTS,
        NETWORK,
        UNKNOWN
    }

    public static final AuthFailure INVALID_CREDENTIALS = new AuthFailure(Kind.INVALID_CREDENTIALS, null);
    public static final AuthFailure NOT_CONFIRMED = new AuthFailure(Kind.NOT_CONFIRMED, null);
    public static final AuthFailure ACCOUNT_EXISTS = new AuthFailure(Kind.ACCOUNT_EXISTS, null);
    public static final AuthFailure WRONG_CODE = new AuthFailure(Kind.WRONG_CODE, null);
    public static final AuthFailure CODE_EXPIRED = new AuthFailure(Kind.CODE_EXPIRED, null);
    public static final AuthFailure TOO_MANY_ATTEMPTS = new AuthFailure(Kind.TOO_MANY_ATTEMPTS, null);
    public static final AuthFailure NETWORK = new AuthFailure(Kind.NETWORK, null);
    public static final AuthFailure UNKNOWN = new AuthFailure(Kind.UNKNOWN, null);

    private final Kind kind;
    @Nullable private final String message;

    private AuthFailure(@NonNull Kind kind, @Nullable String message) {
        this.kind = kind;
        this.message = message;
    }

    @NonNull
    public static AuthFailure withMessage(@NonNull Kind kind, @Nullable String message) {
        return new AuthFailure(kind, message == null || message.trim().isEmpty() ? null : message.trim());
    }

    @NonNull
    public Kind kind() {
        return kind;
    }

    @Nullable
    public String message() {
        return message;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        if (!(other instanceof AuthFailure)) {
            return false;
        }
        AuthFailure that = (AuthFailure) other;
        return kind == that.kind && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, message);
    }

    @NonNull
    @Override
    public String toString() {
        return message == null ? kind.name() : kind.name() + ": " + message;
    }
}
