package tues.sipy.app.ui.main;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import tues.sipy.app.AppContainer;
import tues.sipy.app.R;
import tues.sipy.app.ui.climate.ClimateFragment;
import tues.sipy.app.ui.common.NotificationPermission;
import tues.sipy.app.ui.common.SignedIn;
import tues.sipy.app.ui.common.WindowInsets;
import tues.sipy.app.ui.home.HomeFragment;
import tues.sipy.app.ui.plan.PlanFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class MainActivity extends AppCompatActivity {

    private final NotificationPermission notificationPermission = new NotificationPermission(this);

    @NonNull
    public static Intent fresh(@NonNull Context context) {
        return new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SignedIn.orGoToLogin(this)) {
            return;
        }
        WindowInsets.drawBehindSystemBars(this);
        setContentView(R.layout.activity_main);
        WindowInsets.padForStatusBar(findViewById(R.id.tab_container));
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        bottomNav.setOnItemReselectedListener(item -> { });
        if (savedInstanceState == null) {
            showTab(R.id.tab_home);
            AppContainer.from(this).pushRegistrar().registerCurrentToken();
            notificationPermission.requestIfNeeded();
        }
    }

    private void showTab(@IdRes int tabId) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.tab_container, fragmentFor(tabId))
                .commit();
    }

    @NonNull
    private static Fragment fragmentFor(@IdRes int tabId) {
        if (tabId == R.id.tab_plan) {
            return new PlanFragment();
        }
        if (tabId == R.id.tab_climate) {
            return new ClimateFragment();
        }
        return new HomeFragment();
    }
}
