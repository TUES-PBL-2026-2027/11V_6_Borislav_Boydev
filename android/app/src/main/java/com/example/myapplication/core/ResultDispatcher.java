package com.example.myapplication.core;

import androidx.annotation.NonNull;

/**
 * Decides on which thread, and when, a result reaches its callback.
 *
 * <p>The fake backends post through this instead of a {@code Handler}, so the app delivers
 * results on the main thread after a short delay while tests deliver them at once.
 */
public interface ResultDispatcher {

    void dispatch(@NonNull Runnable result);
}
