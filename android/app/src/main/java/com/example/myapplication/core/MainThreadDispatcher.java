package tues.sipy.app.core;

import android.os.Handler;

import androidx.annotation.NonNull;

public final class MainThreadDispatcher implements ResultDispatcher {

    private final Handler mainHandler;

    public MainThreadDispatcher(@NonNull Handler mainHandler) {
        this.mainHandler = mainHandler;
    }

    @Override
    public void dispatch(@NonNull Runnable result) {
        mainHandler.post(result);
    }
}
