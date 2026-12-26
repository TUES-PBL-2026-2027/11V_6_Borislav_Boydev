package tues.sipy.app.auth;

import androidx.annotation.NonNull;

public interface Session extends CurrentUser {

    void start(@NonNull String userId);

    void end();
}
