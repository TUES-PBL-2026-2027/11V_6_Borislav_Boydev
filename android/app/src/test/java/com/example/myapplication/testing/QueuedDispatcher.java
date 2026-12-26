package tues.sipy.app.testing;

import androidx.annotation.NonNull;

import tues.sipy.app.core.ResultDispatcher;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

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

    public void releasePending() {
        List<Runnable> pending = new ArrayList<>(queue);
        queue.clear();
        for (Runnable runnable : pending) {
            runnable.run();
        }
    }

    public void releaseAll() {
        while (!queue.isEmpty()) {
            queue.poll().run();
        }
    }
}
