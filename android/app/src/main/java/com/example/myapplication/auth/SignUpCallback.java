package tues.sipy.app.auth;

import androidx.annotation.NonNull;

public interface SignUpCallback {

    void onSignedUp(boolean confirmed);

    void onFailure(@NonNull AuthFailure failure);
}
