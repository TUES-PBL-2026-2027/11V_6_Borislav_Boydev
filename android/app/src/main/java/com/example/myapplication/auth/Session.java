package com.example.myapplication.auth;

import androidx.annotation.NonNull;

/** The signed-in user, as written by an {@link AuthService} on success. */
public interface Session extends CurrentUser {

    void start(@NonNull String userId);

    void end();
}
