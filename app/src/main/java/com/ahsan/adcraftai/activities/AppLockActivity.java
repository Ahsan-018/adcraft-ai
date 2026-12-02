package com.ahsan.adcraftai.activities;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.ahsan.adcraftai.AdCraftApp;
import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.AppLockManager;
import com.google.android.material.button.MaterialButton;

public class AppLockActivity extends AppCompatActivity {

    private TextView tvLockStatus;
    private boolean isPromptShowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Hide content in Recent Apps switcher while locked
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_app_lock);

        tvLockStatus = findViewById(R.id.tvLockStatus);
        MaterialButton btnUnlock = findViewById(R.id.btnUnlockApp);

        // Prevent bypassing lock screen via system Back button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        btnUnlock.setOnClickListener(v -> triggerUnlockPrompt());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isPromptShowing) {
            triggerUnlockPrompt();
        }
    }

    private void triggerUnlockPrompt() {
        // Edge case: User removed phone PIN/fingerprint while App Lock was enabled
        if (!AppLockManager.isDeviceSecure(this)) {
            Toast.makeText(this, "Device screen lock was removed. App Lock turned off.", Toast.LENGTH_LONG).show();
            AppLockManager.setAppLockEnabled(this, false);
            AdCraftApp.markUnlockedNow();
            finish();
            overridePendingTransition(0, 0);
            return;
        }

        isPromptShowing = true;
        AppLockManager.authenticate(this, new AppLockManager.AuthCallback() {
            @Override
            public void onAuthSuccess() {
                isPromptShowing = false;
                AdCraftApp.markUnlockedNow();
                finish();
                overridePendingTransition(0, 0);
            }

            @Override
            public void onAuthFailedOrCancelled(String userMessage) {
                isPromptShowing = false;
                if (userMessage != null && userMessage.contains("Too many")) {
                    tvLockStatus.setText(userMessage);
                } else {
                    tvLockStatus.setText("Locked");
                }
            }
        });
    }
}