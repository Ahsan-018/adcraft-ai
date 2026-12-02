package com.ahsan.adcraftai.activities;

import android.content.Intent;
import com.ahsan.adcraftai.data.AppLockManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.BrandPrefManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View brandContainer = findViewById(R.id.layoutSplashBrand);
        brandContainer.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(500)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        BrandPrefManager prefManager = new BrandPrefManager(this);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent;
            if (prefManager.isSetupComplete()) {
                intent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                intent = new Intent(SplashActivity.this, BrandSetupActivity.class);
            }
            startActivity(intent);
            overridePendingTransition(0, 0);

            // Immediately cover with AppLockActivity on cold start if App Lock is ON
            if (AppLockManager.isAppLockEnabled(SplashActivity.this)) {
                Intent lockIntent = new Intent(SplashActivity.this, AppLockActivity.class);
                startActivity(lockIntent);
                overridePendingTransition(0, 0);
            }
            finish();
        }, 2200);
    }
}
//package com.ahsan.adcraftai.activities;
//
//import android.animation.AnimatorSet;
//import android.animation.ObjectAnimator;
//import android.content.Intent;
//import android.os.Bundle;
//import android.os.Handler;
//import android.os.Looper;
//import android.view.View;
//import android.view.animation.DecelerateInterpolator;
//import android.view.animation.OvershootInterpolator;
//import android.widget.ImageView;
//import android.widget.TextView;
//import androidx.appcompat.app.AppCompatDelegate;
//import androidx.appcompat.app.AppCompatActivity;
//
//import com.ahsan.adcraftai.R;
//import com.ahsan.adcraftai.data.BrandPrefManager;
//
//public class SplashActivity extends AppCompatActivity {
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_splash);
//
//        ImageView ivLogo = findViewById(R.id.ivSplashLogo);
//        TextView tvTitle = findViewById(R.id.tvSplashTitle);
//        TextView tvSubtitle = findViewById(R.id.tvSplashSubtitle);
//
//        // 1. Logo Pop-in with Bounce
//        ObjectAnimator logoFade = ObjectAnimator.ofFloat(ivLogo, "alpha", 0f, 1f).setDuration(600);
//        ObjectAnimator logoScaleX = ObjectAnimator.ofFloat(ivLogo, "scaleX", 0.3f, 1f).setDuration(750);
//        ObjectAnimator logoScaleY = ObjectAnimator.ofFloat(ivLogo, "scaleY", 0.3f, 1f).setDuration(750);
//        logoScaleX.setInterpolator(new OvershootInterpolator(1.5f));
//        logoScaleY.setInterpolator(new OvershootInterpolator(1.5f));
//
//        // 2. Friendly Bot Head Nod / Wiggle
//        ObjectAnimator logoWiggle = ObjectAnimator.ofFloat(ivLogo, "rotation", 0f, -10f, 10f, -5f, 5f, 0f);
//        logoWiggle.setDuration(700);
//        logoWiggle.setStartDelay(650);
//
//        // 3. Title & Subtitle Smooth Slide-Up
//        ObjectAnimator titleFade = ObjectAnimator.ofFloat(tvTitle, "alpha", 0f, 1f).setDuration(550);
//        ObjectAnimator titleSlide = ObjectAnimator.ofFloat(tvTitle, "translationY", 30f, 0f).setDuration(550);
//        titleFade.setStartDelay(500);
//        titleSlide.setStartDelay(500);
//        titleSlide.setInterpolator(new DecelerateInterpolator());
//
//        ObjectAnimator subFade = ObjectAnimator.ofFloat(tvSubtitle, "alpha", 0f, 1f).setDuration(550);
//        ObjectAnimator subSlide = ObjectAnimator.ofFloat(tvSubtitle, "translationY", 20f, 0f).setDuration(550);
//        subFade.setStartDelay(700);
//        subSlide.setStartDelay(700);
//        subSlide.setInterpolator(new DecelerateInterpolator());
//
//        AnimatorSet animatorSet = new AnimatorSet();
//        animatorSet.playTogether(logoFade, logoScaleX, logoScaleY, logoWiggle, titleFade, titleSlide, subFade, subSlide);
//        animatorSet.start();
//
//        BrandPrefManager prefManager = new BrandPrefManager(this);
//
//        // 3.2 seconds display time
//        new Handler(Looper.getMainLooper()).postDelayed(() -> {
//            Intent intent;
//            if (prefManager.isSetupComplete()) {
//                intent = new Intent(SplashActivity.this, MainActivity.class);
//            } else {
//                intent = new Intent(SplashActivity.this, BrandSetupActivity.class);
//            }
//            startActivity(intent);
//            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
//            finish();
//        }, 3200);
//    }
//}