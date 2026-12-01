package com.example.myapplication.ui.click;

import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;

public final class DebouncedClickListener implements View.OnClickListener {
    public static final long DEFAULT_INTERVAL_MS = 600L;
    private final View.OnClickListener delegate;
    private final long intervalMs;
    private long lastClickAt;
    public DebouncedClickListener(@NonNull View.OnClickListener delegate, long intervalMs) {
        this.delegate = delegate;
        this.intervalMs = intervalMs;
        this.lastClickAt = -intervalMs;
    }
    @NonNull
    public static View.OnClickListener wrap(@NonNull View.OnClickListener delegate) {
        return new DebouncedClickListener(delegate, DEFAULT_INTERVAL_MS);
    }
    @Override
    public void onClick(View view) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastClickAt < intervalMs) {
            return;
        }
        lastClickAt = now;
        delegate.onClick(view);
    }
}
