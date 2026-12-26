package tues.sipy.app.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import tues.sipy.app.data.DataCallback;
import tues.sipy.app.data.DataError;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class AwaitedResult<T> implements DataCallback<T> {

    private static final long TIMEOUT_SECONDS = 5;

    private final CountDownLatch done = new CountDownLatch(1);
    private T value;
    private DataError error;

    @Override
    public void onSuccess(@Nullable T result) {
        value = result;
        done.countDown();
    }

    @Override
    public void onError(@NonNull DataError result) {
        error = result;
        done.countDown();
    }

    public T value() throws InterruptedException {
        await();
        if (error != null) {
            throw new AssertionError("Expected success but got " + error);
        }
        return value;
    }

    public DataError error() throws InterruptedException {
        await();
        if (error == null) {
            throw new AssertionError("Expected an error but got " + value);
        }
        return error;
    }

    private void await() throws InterruptedException {
        if (!done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            throw new AssertionError("No result within " + TIMEOUT_SECONDS + " s");
        }
    }
}
