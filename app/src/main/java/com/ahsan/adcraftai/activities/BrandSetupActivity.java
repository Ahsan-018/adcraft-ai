package com.ahsan.adcraftai.activities;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.ahsan.adcraftai.AdCraftApp;
import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.data.AppLockManager;
import com.ahsan.adcraftai.data.BrandPrefManager;
import com.ahsan.adcraftai.data.DatabaseHelper;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BrandSetupActivity extends AppCompatActivity {

    private BrandPrefManager prefManager;
    private DatabaseHelper dbHelper;
    private boolean isSettingsMode = false;
    private boolean hasUnsavedChanges = false;

    private EditText etBusinessName, etWhatsappNumber, etCityName, etInstagramHandle;
    private TextView tvNameError, tvBrandInitials, tvCategoryCounter, tvSelectedCategoriesSummary;
    private TextView tvAccountName, tvAccountSubtitle, tvReminderTimePicker, tvCurrentThemeSummary;
    private TextView segLangBilingual, segLangUrdu, segLangEnglish;
    private TextView segToneFriendly, segToneProfessional, segToneFunny, segToneUrgent;
    private ImageView ivBrandLogoPreview;
    private ChipGroup chipGroupSelectedCats, chipGroupAudience;
    private LinearLayout bottomStickyBar, rowReminderTime, layoutNotifPermissionHint;
    private MaterialButton btnSaveBrand, btnAccountAction;
    private SwitchCompat switchAppLock, switchBlockScreenshots, switchDailyReminder;

    private List<String> selectedCategories = new ArrayList<>();
    private String selectedLanguage = "Bilingual";
    private String selectedTone = "Friendly";

    private final ActivityResultLauncher<String> galleryPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), (Uri uri) -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {}
                    prefManager.setLogoUri(uri.toString());
                    showBrandLogo(uri);
                    markChanged();
                }
            });

    private final ActivityResultLauncher<Void> cameraPreviewLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    ivBrandLogoPreview.setImageBitmap(bitmap);
                    ivBrandLogoPreview.setVisibility(View.VISIBLE);
                    tvBrandInitials.setVisibility(View.GONE);
                    markChanged();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefManager = new BrandPrefManager(this);
        if (prefManager.isBlockScreenshotsEnabled()) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        }

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_brand_setup);

        dbHelper = new DatabaseHelper(this);
        isSettingsMode = prefManager.isSetupDone();

        bindViews();
        loadSavedValues();
        setupListeners();
        setupBackNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (switchAppLock != null) {
            switchAppLock.setChecked(AppLockManager.isAppLockEnabled(this));
        }
        if (isSettingsMode && layoutNotifPermissionHint != null) {
            boolean enabled = NotificationManagerCompat.from(this).areNotificationsEnabled();
            layoutNotifPermissionHint.setVisibility(enabled ? View.GONE : View.VISIBLE);
        }
    }

    private void bindViews() {
        ImageButton btnBack = findViewById(R.id.btnBackSettings);
        TextView tvHeading = findViewById(R.id.tvSetupHeading);
        LinearLayout layoutSettingsSections = findViewById(R.id.layoutSettingsSections);
        bottomStickyBar = findViewById(R.id.bottomStickyBar);

        etBusinessName = findViewById(R.id.etBusinessName);
        tvNameError = findViewById(R.id.tvNameError);
        tvBrandInitials = findViewById(R.id.tvBrandInitials);
        ivBrandLogoPreview = findViewById(R.id.ivBrandLogoPreview);
        tvCategoryCounter = findViewById(R.id.tvCategoryCounter);
        tvSelectedCategoriesSummary = findViewById(R.id.tvSelectedCategoriesSummary);
        chipGroupSelectedCats = findViewById(R.id.chipGroupSelectedCats);
        chipGroupAudience = findViewById(R.id.chipGroupAudience);

        segLangBilingual = findViewById(R.id.segLangBilingual);
        segLangUrdu = findViewById(R.id.segLangUrdu);
        segLangEnglish = findViewById(R.id.segLangEnglish);

        segToneFriendly = findViewById(R.id.segToneFriendly);
        segToneProfessional = findViewById(R.id.segToneProfessional);
        segToneFunny = findViewById(R.id.segToneFunny);
        segToneUrgent = findViewById(R.id.segToneUrgent);

        etWhatsappNumber = findViewById(R.id.etWhatsappNumber);
        etCityName = findViewById(R.id.etCityName);
        etInstagramHandle = findViewById(R.id.etInstagramHandle);

        tvCurrentThemeSummary = findViewById(R.id.tvCurrentThemeSummary);

        tvAccountName = findViewById(R.id.tvAccountName);
        tvAccountSubtitle = findViewById(R.id.tvAccountSubtitle);
        btnAccountAction = findViewById(R.id.btnAccountAction);

        switchAppLock = findViewById(R.id.switchAppLock);
        switchBlockScreenshots = findViewById(R.id.switchBlockScreenshots);
        switchDailyReminder = findViewById(R.id.switchDailyReminder);
        rowReminderTime = findViewById(R.id.rowReminderTime);
        tvReminderTimePicker = findViewById(R.id.tvReminderTimePicker);
        layoutNotifPermissionHint = findViewById(R.id.layoutNotifPermissionHint);

        btnSaveBrand = findViewById(R.id.btnSaveBrand);

        applySwitchColors(switchAppLock);
        applySwitchColors(switchBlockScreenshots);
        applySwitchColors(switchDailyReminder);

        if (isSettingsMode) {
            btnBack.setVisibility(View.VISIBLE);
            tvHeading.setText("Settings");
            btnSaveBrand.setText("Save Changes");
            bottomStickyBar.setVisibility(View.GONE);
            layoutSettingsSections.setVisibility(View.VISIBLE);
        } else {
            btnBack.setVisibility(View.GONE);
            tvHeading.setText("Setup your brand");
            btnSaveBrand.setText("Continue to Studio");
            bottomStickyBar.setVisibility(View.VISIBLE);
            layoutSettingsSections.setVisibility(View.GONE);
        }
    }

    private void applySwitchColors(SwitchCompat sw) {
        if (sw == null) return;
        sw.setShowText(false);
        sw.setClickable(true);
        sw.setFocusable(true);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        int primary = ContextCompat.getColor(this, R.color.primary);
        sw.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, Color.WHITE}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{primary, Color.parseColor("#CBD5E1")}));
    }

    private void loadSavedValues() {
        String brandName = prefManager.getBrandName();
        etBusinessName.setText(brandName);
        updateInitialsFromName(brandName);

        String logoUri = prefManager.getLogoUri();
        if (!logoUri.isEmpty()) {
            try {
                showBrandLogo(Uri.parse(logoUri));
            } catch (Exception ignored) {}
        }

        selectedCategories = new ArrayList<>(prefManager.getCategories());
        renderSelectedCategoryChips();

        selectedLanguage = prefManager.getDefaultLanguage();
        if ("Roman Urdu".equals(selectedLanguage)) selectedLanguage = "Bilingual";
        updateLanguageSegmentUI(selectedLanguage);

        selectedTone = prefManager.getDefaultTone();
        updateToneGridUI(selectedTone);

        etWhatsappNumber.setText(prefManager.getWhatsapp());
        etCityName.setText(prefManager.getCity());
        etInstagramHandle.setText(prefManager.getInstagram());

        String aud = prefManager.getTargetAudience();
        ((Chip) findViewById(R.id.chipAudStudents)).setChecked(aud.contains("Students"));
        ((Chip) findViewById(R.id.chipAudFamilies)).setChecked(aud.contains("Families"));
        ((Chip) findViewById(R.id.chipAudTech)).setChecked(aud.contains("Tech"));
        ((Chip) findViewById(R.id.chipAudShop)).setChecked(aud.contains("Shop"));

        String[] themeNames = {"Light", "Dark", "System"};
        tvCurrentThemeSummary.setText(themeNames[prefManager.getThemeMode()]);

        updateAccountUI();

        boolean lockEnabled = AppLockManager.isAppLockEnabled(this);
        prefManager.setAppLockEnabled(lockEnabled);
        switchAppLock.setChecked(lockEnabled);
        switchBlockScreenshots.setChecked(prefManager.isBlockScreenshotsEnabled());

        boolean reminderOn = prefManager.isDailyReminderEnabled();
        switchDailyReminder.setChecked(reminderOn);
        rowReminderTime.setVisibility(reminderOn ? View.VISIBLE : View.GONE);
        tvReminderTimePicker.setText(prefManager.getReminderTime());

        hasUnsavedChanges = false;
        if (isSettingsMode) {
            bottomStickyBar.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        findViewById(R.id.btnBackSettings).setOnClickListener(v -> handleExitAttempt());
        findViewById(R.id.layoutLogoPicker).setOnClickListener(v -> showAvatarOptionsSheet());

        // Collapsible "More details"
        View btnMore = findViewById(R.id.btnToggleMoreDetails);
        View bodyMore = findViewById(R.id.layoutMoreDetailsBody);
        ImageView chevMore = findViewById(R.id.ivChevronMoreDetails);
        btnMore.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            boolean open = bodyMore.getVisibility() == View.VISIBLE;
            bodyMore.setVisibility(open ? View.GONE : View.VISIBLE);
            chevMore.animate().rotation(open ? 0f : 90f).setDuration(150).start();
        });

        TextWatcher changeWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s == etBusinessName.getText()) {
                    tvNameError.setVisibility(View.GONE);
                    updateInitialsFromName(s.toString());
                }
                markChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        etBusinessName.addTextChangedListener(changeWatcher);
        etWhatsappNumber.addTextChangedListener(changeWatcher);
        etCityName.addTextChangedListener(changeWatcher);
        etInstagramHandle.addTextChangedListener(changeWatcher);

        findViewById(R.id.btnOpenCategorySheet).setOnClickListener(v -> openCategoryBottomSheet());

        segLangBilingual.setOnClickListener(v -> selectLanguage("Bilingual", v));
        segLangUrdu.setOnClickListener(v -> selectLanguage("Urdu", v));
        segLangEnglish.setOnClickListener(v -> selectLanguage("English", v));

        segToneFriendly.setOnClickListener(v -> selectTone("Friendly", v));
        segToneProfessional.setOnClickListener(v -> selectTone("Professional", v));
        segToneFunny.setOnClickListener(v -> selectTone("Funny", v));
        segToneUrgent.setOnClickListener(v -> selectTone("Urgent", v));

        chipGroupAudience.setOnCheckedStateChangeListener((group, checkedIds) -> markChanged());

        // Appearance -> Dedicated Bottom Sheet
        findViewById(R.id.rowHeaderAppearance).setOnClickListener(v -> showAppearanceBottomSheet());

        findViewById(R.id.btnThemeLight).setOnClickListener(v -> {
            tvCurrentThemeSummary.setText("Light");
            prefManager.setThemeMode(0);
        });
        findViewById(R.id.btnThemeDark).setOnClickListener(v -> {
            tvCurrentThemeSummary.setText("Dark");
            prefManager.setThemeMode(1);
        });
        findViewById(R.id.btnThemeSystem).setOnClickListener(v -> {
            tvCurrentThemeSummary.setText("System");
            prefManager.setThemeMode(2);
        });

        // 2. Privacy & Security (Expandable row)
        View rowPriv = findViewById(R.id.rowHeaderPrivacy);
        View bodyPriv = findViewById(R.id.bodyPrivacy);
        ImageView chevPriv = findViewById(R.id.ivChevronPrivacy);
        rowPriv.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            boolean open = bodyPriv.getVisibility() == View.VISIBLE;
            bodyPriv.setVisibility(open ? View.GONE : View.VISIBLE);
            chevPriv.animate().rotation(open ? 0f : 90f).setDuration(150).start();
        });

        findViewById(R.id.btnPrivacyPolicy).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Privacy & Terms")
                        .setMessage("AdCraft AI stores your brand profile and saved scripts locally on your device.")
                        .setPositiveButton("Close", null)
                        .show());

        // 3. Notifications (Expandable row)
        View rowNotif = findViewById(R.id.rowHeaderNotifications);
        View bodyNotif = findViewById(R.id.bodyNotifications);
        ImageView chevNotif = findViewById(R.id.ivChevronNotifications);
        rowNotif.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            boolean open = bodyNotif.getVisibility() == View.VISIBLE;
            bodyNotif.setVisibility(open ? View.GONE : View.VISIBLE);
            chevNotif.animate().rotation(open ? 0f : 90f).setDuration(150).start();
        });

        // Account Sign in / Sign out
        btnAccountAction.setOnClickListener(v -> {
            if (prefManager.isSignedIn()) {
                new AlertDialog.Builder(this)
                        .setTitle("Sign out?")
                        .setMessage("Your saved drafts will remain on this device.")
                        .setPositiveButton("Sign out", (d, w) -> {
                            prefManager.signOutUser();
                            updateAccountUI();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            } else {
                showSignInBottomSheet();
            }
        });

        // Privacy & Security
        findViewById(R.id.btnDataUsageInfo).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("How your data is used")
                        .setMessage("Your prompts are sent securely to Gemini AI only to generate content. Brand settings and saved drafts stay stored locally on your device.")
                        .setPositiveButton("Got it", null)
                        .show());

        // App Lock Toggle with Device Authentication
        switchAppLock.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);

            if (checked) {
                if (!AppLockManager.isDeviceSecure(this)) {
                    btn.setChecked(false);
                    AppLockManager.showNoScreenLockDialog(this);
                    return;
                }

                // Revert visually until authentication succeeds
                btn.setChecked(false);
                AppLockManager.authenticate(this, new AppLockManager.AuthCallback() {
                    @Override
                    public void onAuthSuccess() {
                        AppLockManager.setAppLockEnabled(BrandSetupActivity.this, true);
                        prefManager.setAppLockEnabled(true);
                        AdCraftApp.markUnlockedNow();
                        btn.setChecked(true);
                        Snackbar.make(btn, "App Lock enabled", Snackbar.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthFailedOrCancelled(String userMessage) {
                        AppLockManager.setAppLockEnabled(BrandSetupActivity.this, false);
                        prefManager.setAppLockEnabled(false);
                        btn.setChecked(false);
                        Snackbar.make(btn, userMessage, Snackbar.LENGTH_SHORT).show();
                    }
                });
            } else {
                // Require authentication before turning OFF App Lock
                btn.setChecked(true);
                AppLockManager.authenticate(this, new AppLockManager.AuthCallback() {
                    @Override
                    public void onAuthSuccess() {
                        AppLockManager.setAppLockEnabled(BrandSetupActivity.this, false);
                        prefManager.setAppLockEnabled(false);
                        btn.setChecked(false);
                        Snackbar.make(btn, "App Lock disabled", Snackbar.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthFailedOrCancelled(String userMessage) {
                        btn.setChecked(true);
                        if (userMessage != null && userMessage.contains("Too many")) {
                            Snackbar.make(btn, userMessage, Snackbar.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });

        // Block Screenshots (Untouched)
        switchBlockScreenshots.setOnCheckedChangeListener((btn, checked) -> {
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            prefManager.setBlockScreenshotsEnabled(checked);
            if (checked) {
                getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        });

        findViewById(R.id.btnClearChatData).setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("Clear chat history?")
                    .setMessage("All strategy messages will be deleted. This can't be undone.")
                    .setPositiveButton("Delete", (d, w) -> {
                        dbHelper.clearChatHistory();
                        Toast.makeText(this, "Chat history cleared", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .create();
            dialog.show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.danger_red));
        });

        findViewById(R.id.btnDeleteAllVaultData).setOnClickListener(v -> {
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("Delete all saved content?")
                    .setMessage("Delete all saved content? This can't be undone.")
                    .setPositiveButton("Delete", (d, w) -> {
                        dbHelper.deleteAllDrafts();
                        Toast.makeText(this, "All saved content deleted", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .create();
            dialog.show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.danger_red));
        });

        // Notifications
        switchDailyReminder.setOnCheckedChangeListener((btn, checked) -> {
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            prefManager.setDailyReminderEnabled(checked);
            rowReminderTime.setVisibility(checked ? View.VISIBLE : View.GONE);
        });

        rowReminderTime.setOnClickListener(v -> {
            TimePickerDialog picker = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                String amPm = hourOfDay >= 12 ? "PM" : "AM";
                int hr12 = hourOfDay % 12 == 0 ? 12 : hourOfDay % 12;
                String formatted = String.format(Locale.getDefault(), "%d:%02d %s", hr12, minute, amPm);
                prefManager.setReminderTime(formatted);
                tvReminderTimePicker.setText(formatted);
            }, 20, 0, false);
            picker.show();
        });

        findViewById(R.id.btnOpenNotifSettings).setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
        });

        // About Rows
        findViewById(R.id.btnRateApp).setOnClickListener(v -> showRateAppBottomSheet());
        findViewById(R.id.btnSendFeedback).setOnClickListener(v -> showFeedbackBottomSheet());
        findViewById(R.id.btnHelpSupport).setOnClickListener(v -> showHelpSupportBottomSheet());
        findViewById(R.id.btnAboutPrivacy).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Privacy & Terms")
                        .setMessage("AdCraft AI stores your brand profile and saved scripts locally on your device. Your data is never sold or shared with advertisers.")
                        .setPositiveButton("Close", null)
                        .show());

        btnSaveBrand.setOnClickListener(v -> saveAndProceed());
    }

    private void showAppearanceBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int padH = (int) dpToPx(20);
        int padV = (int) dpToPx(18);
        box.setPadding(padH, padV, padH, (int) dpToPx(26));
        box.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_card));

        // Drag handle
        View handle = new View(this);
        LinearLayout.LayoutParams hParams = new LinearLayout.LayoutParams((int) dpToPx(36), (int) dpToPx(4));
        hParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        hParams.bottomMargin = (int) dpToPx(16);
        handle.setLayoutParams(hParams);
        handle.setBackgroundColor(ContextCompat.getColor(this, R.color.border_light));
        box.addView(handle);

        TextView title = new TextView(this);
        title.setText("Appearance");
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        title.setPadding(4, 0, 4, (int) dpToPx(12));
        box.addView(title);

        String[] modes = {"Light", "Dark", "System"};
        String[] subtitles = {"Always use light theme", "Easy on eyes at night", "Match your phone settings"};
        int[] icons = {R.drawable.ic_sun_outline, R.drawable.ic_moon_outline, R.drawable.ic_phone_system};
        int current = prefManager.getThemeMode();

        for (int i = 0; i < modes.length; i++) {
            final int modeIdx = i;
            boolean isSelected = (current == i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding((int) dpToPx(12), (int) dpToPx(12), (int) dpToPx(12), (int) dpToPx(12));
            if (isSelected) {
                row.setBackgroundResource(R.drawable.bg_pill_input);
                row.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_light));
            }

            ImageView ivIcon = new ImageView(this);
            ivIcon.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(22), (int) dpToPx(22)));
            ivIcon.setImageResource(icons[i]);
            ivIcon.setImageTintList(ContextCompat.getColorStateList(this, isSelected ? R.color.primary : R.color.text_secondary));
            row.addView(ivIcon);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tParams.setMarginStart((int) dpToPx(14));
            textCol.setLayoutParams(tParams);

            TextView tvMode = new TextView(this);
            tvMode.setText(modes[i]);
            tvMode.setTextSize(15f);
            tvMode.setTypeface(null, isSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            tvMode.setTextColor(ContextCompat.getColor(this, isSelected ? R.color.primary : R.color.text_primary));
            textCol.addView(tvMode);

            TextView tvSub = new TextView(this);
            tvSub.setText(subtitles[i]);
            tvSub.setTextSize(12f);
            tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_hint));
            textCol.addView(tvSub);

            row.addView(textCol);

            if (isSelected) {
                ImageView ivCheck = new ImageView(this);
                ivCheck.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(20), (int) dpToPx(20)));
                ivCheck.setImageResource(R.drawable.ic_check_circle_filled);
                row.addView(ivCheck);
            }

            row.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                tvCurrentThemeSummary.setText(modes[modeIdx]);
                sheet.dismiss();
                prefManager.setThemeMode(modeIdx);
            });

            box.addView(row);
        }
        sheet.setContentView(box);
        sheet.show();
    }

    private void showRateAppBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_rate_app, null);
        sheet.setContentView(view);

        ImageButton[] stars = {
                view.findViewById(R.id.star1),
                view.findViewById(R.id.star2),
                view.findViewById(R.id.star3),
                view.findViewById(R.id.star4),
                view.findViewById(R.id.star5)
        };
        TextView tvLabel = view.findViewById(R.id.tvRatingLabel);
        MaterialButton btnSubmit = view.findViewById(R.id.btnSubmitRating);

        final int[] selectedStars = {0};
        String[] labels = {"", "Poor", "Fair", "Good", "Great!", "Awesome! Love it"};

        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                selectedStars[0] = rating;
                tvLabel.setText(labels[rating] + " (" + rating + "/5)");
                btnSubmit.setEnabled(true);

                for (int j = 0; j < stars.length; j++) {
                    if (j < rating) {
                        stars[j].setImageResource(android.R.drawable.btn_star_big_on);
                        stars[j].setImageTintList(ColorStateList.valueOf(Color.parseColor("#F59E0B")));
                    } else {
                        stars[j].setImageResource(android.R.drawable.btn_star_big_off);
                        stars[j].setImageTintList(ColorStateList.valueOf(Color.parseColor("#94A3B8")));
                    }
                }
            });
        }

        btnSubmit.setOnClickListener(v -> {
            sheet.dismiss();
            Toast.makeText(this, "Thanks for your " + selectedStars[0] + "-star review!", Toast.LENGTH_SHORT).show();
        });

        sheet.show();
    }

    private void showFeedbackBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_feedback, null);
        sheet.setContentView(view);

        EditText etMsg = view.findViewById(R.id.etFeedbackMessage);
        view.findViewById(R.id.btnSendFeedbackSubmit).setOnClickListener(v -> {
            String msg = etMsg.getText().toString().trim();
            if (msg.isEmpty()) {
                etMsg.setError("Please write your feedback");
                return;
            }
            sheet.dismiss();
            Toast.makeText(this, "Feedback sent! Thank you.", Toast.LENGTH_SHORT).show();
        });

        sheet.show();
    }

    private void showHelpSupportBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_help, null);
        sheet.setContentView(view);

        view.findViewById(R.id.btnContactSupportEmail).setOnClickListener(v -> {
            sheet.dismiss();
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@adcraftai.app"));
            email.putExtra(Intent.EXTRA_SUBJECT, "AdCraft AI Support Request");
            startActivity(Intent.createChooser(email, "Email Support"));
        });

        sheet.show();
    }

    private void showAvatarOptionsSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 28, 40, 36);
        box.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_card));

        String[] options = {"Take photo", "Choose from gallery", "Remove"};
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            TextView tv = new TextView(this);
            tv.setText(options[i]);
            tv.setTextSize(15f);
            tv.setPadding(12, 24, 12, 24);
            tv.setTextColor(ContextCompat.getColor(this, idx == 2 ? R.color.danger_red : R.color.text_primary));
            tv.setOnClickListener(v -> {
                sheet.dismiss();
                if (idx == 0) cameraPreviewLauncher.launch(null);
                else if (idx == 1) galleryPickerLauncher.launch("image/*");
                else {
                    prefManager.setLogoUri("");
                    ivBrandLogoPreview.setVisibility(View.GONE);
                    tvBrandInitials.setVisibility(View.VISIBLE);
                    updateInitialsFromName(etBusinessName.getText().toString());
                    markChanged();
                }
            });
            box.addView(tv);
        }
        sheet.setContentView(box);
        sheet.show();
    }

    private void updateInitialsFromName(String name) {
        String trimmed = name == null ? "" : name.trim();
        tvBrandInitials.setText(trimmed.isEmpty() ? "A" : String.valueOf(Character.toUpperCase(trimmed.charAt(0))));
    }

    private void showBrandLogo(Uri uri) {
        ivBrandLogoPreview.setImageURI(uri);
        ivBrandLogoPreview.setVisibility(View.VISIBLE);
        tvBrandInitials.setVisibility(View.GONE);
    }

    private void selectLanguage(String lang, View anchor) {
        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        selectedLanguage = lang;
        updateLanguageSegmentUI(lang);
        markChanged();
    }

    private void updateLanguageSegmentUI(String lang) {
        TextView[] items = {segLangBilingual, segLangUrdu, segLangEnglish};
        String[] labels = {"Bilingual", "Urdu", "English"};
        for (int i = 0; i < items.length; i++) {
            boolean active = labels[i].equals(lang);
            items[i].setBackgroundResource(active ? R.drawable.bg_pill_input : 0);
            if (active) {
                items[i].setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary));
                items[i].setTextColor(Color.WHITE);
            } else {
                items[i].setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            }
        }
    }

    private void selectTone(String tone, View anchor) {
        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        selectedTone = tone;
        updateToneGridUI(tone);
        markChanged();
    }

    private void updateToneGridUI(String tone) {
        TextView[] items = {segToneFriendly, segToneProfessional, segToneFunny, segToneUrgent};
        String[] labels = {"Friendly", "Professional", "Funny", "Urgent"};
        for (int i = 0; i < items.length; i++) {
            boolean active = labels[i].equals(tone);
            items[i].setBackgroundTintList(ContextCompat.getColorStateList(
                    this, active ? R.color.primary_light : R.color.bg_input));
            items[i].setTextColor(ContextCompat.getColor(
                    this, active ? R.color.primary : R.color.text_primary));
        }
    }

    private void showSignInBottomSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_sign_in, null);
        sheet.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tvAuthSheetTitle);
        EditText etEmail = view.findViewById(R.id.etAuthEmail);
        EditText etPass = view.findViewById(R.id.etAuthPassword);
        TextView tvEmailErr = view.findViewById(R.id.tvEmailError);
        TextView tvPassErr = view.findViewById(R.id.tvPassError);
        ImageButton btnEye = view.findViewById(R.id.btnTogglePassVisibility);
        MaterialButton btnSignIn = view.findViewById(R.id.btnEmailSignIn);
        ProgressBar spinner = view.findViewById(R.id.progressAuthLoading);
        TextView tvSwitchMode = view.findViewById(R.id.tvSwitchAuthMode);

        final boolean[] passVisible = {false};
        final boolean[] isSignUp = {false};

        btnEye.setOnClickListener(v -> {
            passVisible[0] = !passVisible[0];
            etPass.setTransformationMethod(passVisible[0]
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            etPass.setSelection(etPass.getText().length());
        });

        tvSwitchMode.setOnClickListener(v -> {
            isSignUp[0] = !isSignUp[0];
            tvTitle.setText(isSignUp[0] ? "Create your account" : "Welcome to AdCraft");
            btnSignIn.setText(isSignUp[0] ? "Create account" : "Sign in");
            tvSwitchMode.setText(isSignUp[0] ? "Already have an account? Sign in" : "New here? Create account");
        });

        view.findViewById(R.id.btnContinueGoogle).setOnClickListener(v -> {
            prefManager.signInUser("Ahsan Mahmood", "ahsan@adcraftai.app");
            updateAccountUI();
            sheet.dismiss();
            Toast.makeText(this, "Signed in with Google", Toast.LENGTH_SHORT).show();
        });

        btnSignIn.setOnClickListener(v -> {
            tvEmailErr.setVisibility(View.GONE);
            tvPassErr.setVisibility(View.GONE);

            String email = etEmail.getText().toString().trim();
            String pass = etPass.getText().toString();

            if (email.isEmpty() || !email.contains("@")) {
                tvEmailErr.setText("Enter a valid email address");
                tvEmailErr.setVisibility(View.VISIBLE);
                return;
            }
            if (pass.length() < 6) {
                tvPassErr.setText("Password must be at least 6 characters");
                tvPassErr.setVisibility(View.VISIBLE);
                return;
            }

            btnSignIn.setText("");
            spinner.setVisibility(View.VISIBLE);
            btnSignIn.postDelayed(() -> {
                spinner.setVisibility(View.GONE);
                String name = email.split("@")[0];
                prefManager.signInUser(name, email);
                updateAccountUI();
                sheet.dismiss();
                Toast.makeText(this, "Signed in", Toast.LENGTH_SHORT).show();
            }, 600);
        });

        view.findViewById(R.id.tvContinueAsGuest).setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    private void updateAccountUI() {
        if (prefManager.isSignedIn()) {
            tvAccountName.setText(prefManager.getUserName());
            tvAccountSubtitle.setText(prefManager.getUserEmail());
            btnAccountAction.setText("Sign out");
        } else {
            tvAccountName.setText("Guest");
            tvAccountSubtitle.setText("Sign in to back up your data");
            btnAccountAction.setText("Sign in");
        }
    }

    private void openCategoryBottomSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_categories, null);
        dialog.setContentView(view);

        EditText etSearch = view.findViewById(R.id.etSearchCategory);
        LinearLayout container = view.findViewById(R.id.containerCategoryItems);
        TextView tvCount = view.findViewById(R.id.tvSelectedCatCount);
        LinearLayout layoutOther = view.findViewById(R.id.layoutCustomOther);
        EditText etCustom = view.findViewById(R.id.etCustomCategory);

        Map<String, List<String>> grouped = new LinkedHashMap<>();
        grouped.put("Electronics & Gadgets", Arrays.asList("Mobile Accessories", "Earbuds & Audio", "Smart Watches", "Chargers & Cables", "Power Banks", "LED & Lighting", "Solar & Backup Power", "Computer Accessories", "Cameras & CCTV", "Home Appliances", "Kitchen Appliances"));
        grouped.put("Hardware & Tools", Arrays.asList("Electrical Supplies", "Hand & Power Tools", "Plumbing", "Paint & Tools", "Building Materials", "Auto Parts"));
        grouped.put("Fashion & Beauty", Arrays.asList("Clothing", "Footwear", "Bags", "Jewelry & Accessories", "Watches", "Cosmetics", "Skincare", "Perfumes"));
        grouped.put("Home & Living", Arrays.asList("Furniture", "Home Decor", "Bedding", "Kitchenware", "Cleaning Supplies"));
        grouped.put("Food & Lifestyle", Arrays.asList("Food & Beverages", "Bakery", "Groceries", "Health & Fitness", "Supplements"));
        grouped.put("Kids & Others", Arrays.asList("Toys", "Stationery", "Books", "Gifts", "Sports Equipment", "Pet Supplies"));
        grouped.put("Services", Arrays.asList("Digital Marketing", "Photography", "Repair Services", "Education / Courses", "Other Services"));

        Runnable renderList = () -> {
            container.removeAllViews();
            tvCount.setText(selectedCategories.size() + "/3 selected");
            String filter = etSearch.getText().toString().trim().toLowerCase();

            for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
                List<String> matching = new ArrayList<>();
                for (String item : entry.getValue()) {
                    if (filter.isEmpty() || item.toLowerCase().contains(filter) || entry.getKey().toLowerCase().contains(filter)) {
                        matching.add(item);
                    }
                }
                if (matching.isEmpty()) continue;

                TextView header = new TextView(this);
                header.setText(entry.getKey().toUpperCase(Locale.getDefault()));
                header.setTextColor(ContextCompat.getColor(this, R.color.text_hint));
                header.setTextSize(11f);
                header.setTypeface(null, android.graphics.Typeface.BOLD);
                header.setLetterSpacing(0.06f);
                header.setPadding(6, (int) dpToPx(16), 6, (int) dpToPx(6));
                container.addView(header);

                for (String cat : matching) {
                    boolean checked = selectedCategories.contains(cat);

                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    LinearLayout.LayoutParams rParams = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    rParams.bottomMargin = (int) dpToPx(6);
                    row.setLayoutParams(rParams);
                    row.setPadding((int) dpToPx(14), (int) dpToPx(12), (int) dpToPx(14), (int) dpToPx(12));
                    row.setBackgroundResource(R.drawable.bg_pill_input);
                    row.setBackgroundTintList(ContextCompat.getColorStateList(
                            this, checked ? R.color.primary_light : R.color.bg_input));

                    TextView tvCat = new TextView(this);
                    tvCat.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    tvCat.setText(cat);
                    tvCat.setTextSize(14f);
                    tvCat.setTypeface(null, checked ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
                    tvCat.setTextColor(ContextCompat.getColor(this, checked ? R.color.primary : R.color.text_primary));
                    row.addView(tvCat);

                    ImageView ivStatus = new ImageView(this);
                    ivStatus.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(20), (int) dpToPx(20)));
                    if (checked) {
                        ivStatus.setImageResource(R.drawable.ic_check_circle_filled);
                    } else {
                        ivStatus.setBackgroundResource(R.drawable.bg_pill_input);
                        ivStatus.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.border_light));
                    }
                    row.addView(ivStatus);

                    row.setOnClickListener(v -> {
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        if (selectedCategories.contains(cat)) {
                            selectedCategories.remove(cat);
                        } else if (selectedCategories.size() < 3) {
                            selectedCategories.add(cat);
                        } else {
                            Toast.makeText(this, "Maximum 3 categories allowed", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        tvCount.setText(selectedCategories.size() + "/3 selected");
                        boolean nowChecked = selectedCategories.contains(cat);
                        row.setBackgroundTintList(ContextCompat.getColorStateList(
                                this, nowChecked ? R.color.primary_light : R.color.bg_input));
                        tvCat.setTypeface(null, nowChecked ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
                        tvCat.setTextColor(ContextCompat.getColor(this, nowChecked ? R.color.primary : R.color.text_primary));

                        if (nowChecked) {
                            ivStatus.setBackground(null);
                            ivStatus.setImageResource(R.drawable.ic_check_circle_filled);
                        } else {
                            ivStatus.setImageDrawable(null);
                            ivStatus.setBackgroundResource(R.drawable.bg_pill_input);
                            ivStatus.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.border_light));
                        }
                        markChanged();
                    });
                    container.addView(row);
                }
            }

            TextView otherRow = new TextView(this);
            otherRow.setText("+  Add custom category");
            otherRow.setTextSize(14f);
            otherRow.setTypeface(null, android.graphics.Typeface.BOLD);
            otherRow.setPadding((int) dpToPx(8), (int) dpToPx(14), (int) dpToPx(8), (int) dpToPx(14));
            otherRow.setTextColor(ContextCompat.getColor(this, R.color.primary));
            otherRow.setOnClickListener(v -> layoutOther.setVisibility(View.VISIBLE));
            container.addView(otherRow);
        };

        renderList.run();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderList.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        view.findViewById(R.id.btnAddCustomCat).setOnClickListener(v -> {
            String custom = etCustom.getText().toString().trim();
            if (!custom.isEmpty()) {
                if (selectedCategories.size() < 3) {
                    selectedCategories.add(custom);
                    etCustom.setText("");
                    layoutOther.setVisibility(View.GONE);
                    renderList.run();
                    markChanged();
                } else {
                    Toast.makeText(this, "Maximum 3 categories", Toast.LENGTH_SHORT).show();
                }
            }
        });

        view.findViewById(R.id.btnConfirmCategories).setOnClickListener(v -> {
            renderSelectedCategoryChips();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void renderSelectedCategoryChips() {
        chipGroupSelectedCats.removeAllViews();
        int count = selectedCategories.size();
        tvCategoryCounter.setText(count + "/3");
        tvCategoryCounter.setTextColor(ContextCompat.getColor(
                this, count >= 3 ? R.color.accent : R.color.text_hint));

        tvSelectedCategoriesSummary.setText("Choose categories");

        for (String cat : selectedCategories) {
            Chip chip = new Chip(this);
            chip.setText(cat);
            chip.setTextSize(13f);
            chip.setChipMinHeight(dpToPx(32));
            chip.setChipBackgroundColorResource(R.color.primary_light);
            chip.setTextColor(ContextCompat.getColor(this, R.color.primary));
            chip.setChipStrokeWidth(0f);
            chip.setCloseIconVisible(true);
            chip.setCloseIconSize(dpToPx(14));
            chip.setCloseIconTintResource(R.color.primary);
            chip.setOnCloseIconClickListener(v -> {
                selectedCategories.remove(cat);
                renderSelectedCategoryChips();
                markChanged();
            });
            chipGroupSelectedCats.addView(chip);
        }
    }

    private float dpToPx(int dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private void markChanged() {
        hasUnsavedChanges = true;
        if (isSettingsMode) {
            bottomStickyBar.setVisibility(View.VISIBLE);
        }
    }

    private void saveAndProceed() {
        String name = etBusinessName.getText().toString().trim();
        if (name.isEmpty()) {
            tvNameError.setVisibility(View.VISIBLE);
            etBusinessName.requestFocus();
            return;
        }

        prefManager.setBrandName(name);
        if (!selectedCategories.isEmpty()) {
            prefManager.setCategories(selectedCategories);
        }
        prefManager.setDefaultLanguage(selectedLanguage);
        prefManager.setDefaultTone(selectedTone);

        prefManager.setWhatsapp(etWhatsappNumber.getText().toString());
        prefManager.setCity(etCityName.getText().toString());
        prefManager.setInstagram(etInstagramHandle.getText().toString());

        List<String> audList = new ArrayList<>();
        if (((Chip) findViewById(R.id.chipAudStudents)).isChecked()) audList.add("Students");
        if (((Chip) findViewById(R.id.chipAudFamilies)).isChecked()) audList.add("Families");
        if (((Chip) findViewById(R.id.chipAudTech)).isChecked()) audList.add("Tech lovers");
        if (((Chip) findViewById(R.id.chipAudShop)).isChecked()) audList.add("Shop owners");
        prefManager.setTargetAudience(android.text.TextUtils.join(", ", audList));

        prefManager.setSetupDone(true);
        hasUnsavedChanges = false;

        if (isSettingsMode) {
            bottomStickyBar.setVisibility(View.GONE);
            Toast.makeText(this, "Brand updated", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleExitAttempt();
            }
        });
    }

    private void handleExitAttempt() {
        if (isSettingsMode && hasUnsavedChanges) {
            new AlertDialog.Builder(this)
                    .setTitle("Discard changes?")
                    .setMessage("You have unsaved changes. Leave without saving?")
                    .setPositiveButton("Discard", (d, w) -> finish())
                    .setNegativeButton("Keep editing", null)
                    .show();
        } else {
            finish();
        }
    }
}
//package com.ahsan.adcraftai.activities;
//
//import android.app.TimePickerDialog;
//import android.content.Intent;
//import android.content.res.ColorStateList;
//import android.graphics.Color;
//import android.net.Uri;
//import android.os.Bundle;
//import android.provider.Settings;
//import android.text.Editable;
//import android.text.TextWatcher;
//import android.text.method.HideReturnsTransformationMethod;
//import android.text.method.PasswordTransformationMethod;
//import android.view.HapticFeedbackConstants;
//import android.view.LayoutInflater;
//import android.view.View;
//import android.view.WindowManager;
//import android.widget.EditText;
//import android.widget.ImageButton;
//import android.widget.ImageView;
//import android.widget.LinearLayout;
//import android.widget.ProgressBar;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.activity.OnBackPressedCallback;
//import androidx.activity.result.ActivityResultLauncher;
//import androidx.activity.result.contract.ActivityResultContracts;
//import androidx.appcompat.app.AlertDialog;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.appcompat.widget.SwitchCompat;
//import androidx.core.app.NotificationManagerCompat;
//import androidx.core.content.ContextCompat;
//
//import com.ahsan.adcraftai.R;
//import com.ahsan.adcraftai.data.BrandPrefManager;
//import com.ahsan.adcraftai.data.DatabaseHelper;
//import com.google.android.material.bottomsheet.BottomSheetDialog;
//import com.google.android.material.button.MaterialButton;
//import com.google.android.material.chip.Chip;
//import com.google.android.material.chip.ChipGroup;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.LinkedHashMap;
//import java.util.List;
//import java.util.Locale;
//import java.util.Map;
//
//public class BrandSetupActivity extends AppCompatActivity {
//
//    private BrandPrefManager prefManager;
//    private DatabaseHelper dbHelper;
//    private boolean isSettingsMode = false;
//    private boolean hasUnsavedChanges = false;
//
//    private EditText etBusinessName, etWhatsappNumber, etCityName, etInstagramHandle;
//    private TextView tvNameError, tvBrandInitials, tvCategoryCounter, tvSelectedCategoriesSummary;
//    private TextView tvAccountName, tvAccountSubtitle, tvReminderTimePicker, tvCurrentThemeSummary;
//    private TextView segLangBilingual, segLangUrdu, segLangEnglish;
//    private TextView segToneFriendly, segToneProfessional, segToneFunny, segToneUrgent;
//    private ImageView ivBrandLogoPreview;
//    private ChipGroup chipGroupSelectedCats, chipGroupAudience;
//    private LinearLayout bottomStickyBar, rowReminderTime, layoutNotifPermissionHint;
//    private MaterialButton btnSaveBrand, btnAccountAction;
//    private SwitchCompat switchAppLock, switchBlockScreenshots, switchDailyReminder;
//
//    private List<String> selectedCategories = new ArrayList<>();
//    private String selectedLanguage = "Bilingual";
//    private String selectedTone = "Friendly";
//
//    private final ActivityResultLauncher<String> galleryPickerLauncher =
//            registerForActivityResult(new ActivityResultContracts.GetContent(), (Uri uri) -> {
//                if (uri != null) {
//                    try {
//                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
//                    } catch (Exception ignored) {}
//                    prefManager.setLogoUri(uri.toString());
//                    showBrandLogo(uri);
//                    markChanged();
//                }
//            });
//
//    private final ActivityResultLauncher<Void> cameraPreviewLauncher =
//            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
//                if (bitmap != null) {
//                    ivBrandLogoPreview.setImageBitmap(bitmap);
//                    ivBrandLogoPreview.setVisibility(View.VISIBLE);
//                    tvBrandInitials.setVisibility(View.GONE);
//                    markChanged();
//                }
//            });
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        prefManager = new BrandPrefManager(this);
//        if (prefManager.isBlockScreenshotsEnabled()) {
//            getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
//        }
//
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_brand_setup);
//
//        dbHelper = new DatabaseHelper(this);
//        isSettingsMode = prefManager.isSetupDone();
//
//        bindViews();
//        loadSavedValues();
//        setupListeners();
//        setupBackNavigation();
//    }
//
//    @Override
//    protected void onResume() {
//        super.onResume();
//        if (isSettingsMode && layoutNotifPermissionHint != null) {
//            boolean enabled = NotificationManagerCompat.from(this).areNotificationsEnabled();
//            layoutNotifPermissionHint.setVisibility(enabled ? View.GONE : View.VISIBLE);
//        }
//    }
//
//    private void bindViews() {
//        ImageButton btnBack = findViewById(R.id.btnBackSettings);
//        TextView tvHeading = findViewById(R.id.tvSetupHeading);
//        LinearLayout layoutSettingsSections = findViewById(R.id.layoutSettingsSections);
//        bottomStickyBar = findViewById(R.id.bottomStickyBar);
//
//        etBusinessName = findViewById(R.id.etBusinessName);
//        tvNameError = findViewById(R.id.tvNameError);
//        tvBrandInitials = findViewById(R.id.tvBrandInitials);
//        ivBrandLogoPreview = findViewById(R.id.ivBrandLogoPreview);
//        tvCategoryCounter = findViewById(R.id.tvCategoryCounter);
//        tvSelectedCategoriesSummary = findViewById(R.id.tvSelectedCategoriesSummary);
//        chipGroupSelectedCats = findViewById(R.id.chipGroupSelectedCats);
//        chipGroupAudience = findViewById(R.id.chipGroupAudience);
//
//        segLangBilingual = findViewById(R.id.segLangBilingual);
//        segLangUrdu = findViewById(R.id.segLangUrdu);
//        segLangEnglish = findViewById(R.id.segLangEnglish);
//
//        segToneFriendly = findViewById(R.id.segToneFriendly);
//        segToneProfessional = findViewById(R.id.segToneProfessional);
//        segToneFunny = findViewById(R.id.segToneFunny);
//        segToneUrgent = findViewById(R.id.segToneUrgent);
//
//        etWhatsappNumber = findViewById(R.id.etWhatsappNumber);
//        etCityName = findViewById(R.id.etCityName);
//        etInstagramHandle = findViewById(R.id.etInstagramHandle);
//
//        tvCurrentThemeSummary = findViewById(R.id.tvCurrentThemeSummary);
//
//        tvAccountName = findViewById(R.id.tvAccountName);
//        tvAccountSubtitle = findViewById(R.id.tvAccountSubtitle);
//        btnAccountAction = findViewById(R.id.btnAccountAction);
//
//        switchAppLock = findViewById(R.id.switchAppLock);
//        switchBlockScreenshots = findViewById(R.id.switchBlockScreenshots);
//        switchDailyReminder = findViewById(R.id.switchDailyReminder);
//        rowReminderTime = findViewById(R.id.rowReminderTime);
//        tvReminderTimePicker = findViewById(R.id.tvReminderTimePicker);
//        layoutNotifPermissionHint = findViewById(R.id.layoutNotifPermissionHint);
//
//        btnSaveBrand = findViewById(R.id.btnSaveBrand);
//
//        applySwitchColors(switchAppLock);
//        applySwitchColors(switchBlockScreenshots);
//        applySwitchColors(switchDailyReminder);
//
//        if (isSettingsMode) {
//            btnBack.setVisibility(View.VISIBLE);
//            tvHeading.setText("Settings");
//            btnSaveBrand.setText("Save Changes");
//            bottomStickyBar.setVisibility(View.GONE);
//            layoutSettingsSections.setVisibility(View.VISIBLE);
//        } else {
//            btnBack.setVisibility(View.GONE);
//            tvHeading.setText("Setup your brand");
//            btnSaveBrand.setText("Continue to Studio");
//            bottomStickyBar.setVisibility(View.VISIBLE);
//            layoutSettingsSections.setVisibility(View.GONE);
//        }
//    }
//
//    private void applySwitchColors(SwitchCompat sw) {
//        if (sw == null) return;
//        sw.setShowText(false);
//        sw.setClickable(true);
//        sw.setFocusable(true);
//        int[][] states = new int[][]{
//                new int[]{android.R.attr.state_checked},
//                new int[]{-android.R.attr.state_checked}
//        };
//        int primary = ContextCompat.getColor(this, R.color.primary);
//        sw.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, Color.WHITE}));
//        sw.setTrackTintList(new ColorStateList(states, new int[]{primary, Color.parseColor("#CBD5E1")}));
//    }
//
//    private void loadSavedValues() {
//        String brandName = prefManager.getBrandName();
//        etBusinessName.setText(brandName);
//        updateInitialsFromName(brandName);
//
//        String logoUri = prefManager.getLogoUri();
//        if (!logoUri.isEmpty()) {
//            try {
//                showBrandLogo(Uri.parse(logoUri));
//            } catch (Exception ignored) {}
//        }
//
//        selectedCategories = new ArrayList<>(prefManager.getCategories());
//        renderSelectedCategoryChips();
//
//        selectedLanguage = prefManager.getDefaultLanguage();
//        if ("Roman Urdu".equals(selectedLanguage)) selectedLanguage = "Bilingual";
//        updateLanguageSegmentUI(selectedLanguage);
//
//        selectedTone = prefManager.getDefaultTone();
//        updateToneGridUI(selectedTone);
//
//        etWhatsappNumber.setText(prefManager.getWhatsapp());
//        etCityName.setText(prefManager.getCity());
//        etInstagramHandle.setText(prefManager.getInstagram());
//
//        String aud = prefManager.getTargetAudience();
//        ((Chip) findViewById(R.id.chipAudStudents)).setChecked(aud.contains("Students"));
//        ((Chip) findViewById(R.id.chipAudFamilies)).setChecked(aud.contains("Families"));
//        ((Chip) findViewById(R.id.chipAudTech)).setChecked(aud.contains("Tech"));
//        ((Chip) findViewById(R.id.chipAudShop)).setChecked(aud.contains("Shop"));
//
//        String[] themeNames = {"Light", "Dark", "System"};
//        tvCurrentThemeSummary.setText(themeNames[prefManager.getThemeMode()]);
//
//        updateAccountUI();
//
//        switchAppLock.setChecked(prefManager.isAppLockEnabled());
//        switchBlockScreenshots.setChecked(prefManager.isBlockScreenshotsEnabled());
//
//        boolean reminderOn = prefManager.isDailyReminderEnabled();
//        switchDailyReminder.setChecked(reminderOn);
//        rowReminderTime.setVisibility(reminderOn ? View.VISIBLE : View.GONE);
//        tvReminderTimePicker.setText(prefManager.getReminderTime());
//
//        hasUnsavedChanges = false;
//        if (isSettingsMode) {
//            bottomStickyBar.setVisibility(View.GONE);
//        }
//    }
//
//    private void setupListeners() {
//        findViewById(R.id.btnBackSettings).setOnClickListener(v -> handleExitAttempt());
//        findViewById(R.id.layoutLogoPicker).setOnClickListener(v -> showAvatarOptionsSheet());
//
//        // Collapsible "More details"
//        View btnMore = findViewById(R.id.btnToggleMoreDetails);
//        View bodyMore = findViewById(R.id.layoutMoreDetailsBody);
//        ImageView chevMore = findViewById(R.id.ivChevronMoreDetails);
//        btnMore.setOnClickListener(v -> {
//            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            boolean open = bodyMore.getVisibility() == View.VISIBLE;
//            bodyMore.setVisibility(open ? View.GONE : View.VISIBLE);
//            chevMore.animate().rotation(open ? 0f : 90f).setDuration(150).start();
//        });
//
//        TextWatcher changeWatcher = new TextWatcher() {
//            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
//            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
//                if (s == etBusinessName.getText()) {
//                    tvNameError.setVisibility(View.GONE);
//                    updateInitialsFromName(s.toString());
//                }
//                markChanged();
//            }
//            @Override public void afterTextChanged(Editable s) {}
//        };
//        etBusinessName.addTextChangedListener(changeWatcher);
//        etWhatsappNumber.addTextChangedListener(changeWatcher);
//        etCityName.addTextChangedListener(changeWatcher);
//        etInstagramHandle.addTextChangedListener(changeWatcher);
//
//        findViewById(R.id.btnOpenCategorySheet).setOnClickListener(v -> openCategoryBottomSheet());
//
//        segLangBilingual.setOnClickListener(v -> selectLanguage("Bilingual", v));
//        segLangUrdu.setOnClickListener(v -> selectLanguage("Urdu", v));
//        segLangEnglish.setOnClickListener(v -> selectLanguage("English", v));
//
//        segToneFriendly.setOnClickListener(v -> selectTone("Friendly", v));
//        segToneProfessional.setOnClickListener(v -> selectTone("Professional", v));
//        segToneFunny.setOnClickListener(v -> selectTone("Funny", v));
//        segToneUrgent.setOnClickListener(v -> selectTone("Urgent", v));
//
//        chipGroupAudience.setOnCheckedStateChangeListener((group, checkedIds) -> markChanged());
//
//        // Appearance -> Dedicated Bottom Sheet
//        findViewById(R.id.rowHeaderAppearance).setOnClickListener(v -> showAppearanceBottomSheet());
//        // 1. Appearance (Expandable row with Light/Dark/System icon buttons)
//        View rowApp = findViewById(R.id.rowHeaderAppearance);
//        View bodyApp = findViewById(R.id.bodyAppearance);
//        ImageView chevApp = findViewById(R.id.ivChevronAppearance);
//        rowApp.setOnClickListener(v -> {
//            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            boolean open = bodyApp.getVisibility() == View.VISIBLE;
//            bodyApp.setVisibility(open ? View.GONE : View.VISIBLE);
//            chevApp.animate().rotation(open ? 0f : 90f).setDuration(150).start();
//        });
//
//        findViewById(R.id.btnThemeLight).setOnClickListener(v -> {
//            tvCurrentThemeSummary.setText("Light");
//            prefManager.setThemeMode(0);
//        });
//        findViewById(R.id.btnThemeDark).setOnClickListener(v -> {
//            tvCurrentThemeSummary.setText("Dark");
//            prefManager.setThemeMode(1);
//        });
//        findViewById(R.id.btnThemeSystem).setOnClickListener(v -> {
//            tvCurrentThemeSummary.setText("System");
//            prefManager.setThemeMode(2);
//        });
//
//        // 2. Privacy & Security (Expandable row)
//        View rowPriv = findViewById(R.id.rowHeaderPrivacy);
//        View bodyPriv = findViewById(R.id.bodyPrivacy);
//        ImageView chevPriv = findViewById(R.id.ivChevronPrivacy);
//        rowPriv.setOnClickListener(v -> {
//            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            boolean open = bodyPriv.getVisibility() == View.VISIBLE;
//            bodyPriv.setVisibility(open ? View.GONE : View.VISIBLE);
//            chevPriv.animate().rotation(open ? 0f : 90f).setDuration(150).start();
//        });
//
//        findViewById(R.id.btnPrivacyPolicy).setOnClickListener(v ->
//                new AlertDialog.Builder(this)
//                        .setTitle("Privacy & Terms")
//                        .setMessage("AdCraft AI stores your brand profile and saved scripts locally on your device.")
//                        .setPositiveButton("Close", null)
//                        .show());
//
//        // 3. Notifications (Expandable row)
//        View rowNotif = findViewById(R.id.rowHeaderNotifications);
//        View bodyNotif = findViewById(R.id.bodyNotifications);
//        ImageView chevNotif = findViewById(R.id.ivChevronNotifications);
//        rowNotif.setOnClickListener(v -> {
//            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            boolean open = bodyNotif.getVisibility() == View.VISIBLE;
//            bodyNotif.setVisibility(open ? View.GONE : View.VISIBLE);
//            chevNotif.animate().rotation(open ? 0f : 90f).setDuration(150).start();
//        });
//
//        // Account Sign in / Sign out
//        btnAccountAction.setOnClickListener(v -> {
//            if (prefManager.isSignedIn()) {
//                new AlertDialog.Builder(this)
//                        .setTitle("Sign out?")
//                        .setMessage("Your saved drafts will remain on this device.")
//                        .setPositiveButton("Sign out", (d, w) -> {
//                            prefManager.signOutUser();
//                            updateAccountUI();
//                        })
//                        .setNegativeButton("Cancel", null)
//                        .show();
//            } else {
//                showSignInBottomSheet();
//            }
//        });
//
//        // Privacy & Security
//        findViewById(R.id.btnDataUsageInfo).setOnClickListener(v ->
//                new AlertDialog.Builder(this)
//                        .setTitle("How your data is used")
//                        .setMessage("Your prompts are sent securely to Gemini AI only to generate content. Brand settings and saved drafts stay stored locally on your device.")
//                        .setPositiveButton("Got it", null)
//                        .show());
//
//        switchAppLock.setOnCheckedChangeListener((btn, checked) -> {
//            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            prefManager.setAppLockEnabled(checked);
//        });
//
//        switchBlockScreenshots.setOnCheckedChangeListener((btn, checked) -> {
//            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            prefManager.setBlockScreenshotsEnabled(checked);
//            if (checked) {
//                getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
//            } else {
//                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
//            }
//        });
//
//        findViewById(R.id.btnClearChatData).setOnClickListener(v -> {
//            AlertDialog dialog = new AlertDialog.Builder(this)
//                    .setTitle("Clear chat history?")
//                    .setMessage("All strategy messages will be deleted. This can't be undone.")
//                    .setPositiveButton("Delete", (d, w) -> {
//                        dbHelper.clearChatHistory();
//                        Toast.makeText(this, "Chat history cleared", Toast.LENGTH_SHORT).show();
//                    })
//                    .setNegativeButton("Cancel", null)
//                    .create();
//            dialog.show();
//            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.danger_red));
//        });
//
//        findViewById(R.id.btnDeleteAllVaultData).setOnClickListener(v -> {
//            AlertDialog dialog = new AlertDialog.Builder(this)
//                    .setTitle("Delete all saved content?")
//                    .setMessage("Delete all saved content? This can't be undone.")
//                    .setPositiveButton("Delete", (d, w) -> {
//                        dbHelper.deleteAllDrafts();
//                        Toast.makeText(this, "All saved content deleted", Toast.LENGTH_SHORT).show();
//                    })
//                    .setNegativeButton("Cancel", null)
//                    .create();
//            dialog.show();
//            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ContextCompat.getColor(this, R.color.danger_red));
//        });
//
//        // Notifications
//        switchDailyReminder.setOnCheckedChangeListener((btn, checked) -> {
//            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//            prefManager.setDailyReminderEnabled(checked);
//            rowReminderTime.setVisibility(checked ? View.VISIBLE : View.GONE);
//        });
//
//        rowReminderTime.setOnClickListener(v -> {
//            TimePickerDialog picker = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
//                String amPm = hourOfDay >= 12 ? "PM" : "AM";
//                int hr12 = hourOfDay % 12 == 0 ? 12 : hourOfDay % 12;
//                String formatted = String.format(Locale.getDefault(), "%d:%02d %s", hr12, minute, amPm);
//                prefManager.setReminderTime(formatted);
//                tvReminderTimePicker.setText(formatted);
//            }, 20, 0, false);
//            picker.show();
//        });
//
//        findViewById(R.id.btnOpenNotifSettings).setOnClickListener(v -> {
//            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
//                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
//            startActivity(intent);
//        });
//
//        // About Rows
//        findViewById(R.id.btnRateApp).setOnClickListener(v -> showRateAppBottomSheet());
//        findViewById(R.id.btnSendFeedback).setOnClickListener(v -> showFeedbackBottomSheet());
//        findViewById(R.id.btnHelpSupport).setOnClickListener(v -> showHelpSupportBottomSheet());
//        findViewById(R.id.btnAboutPrivacy).setOnClickListener(v ->
//                new AlertDialog.Builder(this)
//                        .setTitle("Privacy & Terms")
//                        .setMessage("AdCraft AI stores your brand profile and saved scripts locally on your device. Your data is never sold or shared with advertisers.")
//                        .setPositiveButton("Close", null)
//                        .show());
//
//        btnSaveBrand.setOnClickListener(v -> saveAndProceed());
//    }
//
//    private void showAppearanceBottomSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        LinearLayout box = new LinearLayout(this);
//        box.setOrientation(LinearLayout.VERTICAL);
//        int padH = (int) dpToPx(20);
//        int padV = (int) dpToPx(18);
//        box.setPadding(padH, padV, padH, (int) dpToPx(26));
//        box.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_card));
//
//        // Drag handle
//        View handle = new View(this);
//        LinearLayout.LayoutParams hParams = new LinearLayout.LayoutParams((int) dpToPx(36), (int) dpToPx(4));
//        hParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
//        hParams.bottomMargin = (int) dpToPx(16);
//        handle.setLayoutParams(hParams);
//        handle.setBackgroundColor(ContextCompat.getColor(this, R.color.border_light));
//        box.addView(handle);
//
//        TextView title = new TextView(this);
//        title.setText("Appearance");
//        title.setTextSize(17f);
//        title.setTypeface(null, android.graphics.Typeface.BOLD);
//        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
//        title.setPadding(4, 0, 4, (int) dpToPx(12));
//        box.addView(title);
//
//        String[] modes = {"Light", "Dark", "System"};
//        String[] subtitles = {"Always use light theme", "Easy on eyes at night", "Match your phone settings"};
//        int[] icons = {R.drawable.ic_sun_outline, R.drawable.ic_moon_outline, R.drawable.ic_phone_system};
//        int current = prefManager.getThemeMode();
//
//        for (int i = 0; i < modes.length; i++) {
//            final int modeIdx = i;
//            boolean isSelected = (current == i);
//
//            LinearLayout row = new LinearLayout(this);
//            row.setOrientation(LinearLayout.HORIZONTAL);
//            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
//            row.setPadding((int) dpToPx(12), (int) dpToPx(12), (int) dpToPx(12), (int) dpToPx(12));
//            if (isSelected) {
//                row.setBackgroundResource(R.drawable.bg_pill_input);
//                row.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_light));
//            }
//
//            ImageView ivIcon = new ImageView(this);
//            ivIcon.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(22), (int) dpToPx(22)));
//            ivIcon.setImageResource(icons[i]);
//            ivIcon.setImageTintList(ContextCompat.getColorStateList(this, isSelected ? R.color.primary : R.color.text_secondary));
//            row.addView(ivIcon);
//
//            LinearLayout textCol = new LinearLayout(this);
//            textCol.setOrientation(LinearLayout.VERTICAL);
//            LinearLayout.LayoutParams tParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
//            tParams.setMarginStart((int) dpToPx(14));
//            textCol.setLayoutParams(tParams);
//
//            TextView tvMode = new TextView(this);
//            tvMode.setText(modes[i]);
//            tvMode.setTextSize(15f);
//            tvMode.setTypeface(null, isSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
//            tvMode.setTextColor(ContextCompat.getColor(this, isSelected ? R.color.primary : R.color.text_primary));
//            textCol.addView(tvMode);
//
//            TextView tvSub = new TextView(this);
//            tvSub.setText(subtitles[i]);
//            tvSub.setTextSize(12f);
//            tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_hint));
//            textCol.addView(tvSub);
//
//            row.addView(textCol);
//
//            if (isSelected) {
//                ImageView ivCheck = new ImageView(this);
//                ivCheck.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(20), (int) dpToPx(20)));
//                ivCheck.setImageResource(R.drawable.ic_check_circle_filled);
//                row.addView(ivCheck);
//            }
//
//            row.setOnClickListener(v -> {
//                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//                tvCurrentThemeSummary.setText(modes[modeIdx]);
//                sheet.dismiss();
//                prefManager.setThemeMode(modeIdx);
//            });
//
//            box.addView(row);
//        }
//        sheet.setContentView(box);
//        sheet.show();
//    }
//
//    private void showRateAppBottomSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_rate_app, null);
//        sheet.setContentView(view);
//
//        ImageButton[] stars = {
//                view.findViewById(R.id.star1),
//                view.findViewById(R.id.star2),
//                view.findViewById(R.id.star3),
//                view.findViewById(R.id.star4),
//                view.findViewById(R.id.star5)
//        };
//        TextView tvLabel = view.findViewById(R.id.tvRatingLabel);
//        MaterialButton btnSubmit = view.findViewById(R.id.btnSubmitRating);
//
//        final int[] selectedStars = {0};
//        String[] labels = {"", "Poor", "Fair", "Good", "Great!", "Awesome! Love it"};
//
//        for (int i = 0; i < stars.length; i++) {
//            final int rating = i + 1;
//            stars[i].setOnClickListener(v -> {
//                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//                selectedStars[0] = rating;
//                tvLabel.setText(labels[rating] + " (" + rating + "/5)");
//                btnSubmit.setEnabled(true);
//
//                for (int j = 0; j < stars.length; j++) {
//                    if (j < rating) {
//                        stars[j].setImageResource(android.R.drawable.btn_star_big_on);
//                        stars[j].setImageTintList(ColorStateList.valueOf(Color.parseColor("#F59E0B")));
//                    } else {
//                        stars[j].setImageResource(android.R.drawable.btn_star_big_off);
//                        stars[j].setImageTintList(ColorStateList.valueOf(Color.parseColor("#94A3B8")));
//                    }
//                }
//            });
//        }
//
//        btnSubmit.setOnClickListener(v -> {
//            sheet.dismiss();
//            Toast.makeText(this, "Thanks for your " + selectedStars[0] + "-star review!", Toast.LENGTH_SHORT).show();
//        });
//
//        sheet.show();
//    }
//
//    private void showFeedbackBottomSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_feedback, null);
//        sheet.setContentView(view);
//
//        EditText etMsg = view.findViewById(R.id.etFeedbackMessage);
//        view.findViewById(R.id.btnSendFeedbackSubmit).setOnClickListener(v -> {
//            String msg = etMsg.getText().toString().trim();
//            if (msg.isEmpty()) {
//                etMsg.setError("Please write your feedback");
//                return;
//            }
//            sheet.dismiss();
//            Toast.makeText(this, "Feedback sent! Thank you.", Toast.LENGTH_SHORT).show();
//        });
//
//        sheet.show();
//    }
//
//    private void showHelpSupportBottomSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_help, null);
//        sheet.setContentView(view);
//
//        view.findViewById(R.id.btnContactSupportEmail).setOnClickListener(v -> {
//            sheet.dismiss();
//            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@adcraftai.app"));
//            email.putExtra(Intent.EXTRA_SUBJECT, "AdCraft AI Support Request");
//            startActivity(Intent.createChooser(email, "Email Support"));
//        });
//
//        sheet.show();
//    }
//
//    private void showAvatarOptionsSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        LinearLayout box = new LinearLayout(this);
//        box.setOrientation(LinearLayout.VERTICAL);
//        box.setPadding(40, 28, 40, 36);
//        box.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_card));
//
//        String[] options = {"Take photo", "Choose from gallery", "Remove"};
//        for (int i = 0; i < options.length; i++) {
//            final int idx = i;
//            TextView tv = new TextView(this);
//            tv.setText(options[i]);
//            tv.setTextSize(15f);
//            tv.setPadding(12, 24, 12, 24);
//            tv.setTextColor(ContextCompat.getColor(this, idx == 2 ? R.color.danger_red : R.color.text_primary));
//            tv.setOnClickListener(v -> {
//                sheet.dismiss();
//                if (idx == 0) cameraPreviewLauncher.launch(null);
//                else if (idx == 1) galleryPickerLauncher.launch("image/*");
//                else {
//                    prefManager.setLogoUri("");
//                    ivBrandLogoPreview.setVisibility(View.GONE);
//                    tvBrandInitials.setVisibility(View.VISIBLE);
//                    updateInitialsFromName(etBusinessName.getText().toString());
//                    markChanged();
//                }
//            });
//            box.addView(tv);
//        }
//        sheet.setContentView(box);
//        sheet.show();
//    }
//
//    private void updateInitialsFromName(String name) {
//        String trimmed = name == null ? "" : name.trim();
//        tvBrandInitials.setText(trimmed.isEmpty() ? "A" : String.valueOf(Character.toUpperCase(trimmed.charAt(0))));
//    }
//
//    private void showBrandLogo(Uri uri) {
//        ivBrandLogoPreview.setImageURI(uri);
//        ivBrandLogoPreview.setVisibility(View.VISIBLE);
//        tvBrandInitials.setVisibility(View.GONE);
//    }
//
//    private void selectLanguage(String lang, View anchor) {
//        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//        selectedLanguage = lang;
//        updateLanguageSegmentUI(lang);
//        markChanged();
//    }
//
//    private void updateLanguageSegmentUI(String lang) {
//        TextView[] items = {segLangBilingual, segLangUrdu, segLangEnglish};
//        String[] labels = {"Bilingual", "Urdu", "English"};
//        for (int i = 0; i < items.length; i++) {
//            boolean active = labels[i].equals(lang);
//            items[i].setBackgroundResource(active ? R.drawable.bg_pill_input : 0);
//            if (active) {
//                items[i].setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary));
//                items[i].setTextColor(Color.WHITE);
//            } else {
//                items[i].setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
//            }
//        }
//    }
//
//    private void selectTone(String tone, View anchor) {
//        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//        selectedTone = tone;
//        updateToneGridUI(tone);
//        markChanged();
//    }
//
//    private void updateToneGridUI(String tone) {
//        TextView[] items = {segToneFriendly, segToneProfessional, segToneFunny, segToneUrgent};
//        String[] labels = {"Friendly", "Professional", "Funny", "Urgent"};
//        for (int i = 0; i < items.length; i++) {
//            boolean active = labels[i].equals(tone);
//            items[i].setBackgroundTintList(ContextCompat.getColorStateList(
//                    this, active ? R.color.primary_light : R.color.bg_input));
//            items[i].setTextColor(ContextCompat.getColor(
//                    this, active ? R.color.primary : R.color.text_primary));
//        }
//    }
//
//    private void showSignInBottomSheet() {
//        BottomSheetDialog sheet = new BottomSheetDialog(this);
//        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_sign_in, null);
//        sheet.setContentView(view);
//
//        TextView tvTitle = view.findViewById(R.id.tvAuthSheetTitle);
//        EditText etEmail = view.findViewById(R.id.etAuthEmail);
//        EditText etPass = view.findViewById(R.id.etAuthPassword);
//        TextView tvEmailErr = view.findViewById(R.id.tvEmailError);
//        TextView tvPassErr = view.findViewById(R.id.tvPassError);
//        ImageButton btnEye = view.findViewById(R.id.btnTogglePassVisibility);
//        MaterialButton btnSignIn = view.findViewById(R.id.btnEmailSignIn);
//        ProgressBar spinner = view.findViewById(R.id.progressAuthLoading);
//        TextView tvSwitchMode = view.findViewById(R.id.tvSwitchAuthMode);
//
//        final boolean[] passVisible = {false};
//        final boolean[] isSignUp = {false};
//
//        btnEye.setOnClickListener(v -> {
//            passVisible[0] = !passVisible[0];
//            etPass.setTransformationMethod(passVisible[0]
//                    ? HideReturnsTransformationMethod.getInstance()
//                    : PasswordTransformationMethod.getInstance());
//            etPass.setSelection(etPass.getText().length());
//        });
//
//        tvSwitchMode.setOnClickListener(v -> {
//            isSignUp[0] = !isSignUp[0];
//            tvTitle.setText(isSignUp[0] ? "Create your account" : "Welcome to AdCraft");
//            btnSignIn.setText(isSignUp[0] ? "Create account" : "Sign in");
//            tvSwitchMode.setText(isSignUp[0] ? "Already have an account? Sign in" : "New here? Create account");
//        });
//
//        view.findViewById(R.id.btnContinueGoogle).setOnClickListener(v -> {
//            prefManager.signInUser("Ahsan Mahmood", "ahsan@adcraftai.app");
//            updateAccountUI();
//            sheet.dismiss();
//            Toast.makeText(this, "Signed in with Google", Toast.LENGTH_SHORT).show();
//        });
//
//        btnSignIn.setOnClickListener(v -> {
//            tvEmailErr.setVisibility(View.GONE);
//            tvPassErr.setVisibility(View.GONE);
//
//            String email = etEmail.getText().toString().trim();
//            String pass = etPass.getText().toString();
//
//            if (email.isEmpty() || !email.contains("@")) {
//                tvEmailErr.setText("Enter a valid email address");
//                tvEmailErr.setVisibility(View.VISIBLE);
//                return;
//            }
//            if (pass.length() < 6) {
//                tvPassErr.setText("Password must be at least 6 characters");
//                tvPassErr.setVisibility(View.VISIBLE);
//                return;
//            }
//
//            btnSignIn.setText("");
//            spinner.setVisibility(View.VISIBLE);
//            btnSignIn.postDelayed(() -> {
//                spinner.setVisibility(View.GONE);
//                String name = email.split("@")[0];
//                prefManager.signInUser(name, email);
//                updateAccountUI();
//                sheet.dismiss();
//                Toast.makeText(this, "Signed in", Toast.LENGTH_SHORT).show();
//            }, 600);
//        });
//
//        view.findViewById(R.id.tvContinueAsGuest).setOnClickListener(v -> sheet.dismiss());
//        sheet.show();
//    }
//
//    private void updateAccountUI() {
//        if (prefManager.isSignedIn()) {
//            tvAccountName.setText(prefManager.getUserName());
//            tvAccountSubtitle.setText(prefManager.getUserEmail());
//            btnAccountAction.setText("Sign out");
//        } else {
//            tvAccountName.setText("Guest");
//            tvAccountSubtitle.setText("Sign in to back up your data");
//            btnAccountAction.setText("Sign in");
//        }
//    }
//
//    private void openCategoryBottomSheet() {
//        BottomSheetDialog dialog = new BottomSheetDialog(this);
//        View view = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_categories, null);
//        dialog.setContentView(view);
//
//        EditText etSearch = view.findViewById(R.id.etSearchCategory);
//        LinearLayout container = view.findViewById(R.id.containerCategoryItems);
//        TextView tvCount = view.findViewById(R.id.tvSelectedCatCount);
//        LinearLayout layoutOther = view.findViewById(R.id.layoutCustomOther);
//        EditText etCustom = view.findViewById(R.id.etCustomCategory);
//
//        Map<String, List<String>> grouped = new LinkedHashMap<>();
//        grouped.put("Electronics & Gadgets", Arrays.asList("Mobile Accessories", "Earbuds & Audio", "Smart Watches", "Chargers & Cables", "Power Banks", "LED & Lighting", "Solar & Backup Power", "Computer Accessories", "Cameras & CCTV", "Home Appliances", "Kitchen Appliances"));
//        grouped.put("Hardware & Tools", Arrays.asList("Electrical Supplies", "Hand & Power Tools", "Plumbing", "Paint & Tools", "Building Materials", "Auto Parts"));
//        grouped.put("Fashion & Beauty", Arrays.asList("Clothing", "Footwear", "Bags", "Jewelry & Accessories", "Watches", "Cosmetics", "Skincare", "Perfumes"));
//        grouped.put("Home & Living", Arrays.asList("Furniture", "Home Decor", "Bedding", "Kitchenware", "Cleaning Supplies"));
//        grouped.put("Food & Lifestyle", Arrays.asList("Food & Beverages", "Bakery", "Groceries", "Health & Fitness", "Supplements"));
//        grouped.put("Kids & Others", Arrays.asList("Toys", "Stationery", "Books", "Gifts", "Sports Equipment", "Pet Supplies"));
//        grouped.put("Services", Arrays.asList("Digital Marketing", "Photography", "Repair Services", "Education / Courses", "Other Services"));
//
//        Runnable renderList = () -> {
//            container.removeAllViews();
//            tvCount.setText(selectedCategories.size() + "/3 selected");
//            String filter = etSearch.getText().toString().trim().toLowerCase();
//
//            for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
//                List<String> matching = new ArrayList<>();
//                for (String item : entry.getValue()) {
//                    if (filter.isEmpty() || item.toLowerCase().contains(filter) || entry.getKey().toLowerCase().contains(filter)) {
//                        matching.add(item);
//                    }
//                }
//                if (matching.isEmpty()) continue;
//
//                TextView header = new TextView(this);
//                header.setText(entry.getKey().toUpperCase(Locale.getDefault()));
//                header.setTextColor(ContextCompat.getColor(this, R.color.text_hint));
//                header.setTextSize(11f);
//                header.setTypeface(null, android.graphics.Typeface.BOLD);
//                header.setLetterSpacing(0.06f);
//                header.setPadding(6, (int) dpToPx(16), 6, (int) dpToPx(6));
//                container.addView(header);
//
//                for (String cat : matching) {
//                    boolean checked = selectedCategories.contains(cat);
//
//                    LinearLayout row = new LinearLayout(this);
//                    row.setOrientation(LinearLayout.HORIZONTAL);
//                    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
//                    LinearLayout.LayoutParams rParams = new LinearLayout.LayoutParams(
//                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
//                    rParams.bottomMargin = (int) dpToPx(6);
//                    row.setLayoutParams(rParams);
//                    row.setPadding((int) dpToPx(14), (int) dpToPx(12), (int) dpToPx(14), (int) dpToPx(12));
//                    row.setBackgroundResource(R.drawable.bg_pill_input);
//                    row.setBackgroundTintList(ContextCompat.getColorStateList(
//                            this, checked ? R.color.primary_light : R.color.bg_input));
//
//                    TextView tvCat = new TextView(this);
//                    tvCat.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
//                    tvCat.setText(cat);
//                    tvCat.setTextSize(14f);
//                    tvCat.setTypeface(null, checked ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
//                    tvCat.setTextColor(ContextCompat.getColor(this, checked ? R.color.primary : R.color.text_primary));
//                    row.addView(tvCat);
//
//                    ImageView ivStatus = new ImageView(this);
//                    ivStatus.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(20), (int) dpToPx(20)));
//                    if (checked) {
//                        ivStatus.setImageResource(R.drawable.ic_check_circle_filled);
//                    } else {
//                        ivStatus.setBackgroundResource(R.drawable.bg_pill_input);
//                        ivStatus.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.border_light));
//                    }
//                    row.addView(ivStatus);
//
//                    row.setOnClickListener(v -> {
//                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
//                        if (selectedCategories.contains(cat)) {
//                            selectedCategories.remove(cat);
//                        } else if (selectedCategories.size() < 3) {
//                            selectedCategories.add(cat);
//                        } else {
//                            Toast.makeText(this, "Maximum 3 categories allowed", Toast.LENGTH_SHORT).show();
//                            return;
//                        }
//                        tvCount.setText(selectedCategories.size() + "/3 selected");
//                        boolean nowChecked = selectedCategories.contains(cat);
//                        row.setBackgroundTintList(ContextCompat.getColorStateList(
//                                this, nowChecked ? R.color.primary_light : R.color.bg_input));
//                        tvCat.setTypeface(null, nowChecked ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
//                        tvCat.setTextColor(ContextCompat.getColor(this, nowChecked ? R.color.primary : R.color.text_primary));
//
//                        if (nowChecked) {
//                            ivStatus.setBackground(null);
//                            ivStatus.setImageResource(R.drawable.ic_check_circle_filled);
//                        } else {
//                            ivStatus.setImageDrawable(null);
//                            ivStatus.setBackgroundResource(R.drawable.bg_pill_input);
//                            ivStatus.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.border_light));
//                        }
//                        markChanged();
//                    });
//                    container.addView(row);
//                }
//            }
//
//            TextView otherRow = new TextView(this);
//            otherRow.setText("+  Add custom category");
//            otherRow.setTextSize(14f);
//            otherRow.setTypeface(null, android.graphics.Typeface.BOLD);
//            otherRow.setPadding((int) dpToPx(8), (int) dpToPx(14), (int) dpToPx(8), (int) dpToPx(14));
//            otherRow.setTextColor(ContextCompat.getColor(this, R.color.primary));
//            otherRow.setOnClickListener(v -> layoutOther.setVisibility(View.VISIBLE));
//            container.addView(otherRow);
//        };
//
//        renderList.run();
//
//        etSearch.addTextChangedListener(new TextWatcher() {
//            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
//            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderList.run(); }
//            @Override public void afterTextChanged(Editable s) {}
//        });
//
//        view.findViewById(R.id.btnAddCustomCat).setOnClickListener(v -> {
//            String custom = etCustom.getText().toString().trim();
//            if (!custom.isEmpty()) {
//                if (selectedCategories.size() < 3) {
//                    selectedCategories.add(custom);
//                    etCustom.setText("");
//                    layoutOther.setVisibility(View.GONE);
//                    renderList.run();
//                    markChanged();
//                } else {
//                    Toast.makeText(this, "Maximum 3 categories", Toast.LENGTH_SHORT).show();
//                }
//            }
//        });
//
//        view.findViewById(R.id.btnConfirmCategories).setOnClickListener(v -> {
//            renderSelectedCategoryChips();
//            dialog.dismiss();
//        });
//
//        dialog.show();
//    }
//
//    private void renderSelectedCategoryChips() {
//        chipGroupSelectedCats.removeAllViews();
//        int count = selectedCategories.size();
//        tvCategoryCounter.setText(count + "/3");
//        tvCategoryCounter.setTextColor(ContextCompat.getColor(
//                this, count >= 3 ? R.color.accent : R.color.text_hint));
//
//        tvSelectedCategoriesSummary.setText("Choose categories");
//
//        for (String cat : selectedCategories) {
//            Chip chip = new Chip(this);
//            chip.setText(cat);
//            chip.setTextSize(13f);
//            chip.setChipMinHeight(dpToPx(32));
//            chip.setChipBackgroundColorResource(R.color.primary_light);
//            chip.setTextColor(ContextCompat.getColor(this, R.color.primary));
//            chip.setChipStrokeWidth(0f);
//            chip.setCloseIconVisible(true);
//            chip.setCloseIconSize(dpToPx(14));
//            chip.setCloseIconTintResource(R.color.primary);
//            chip.setOnCloseIconClickListener(v -> {
//                selectedCategories.remove(cat);
//                renderSelectedCategoryChips();
//                markChanged();
//            });
//            chipGroupSelectedCats.addView(chip);
//        }
//    }
//
//    private float dpToPx(int dp) {
//        return dp * getResources().getDisplayMetrics().density;
//    }
//
//    private void markChanged() {
//        hasUnsavedChanges = true;
//        if (isSettingsMode) {
//            bottomStickyBar.setVisibility(View.VISIBLE);
//        }
//    }
//
//    private void saveAndProceed() {
//        String name = etBusinessName.getText().toString().trim();
//        if (name.isEmpty()) {
//            tvNameError.setVisibility(View.VISIBLE);
//            etBusinessName.requestFocus();
//            return;
//        }
//
//        prefManager.setBrandName(name);
//        if (!selectedCategories.isEmpty()) {
//            prefManager.setCategories(selectedCategories);
//        }
//        prefManager.setDefaultLanguage(selectedLanguage);
//        prefManager.setDefaultTone(selectedTone);
//
//        prefManager.setWhatsapp(etWhatsappNumber.getText().toString());
//        prefManager.setCity(etCityName.getText().toString());
//        prefManager.setInstagram(etInstagramHandle.getText().toString());
//
//        List<String> audList = new ArrayList<>();
//        if (((Chip) findViewById(R.id.chipAudStudents)).isChecked()) audList.add("Students");
//        if (((Chip) findViewById(R.id.chipAudFamilies)).isChecked()) audList.add("Families");
//        if (((Chip) findViewById(R.id.chipAudTech)).isChecked()) audList.add("Tech lovers");
//        if (((Chip) findViewById(R.id.chipAudShop)).isChecked()) audList.add("Shop owners");
//        prefManager.setTargetAudience(android.text.TextUtils.join(", ", audList));
//
//        prefManager.setSetupDone(true);
//        hasUnsavedChanges = false;
//
//        if (isSettingsMode) {
//            bottomStickyBar.setVisibility(View.GONE);
//            Toast.makeText(this, "Brand updated", Toast.LENGTH_SHORT).show();
//            finish();
//        } else {
//            startActivity(new Intent(this, MainActivity.class));
//            finish();
//        }
//    }
//
//    private void setupBackNavigation() {
//        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
//            @Override
//            public void handleOnBackPressed() {
//                handleExitAttempt();
//            }
//        });
//    }
//
//    private void handleExitAttempt() {
//        if (isSettingsMode && hasUnsavedChanges) {
//            new AlertDialog.Builder(this)
//                    .setTitle("Discard changes?")
//                    .setMessage("You have unsaved changes. Leave without saving?")
//                    .setPositiveButton("Discard", (d, w) -> finish())
//                    .setNegativeButton("Keep editing", null)
//                    .show();
//        } else {
//            finish();
//        }
//    }
//}