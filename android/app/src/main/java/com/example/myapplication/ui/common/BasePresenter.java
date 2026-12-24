package tues.sipy.app.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.Consumer;

public abstract class BasePresenter<V> {

    @Nullable private V view;

    public void attach(@NonNull V view) {
        this.view = view;
        onAttach(view);
    }

    public void detach() {
        view = null;
    }

    protected void onAttach(@NonNull V view) {
    }

    protected final void withView(@NonNull Consumer<V> action) {
        if (view != null) {
            action.accept(view);
        }
    }
}
