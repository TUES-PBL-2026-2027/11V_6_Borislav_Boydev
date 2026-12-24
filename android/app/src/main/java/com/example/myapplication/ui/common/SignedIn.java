package tues.sipy.app.ui.common;

import android.app.Activity;

import androidx.annotation.NonNull;

import tues.sipy.app.AppContainer;
import tues.sipy.app.ui.login.LoginActivity;

public final class SignedIn {

    private SignedIn() {
    }

    public static boolean orGoToLogin(@NonNull Activity activity) {
        if (AppContainer.from(activity).currentUser().userId() != null) {
            return true;
        }
        activity.startActivity(LoginActivity.fresh(activity));
        activity.finish();
        return false;
    }
}
