package com.example.myapplication.auth;

/** Why sign-in or sign-up failed. The UI turns each one into a message. */
public enum AuthFailure {
    INVALID_CREDENTIALS,
    ACCOUNT_EXISTS,
    NETWORK,
    UNKNOWN
}
