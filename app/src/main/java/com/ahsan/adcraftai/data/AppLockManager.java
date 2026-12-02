package com.ahsan.adcraftai.data;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

public class AppLockManager {

    private static final String TAG = "AppLockManager";
    private static final String PREF_NAME = "adcraft_security_prefs";
    private static final String KEY_APP_LOCK_ENABLED = "is_app_lock_enabled";

    public interface AuthCallback {
        void onAuthSuccess();
        void onAuthFailedOrCancelled(String userMessage);
    }

    public static boolean isAppLockEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_APP_LOCK_ENABLED, false);
    }

    public static void setAppLockEnabled(Context context, boolean enabled) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply();
    }

    /**
     * Checks if device has any PIN, Pattern, Password, or Biometric configured.
     */
    public static boolean isDeviceSecure(Context context) {
        KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        if (km != null && km.isDeviceSecure()) {
            return true;
        }
        BiometricManager bm = BiometricManager.from(context);
        int canAuth = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG
                | BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static void showNoScreenLockDialog(Context context) {
        new AlertDialog.Builder(context)
                .setTitle("Screen Lock Required")
                .setMessage("Set up a screen lock in your phone settings first")
                .setCancelable(true)
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    try {
                        context.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
                    } catch (Exception e) {
                        context.startActivity(new Intent(Settings.ACTION_SETTINGS));
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Launches BiometricPrompt with automatic PIN/Pattern/Password fallback across all Android versions.
     */
    public static void authenticate(@NonNull FragmentActivity activity, @NonNull AuthCallback callback) {
        if (!isDeviceSecure(activity)) {
            Log.d(TAG, "Device has no secure lock screen configured.");
            callback.onAuthFailedOrCancelled("Set up a screen lock in your phone settings first");
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(activity);
        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onAuthSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        Log.d(TAG, "Biometric errorCode=" + errorCode + ", msg=" + errString);

                        if (errorCode == BiometricPrompt.ERROR_LOCKOUT
                                || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) {
                            callback.onAuthFailedOrCancelled("Too many attempts. Try again later.");
                        } else if (errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL) {
                            callback.onAuthFailedOrCancelled("Set up a screen lock in your phone settings first");
                        } else {
                            // User cancelled or dismissed prompt
                            callback.onAuthFailedOrCancelled("App Lock not enabled");
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Log.d(TAG, "Biometric attempt did not match; prompt stays open for retry.");
                    }
                });

        BiometricPrompt.PromptInfo.Builder promptBuilder = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock AdCraft AI")
                .setSubtitle("Verify it's you");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptBuilder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG
                            | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        } else {
            // Android 10 (API 29) & older safe compatibility
            promptBuilder.setDeviceCredentialAllowed(true);
        }

        try {
            biometricPrompt.authenticate(promptBuilder.build());
        } catch (Exception e) {
            Log.d(TAG, "Exception starting BiometricPrompt: " + e.getMessage());
            callback.onAuthFailedOrCancelled("App Lock not enabled");
        }
    }
}