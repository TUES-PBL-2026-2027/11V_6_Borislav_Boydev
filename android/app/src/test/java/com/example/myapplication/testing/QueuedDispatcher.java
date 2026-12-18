package com.example.myapplication.testing;

import androidx.annotation.NonNull;

import com.example.myapplication.core.ResultDispatcher;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds results until the test releases them, so it can check in-between states and answers
 * that arrive out of order. {@link #immediate()} delivers at once instead.
 */
public final class QueuedDispatcher implements ResultDispatcher {

    private final ArrayDeque<Runnable> queue = new ArrayDeque<>();
    private final boolean immediate;

    private QueuedDispatcher(boolean immediate) {
        this.immediate = immediate;
    }

    public static QueuedDispatcher queued() {
        return new QueuedDispatcher(false);
    }

    public static QueuedDispatcher immediate() {
        return new QueuedDispatcher(true);
    }

    @Override
    public void dispatch(@NonNull Runnable result) {
        if (immediate) {
            result.run();
        } else {
            queue.add(result);
        }
    }

    /** Delivers what is pending now; results those trigger stay queued. */
    public void releasePending() {
        List<Runnable> pending = new ArrayList<>(queue);
        queue.clear();
        for (Runnable runnable : pending) {
            runnable.run();
        }
    }

    /** Delivers everything, including results triggered by delivered ones. */
    public void releaseAll() {
        while (!queue.isEmpty()) {
            queue.poll().run();
        }
    }
}
