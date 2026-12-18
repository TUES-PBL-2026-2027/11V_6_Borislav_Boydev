package com.example.myapplication;

import android.app.Application;

import androidx.annotation.NonNull;

public final class SipyApplication extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
    }

    @NonNull
    public AppContainer container() {
        return container;
    }
}
