package tues.sipy.app;

import android.app.Application;

import androidx.annotation.NonNull;

public final class SipyApplication extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        container.alerts().createChannel();
    }

    @NonNull
    public AppContainer container() {
        return container;
    }
}
