package tues.sipy.app.ui.common;

import androidx.annotation.NonNull;
import androidx.core.util.Supplier;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import java.util.HashMap;
import java.util.Map;

public final class PresenterHolder extends ViewModel {

    private final Map<Class<?>, BasePresenter<?>> presenters = new HashMap<>();

    @NonNull
    public static <P extends BasePresenter<?>> P get(@NonNull ViewModelStoreOwner owner, @NonNull Class<P> type,
                                                     @NonNull Supplier<P> factory) {
        PresenterHolder holder = new ViewModelProvider(owner).get(PresenterHolder.class);
        P presenter = type.cast(holder.presenters.get(type));
        if (presenter == null) {
            presenter = factory.get();
            holder.presenters.put(type, presenter);
        }
        return presenter;
    }
}
