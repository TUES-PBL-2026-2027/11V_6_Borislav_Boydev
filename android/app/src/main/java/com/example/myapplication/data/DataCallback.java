package tues.sipy.app.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface DataCallback<T> {

    void onSuccess(@Nullable T value);

    void onError(@NonNull DataError error);
}
