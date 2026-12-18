package com.example.myapplication.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.Consumer;

/**
 * Holds the view of an MVP screen between {@link #attach} and {@link #detach}. Results that
 * arrive after the screen is gone are dropped by {@link #withView}, never delivered to a dead view.
 */
public abstract class BasePresenter<V> {

    @Nullable private V view;

    public void attach(@NonNull V view) {
        this.view = view;
        onAttach(view);
    }

    public void detach() {
        view = null;
    }

    /** Called after every attach, e.g. to render the state kept across a configuration change. */
    protected void onAttach(@NonNull V view) {
    }

    protected final void withView(@NonNull Consumer<V> action) {
        if (view != null) {
            action.accept(view);
        }
    }
}
