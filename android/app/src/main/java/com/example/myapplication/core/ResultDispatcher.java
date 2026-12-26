package tues.sipy.app.core;

import androidx.annotation.NonNull;

public interface ResultDispatcher {

    void dispatch(@NonNull Runnable result);
}
