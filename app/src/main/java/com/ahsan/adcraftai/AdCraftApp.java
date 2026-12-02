package com.ahsan.adcraftai;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.ahsan.adcraftai.activities.AppLockActivity;
import com.ahsan.adcraftai.activities.SplashActivity;
import com.ahsan.adcraftai.data.AppLockManager;
import com.ahsan.adcraftai.data.BrandPrefManager;

public class AdCraftApp extends Application implements DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private static final long LOCK_TIMEOUT_MS = 30_000L; // 30 seconds
    private static boolean isSessionUnlocked = false;
    private static long backgroundTimestamp = 0L;
    private Activity currentActivity;

    public static void markUnlockedNow() {
        isSessionUnlocked = true;
        backgroundTimestamp = 0L;
    }

    public static boolean isLocked(Application app) {
        return AppLockManager.isAppLockEnabled(app) && !isSessionUnlocked;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Cold start: always start locked if App Lock is enabled
        isSessionUnlocked = false;
        registerActivityLifecycleCallbacks(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        // App went to background
        if (AppLockManager.isAppLockEnabled(this)) {
            backgroundTimestamp = SystemClock.elapsedRealtime();
            if (currentActivity != null) {
                currentActivity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        }
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        // App came to foreground
        if (!AppLockManager.isAppLockEnabled(this)) return;

        if (backgroundTimestamp > 0L) {
            long elapsed = SystemClock.elapsedRealtime() - backgroundTimestamp;
            if (elapsed >= LOCK_TIMEOUT_MS) {
                isSessionUnlocked = false;
            }
        }

        if (!isSessionUnlocked && currentActivity != null
                && !(currentActivity instanceof AppLockActivity)
                && !(currentActivity instanceof SplashActivity)) {
            launchLockScreen(currentActivity);
        }
    }

    private void launchLockScreen(Activity activity) {
        Intent intent = new Intent(activity, AppLockActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0); // Zero flicker
    }

    private void syncWindowSecurityFlag(Activity activity) {
        if (activity instanceof AppLockActivity) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            return;
        }
        boolean blockScreenshotsOn = new BrandPrefManager(this).isBlockScreenshotsEnabled();
        if (activity instanceof SplashActivity) {
            if (blockScreenshotsOn) {
                activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            } else {
                activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
            return;
        }
        boolean lockActive = AppLockManager.isAppLockEnabled(this) && !isSessionUnlocked;

        if (lockActive || blockScreenshotsOn) {
            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
        syncWindowSecurityFlag(activity);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        currentActivity = activity;
        syncWindowSecurityFlag(activity);
        if (AppLockManager.isAppLockEnabled(this) && !isSessionUnlocked
                && !(activity instanceof AppLockActivity)
                && !(activity instanceof SplashActivity)) {
            launchLockScreen(activity);
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        currentActivity = activity;
        syncWindowSecurityFlag(activity);
    }

    @Override public void onActivityPaused(@NonNull Activity activity) {}
    @Override public void onActivityStopped(@NonNull Activity activity) {}
    @Override public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}
    @Override public void onActivityDestroyed(@NonNull Activity activity) {}
}

//package com.ahsan.adcraftai;
//
//import android.app.Activity;
//import android.app.Application;
//import android.content.Intent;
//import android.os.Bundle;
//import android.os.SystemClock;
//import android.view.WindowManager;
//
//import androidx.annotation.NonNull;
//import androidx.annotation.Nullable;
//import androidx.lifecycle.DefaultLifecycleObserver;
//import androidx.lifecycle.LifecycleOwner;
//import androidx.lifecycle.ProcessLifecycleOwner;
//
//import com.ahsan.adcraftai.activities.AppLockActivity;
//import com.ahsan.adcraftai.activities.SplashActivity;
//import com.ahsan.adcraftai.data.AppLockManager;
//
//public class AdCraftApp extends Application implements DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {
//
//    private static final long LOCK_TIMEOUT_MS = 30_000L; // 30 seconds
//    private static boolean isSessionUnlocked = false;
//    private static long backgroundTimestamp = 0L;
//    private Activity currentActivity;
//
//    public static void markUnlockedNow() {
//        isSessionUnlocked = true;
//        backgroundTimestamp = 0L;
//    }
//
//    public static boolean isLocked(Application app) {
//        return AppLockManager.isAppLockEnabled(app) && !isSessionUnlocked;
//    }
//
//    @Override
//    public void onCreate() {
//        super.onCreate();
//        // Cold start: always start locked if App Lock is enabled
//        isSessionUnlocked = false;
//        registerActivityLifecycleCallbacks(this);
//        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
//    }
//
//    @Override
//    public void onStop(@NonNull LifecycleOwner owner) {
//        // App went to background
//        if (AppLockManager.isAppLockEnabled(this)) {
//            backgroundTimestamp = SystemClock.elapsedRealtime();
//            if (currentActivity != null) {
//                currentActivity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
//            }
//        }
//    }
//
//    @Override
//    public void onStart(@NonNull LifecycleOwner owner) {
//        // App came to foreground
//        if (!AppLockManager.isAppLockEnabled(this)) return;
//
//        if (backgroundTimestamp > 0L) {
//            long elapsed = SystemClock.elapsedRealtime() - backgroundTimestamp;
//            if (elapsed >= LOCK_TIMEOUT_MS) {
//                isSessionUnlocked = false;
//            }
//        }
//
//        if (!isSessionUnlocked && currentActivity != null
//                && !(currentActivity instanceof AppLockActivity)
//                && !(currentActivity instanceof SplashActivity)) {
//            launchLockScreen(currentActivity);
//        }
//    }
//
//    private void launchLockScreen(Activity activity) {
//        Intent intent = new Intent(activity, AppLockActivity.class);
//        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
//        activity.startActivity(intent);
//        activity.overridePendingTransition(0, 0); // Zero flicker
//    }
//
//    @Override
//    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
//        if (AppLockManager.isAppLockEnabled(this) && !isSessionUnlocked) {
//            activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
//        }
//    }
//
//    @Override
//    public void onActivityStarted(@NonNull Activity activity) {
//        currentActivity = activity;
//        if (AppLockManager.isAppLockEnabled(this) && !isSessionUnlocked
//                && !(activity instanceof AppLockActivity)
//                && !(activity instanceof SplashActivity)) {
//            launchLockScreen(activity);
//        }
//    }
//
//    @Override
//    public void onActivityResumed(@NonNull Activity activity) {
//        currentActivity = activity;
//    }
//
//    @Override public void onActivityPaused(@NonNull Activity activity) {}
//    @Override public void onActivityStopped(@NonNull Activity activity) {}
//    @Override public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {}
//    @Override public void onActivityDestroyed(@NonNull Activity activity) {}
//}