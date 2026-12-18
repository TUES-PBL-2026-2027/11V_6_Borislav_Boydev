package com.example.myapplication.auth;

import androidx.annotation.Nullable;

/** Who is signed in. Repositories only need to read this, so they never see {@link Session}. */
public interface CurrentUser {

    /** @return the signed-in user's id, or {@code null} when nobody is signed in */
    @Nullable
    String userId();
}
