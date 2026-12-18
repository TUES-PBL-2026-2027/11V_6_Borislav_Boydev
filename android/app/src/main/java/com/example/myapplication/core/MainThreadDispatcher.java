package com.example.myapplication.core;

import android.os.Handler;

import androidx.annotation.NonNull;

/** Delivers results on the main thread after a fixed delay, like a network round trip. */
public final class MainThreadDispatcher implements ResultDispatcher {

    private final Handler mainHandler;
    private final long delayMs;

    public MainThreadDispatcher(@NonNull Handler mainHandler, long delayMs) {
        this.mainHandler = mainHandler;
        this.delayMs = delayMs;
    }

    @Override
    public void dispatch(@NonNull Runnable result) {
        mainHandler.postDelayed(result, delayMs);
    }
}
