package tues.sipy.app.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;

public final class Result<T> implements DataCallback<T> {

    public T value;
    public DataError error;

    @Override
    public void onSuccess(@Nullable T v) {
        value = v;
    }

    @Override
    public void onError(@NonNull DataError e) {
        error = e;
    }
}
