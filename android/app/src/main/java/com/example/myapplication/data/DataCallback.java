package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Result of a repository call. Delivered on the main thread. */
public interface DataCallback<T> {

    /** @param value the result; {@code null} only for calls that return nothing ({@code Void}) */
    void onSuccess(@Nullable T value);

    void onError(@NonNull DataError error);
}
