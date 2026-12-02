package com.ahsan.adcraftai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.BrandPrefManager;
import com.ahsan.adcraftai.data.DatabaseHelper;
import com.ahsan.adcraftai.fragments.ChatFragment;
import com.ahsan.adcraftai.fragments.SavedFragment;
import com.ahsan.adcraftai.fragments.ToolsFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private DatabaseHelper dbHelper;
    private BrandPrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefManager = new BrandPrefManager(this);
        BrandPrefManager.applySavedTheme(prefManager.getThemeMode());
        applyScreenshotPreference();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        TextView tvGreeting = findViewById(R.id.tvGreeting);
        TextView tvHeaderBrand = findViewById(R.id.tvHeaderBrand);
        ImageButton btnEditBrand = findViewById(R.id.btnEditBrand);
        bottomNav = findViewById(R.id.bottomNavigation);

        String brand = prefManager.getBrandName();
        tvGreeting.setText("Welcome back, " + brand);
        tvHeaderBrand.setText(brand + " Studio");

        btnEditBrand.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, BrandSetupActivity.class)));

        updateSavedBadge();

        if (savedInstanceState == null) {
            loadFragment(new ToolsFragment());
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();
            if (id == R.id.nav_tools) {
                selected = new ToolsFragment();
            } else if (id == R.id.nav_chat) {
                selected = new ChatFragment();
            } else if (id == R.id.nav_saved) {
                dbHelper.clearUnseenCount();
                updateSavedBadge();
                selected = new SavedFragment();
            }
            if (selected != null) {
                loadFragment(selected);
                updateSavedBadge();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyScreenshotPreference();
        updateSavedBadge();
    }

    private void applyScreenshotPreference() {
        if (prefManager == null) {
            prefManager = new BrandPrefManager(this);
        }
        if (prefManager.isBlockScreenshotsEnabled()) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    public void updateSavedBadge() {
        if (bottomNav == null || dbHelper == null) return;
        int unseen = dbHelper.getUnseenCount();
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_saved);
        if (unseen > 0) {
            badge.setVisible(true);
            badge.setNumber(unseen);
        } else {
            badge.setVisible(false);
            badge.clearNumber();
        }
    }

    public void switchToTab(int navItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(navItemId);
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
//package com.ahsan.adcraftai.activities;
//
//import android.content.Intent;
//import android.os.Bundle;
//import android.widget.ImageButton;
//import android.widget.TextView;
//
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.fragment.app.Fragment;
//
//import com.ahsan.adcraftai.R;
//import com.ahsan.adcraftai.data.BrandPrefManager;
//import com.ahsan.adcraftai.data.DatabaseHelper;
//import com.ahsan.adcraftai.fragments.ChatFragment;
//import com.ahsan.adcraftai.fragments.SavedFragment;
//import com.ahsan.adcraftai.fragments.ToolsFragment;
//import com.google.android.material.badge.BadgeDrawable;
//import com.google.android.material.bottomnavigation.BottomNavigationView;
//
//public class MainActivity extends AppCompatActivity {
//
//    private BottomNavigationView bottomNav;
//    private DatabaseHelper dbHelper;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        BrandPrefManager bootPrefs = new BrandPrefManager(this);
//        BrandPrefManager.applySavedTheme(bootPrefs.getThemeMode());
//        if (bootPrefs.isBlockScreenshotsEnabled()) {
//            getWindow().setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE,
//                    android.view.WindowManager.LayoutParams.FLAG_SECURE);
//        }
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_main);
//
//        BrandPrefManager prefManager = new BrandPrefManager(this);
//        dbHelper = new DatabaseHelper(this);
//
//        TextView tvGreeting = findViewById(R.id.tvGreeting);
//        TextView tvHeaderBrand = findViewById(R.id.tvHeaderBrand);
//        ImageButton btnEditBrand = findViewById(R.id.btnEditBrand);
//        bottomNav = findViewById(R.id.bottomNavigation);
//
//        String brand = prefManager.getBrandName();
//        tvGreeting.setText("Welcome back, " + brand);
//        tvHeaderBrand.setText(brand + " Studio");
//
//        btnEditBrand.setOnClickListener(v ->
//                startActivity(new Intent(MainActivity.this, BrandSetupActivity.class)));
//
//        updateSavedBadge();
//
//        if (savedInstanceState == null) {
//            loadFragment(new ToolsFragment());
//        }
//
//        bottomNav.setOnItemSelectedListener(item -> {
//            Fragment selected = null;
//            int id = item.getItemId();
//            if (id == R.id.nav_tools) {
//                selected = new ToolsFragment();
//            } else if (id == R.id.nav_chat) {
//                selected = new ChatFragment();
//            } else if (id == R.id.nav_saved) {
//                dbHelper.clearUnseenCount();
//                updateSavedBadge();
//                selected = new SavedFragment();
//            }
//            if (selected != null) {
//                loadFragment(selected);
//                updateSavedBadge();
//                return true;
//            }
//            return false;
//        });
//    }
//
//    @Override
//    protected void onResume() {
//        super.onResume();
//        updateSavedBadge();
//    }
//
//    public void updateSavedBadge() {
//        if (bottomNav == null || dbHelper == null) return;
//        int unseen = dbHelper.getUnseenCount();
//        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_saved);
//        if (unseen > 0) {
//            badge.setVisible(true);
//            badge.setNumber(unseen);
//        } else {
//            badge.setVisible(false);
//            badge.clearNumber();
//        }
//    }
//
//    public void switchToTab(int navItemId) {
//        if (bottomNav != null) {
//            bottomNav.setSelectedItemId(navItemId);
//        }
//    }
//
//    private void loadFragment(Fragment fragment) {
//        getSupportFragmentManager()
//                .beginTransaction()
//                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
//                .replace(R.id.fragmentContainer, fragment)
//                .commit();
//    }
//}