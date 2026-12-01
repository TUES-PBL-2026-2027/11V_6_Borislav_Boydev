package com.example.myapplication.ui.login;

import androidx.annotation.NonNull;

public enum AuthMode {
    SIGN_IN,
    SIGN_UP;
    @NonNull
    public AuthMode opposite() {
        return this == SIGN_IN ? SIGN_UP : SIGN_IN;
    }
}
