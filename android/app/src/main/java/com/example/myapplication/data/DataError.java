package tues.sipy.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

public final class DataError {

    public enum Kind {
        NETWORK,
        NOT_SIGNED_IN,
        NOT_FOUND,
        REJECTED,
        UNKNOWN
    }

    public static final DataError NETWORK = new DataError(Kind.NETWORK, null);
    public static final DataError NOT_SIGNED_IN = new DataError(Kind.NOT_SIGNED_IN, null);
    public static final DataError NOT_FOUND = new DataError(Kind.NOT_FOUND, null);
    public static final DataError UNKNOWN = new DataError(Kind.UNKNOWN, null);

    private final Kind kind;
    @Nullable private final String message;

    private DataError(@NonNull Kind kind, @Nullable String message) {
        this.kind = kind;
        this.message = message;
    }

    @NonNull
    public static DataError withMessage(@NonNull Kind kind, @Nullable String message) {
        return new DataError(kind, message == null || message.trim().isEmpty() ? null : message.trim());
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
        if (!(other instanceof DataError)) {
            return false;
        }
        DataError that = (DataError) other;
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
