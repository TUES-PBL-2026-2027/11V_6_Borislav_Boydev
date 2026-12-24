package tues.sipy.app.domain.device;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DeviceCode {

    private static final Pattern FORMAT = Pattern.compile("^SIPY-?([A-Z0-9]{4})-?([A-Z0-9]{4})$");

    private final String id;
    private final String secret;

    private DeviceCode(String id, String secret) {
        this.id = id;
        this.secret = secret;
    }

    @Nullable
    public static DeviceCode parse(@NonNull String raw) {
        String compact = raw.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        Matcher matcher = FORMAT.matcher(compact);
        if (!matcher.matches()) {
            return null;
        }
        return new DeviceCode("SIPY-" + matcher.group(1), matcher.group(2));
    }

    @NonNull
    public String deviceId() {
        return id;
    }

    @NonNull
    public String secret() {
        return secret;
    }

    @NonNull
    @Override
    public String toString() {
        return id + "-****";
    }
}
