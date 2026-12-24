package tues.sipy.app.auth;

import androidx.annotation.NonNull;

public final class Credentials {

    private final String email;
    private final String password;

    public Credentials(@NonNull String email, @NonNull String password) {
        this.email = email;
        this.password = password;
    }

    @NonNull
    public String email() {
        return email;
    }

    @NonNull
    public String password() {
        return password;
    }

    @NonNull
    @Override
    public String toString() {
        return "Credentials{email=" + email + ", password=***}";
    }
}
