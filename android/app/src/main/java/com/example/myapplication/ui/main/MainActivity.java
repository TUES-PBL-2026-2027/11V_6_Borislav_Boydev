package com.example.myapplication.ui.main;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.example.myapplication.ui.common.WindowInsets;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Hosts the three tabs of the bottom bar: Начало, План, Климат.
 * Each tab is a placeholder until its feature is built; replace it in {@link #fragmentFor}.
 */
public final class MainActivity extends AppCompatActivity {

    /** Main as the only screen in the task, e.g. after sign-in. */
    @NonNull
    public static Intent fresh(@NonNull Context context) {
        return new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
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
            return PlaceholderFragment.newInstance(R.string.tab_plan);
        }
        if (tabId == R.id.tab_climate) {
            return PlaceholderFragment.newInstance(R.string.tab_climate);
        }
        return PlaceholderFragment.newInstance(R.string.tab_home);
    }
}
