package tues.sipy.app.auth;

import androidx.annotation.NonNull;

public interface AuthCallback {

    void onSuccess();

    void onFailure(@NonNull AuthFailure failure);
}
