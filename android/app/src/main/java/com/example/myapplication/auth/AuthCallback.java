package com.example.myapplication.auth;

import androidx.annotation.NonNull;

/** Result of an {@link AuthService} call. Always delivered on the main thread. */
public interface AuthCallback {

    void onSuccess();

    void onFailure(@NonNull AuthFailure failure);
}
