package com.ahsan.adcraftai.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BrandPrefManager {

    private static final String PREF_NAME = "adcraft_brand_prefs";

    private static final String KEY_SETUP_DONE = "is_setup_done";
    private static final String KEY_BRAND_NAME = "brand_name";
    private static final String KEY_LOGO_URI = "brand_logo_uri";
    private static final String KEY_CATEGORIES = "brand_categories";
    private static final String KEY_LANGUAGE = "default_language";
    private static final String KEY_TONE = "default_tone";
    private static final String KEY_THEME_MODE = "theme_mode"; // 0=Light, 1=Dark, 2=System

    // Business details & target audience
    private static final String KEY_WHATSAPP = "business_whatsapp";
    private static final String KEY_INSTAGRAM = "business_instagram";
    private static final String KEY_CITY = "business_city";
    private static final String KEY_AUDIENCE = "target_audience";

    // Security & Privacy
    private static final String KEY_APP_LOCK = "security_app_lock";
    private static final String KEY_BLOCK_SCREENSHOTS = "security_block_screenshots";

    // Notifications
    private static final String KEY_DAILY_REMINDER = "notify_daily_reminder";
    private static final String KEY_REMINDER_TIME = "notify_reminder_time";

    // Optional Account
    private static final String KEY_USER_EMAIL = "account_email";
    private static final String KEY_USER_NAME = "account_name";

    private final SharedPreferences prefs;

    public BrandPrefManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSetupDone() {
        return prefs.getBoolean(KEY_SETUP_DONE, false);
    }
    public boolean isSetupComplete() {
        return isSetupDone();
    }
    public void setSetupDone(boolean done) {
        prefs.edit().putBoolean(KEY_SETUP_DONE, done).apply();
    }

    public String getBrandName() {
        return prefs.getString(KEY_BRAND_NAME, "Friends Electro Mart");
    }

    public void setBrandName(String name) {
        prefs.edit().putString(KEY_BRAND_NAME, name.trim()).apply();
    }

    public String getLogoUri() {
        return prefs.getString(KEY_LOGO_URI, "");
    }

    public void setLogoUri(String uri) {
        prefs.edit().putString(KEY_LOGO_URI, uri).apply();
    }

    public List<String> getCategories() {
        String raw = prefs.getString(KEY_CATEGORIES, "Electronics & Gadgets, LED & Lighting");
        List<String> list = new ArrayList<>();
        if (raw != null && !raw.trim().isEmpty()) {
            for (String s : raw.split(",")) {
                if (!s.trim().isEmpty()) list.add(s.trim());
            }
        }
        return list;
    }

    public void setCategories(List<String> categories) {
        String joined = android.text.TextUtils.join(", ", categories);
        prefs.edit().putString(KEY_CATEGORIES, joined).apply();
    }

    // Backward-compatible helper used by ToolsFragment & ChatFragment
    public String getNiche() {
        List<String> cats = getCategories();
        return cats.isEmpty() ? "Electronics & Gadgets" : android.text.TextUtils.join(", ", cats);
    }

    public String getDefaultLanguage() {
        return prefs.getString(KEY_LANGUAGE, "Bilingual");
    }

    public void setDefaultLanguage(String lang) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply();
    }

    public String getDefaultTone() {
        return prefs.getString(KEY_TONE, "Friendly");
    }

    public void setDefaultTone(String tone) {
        prefs.edit().putString(KEY_TONE, tone).apply();
    }

    // Theme: 0 = Light, 1 = Dark, 2 = System
    public int getThemeMode() {
        return prefs.getInt(KEY_THEME_MODE, 0);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        applySavedTheme(mode);
    }

    public static void applySavedTheme(int mode) {
        if (mode == 1) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (mode == 2) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    // Business Details
    public String getWhatsapp() { return prefs.getString(KEY_WHATSAPP, ""); }
    public void setWhatsapp(String val) { prefs.edit().putString(KEY_WHATSAPP, val.trim()).apply(); }

    public String getInstagram() { return prefs.getString(KEY_INSTAGRAM, ""); }
    public void setInstagram(String val) { prefs.edit().putString(KEY_INSTAGRAM, val.trim()).apply(); }

    public String getCity() { return prefs.getString(KEY_CITY, ""); }
    public void setCity(String val) { prefs.edit().putString(KEY_CITY, val.trim()).apply(); }

    public String getTargetAudience() { return prefs.getString(KEY_AUDIENCE, "Students, Families"); }
    public void setTargetAudience(String val) { prefs.edit().putString(KEY_AUDIENCE, val).apply(); }

    // Security & Privacy
    public boolean isAppLockEnabled() { return prefs.getBoolean(KEY_APP_LOCK, false); }
    public void setAppLockEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply(); }

    public boolean isBlockScreenshotsEnabled() { return prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false); }
    public void setBlockScreenshotsEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_BLOCK_SCREENSHOTS, enabled).apply(); }

    // Notifications
    public boolean isDailyReminderEnabled() { return prefs.getBoolean(KEY_DAILY_REMINDER, false); }
    public void setDailyReminderEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_DAILY_REMINDER, enabled).apply(); }

    public String getReminderTime() { return prefs.getString(KEY_REMINDER_TIME, "08:00 PM"); }
    public void setReminderTime(String time) { prefs.edit().putString(KEY_REMINDER_TIME, time).apply(); }

    // Account (Guest vs Signed In)
    public boolean isSignedIn() { return !getUserEmail().isEmpty(); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, ""); }
    public String getUserName() { return prefs.getString(KEY_USER_NAME, "Guest User"); }

    public void signInUser(String name, String email) {
        prefs.edit().putString(KEY_USER_NAME, name).putString(KEY_USER_EMAIL, email).apply();
    }

    public void signOutUser() {
        prefs.edit().remove(KEY_USER_NAME).remove(KEY_USER_EMAIL).apply();
    }

    // Builds rich brand context string for AI Studio & Strategy Chat
    public String buildPromptBrandContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("Brand: ").append(getBrandName())
                .append(" | Categories: ").append(getNiche())
                .append(" | Target Audience: ").append(getTargetAudience());
        if (!getCity().isEmpty()) sb.append(" | City/Region: ").append(getCity());
        if (!getWhatsapp().isEmpty()) sb.append(" | WhatsApp Order CTA: ").append(getWhatsapp());
        if (!getInstagram().isEmpty()) sb.append(" | Instagram: ").append(getInstagram());
        return sb.toString();
    }
}