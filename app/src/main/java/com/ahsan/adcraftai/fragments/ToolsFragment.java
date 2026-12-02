package com.ahsan.adcraftai.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.activities.MainActivity;
import com.ahsan.adcraftai.data.BrandPrefManager;
import com.ahsan.adcraftai.data.DatabaseHelper;
import com.ahsan.adcraftai.data.GeminiApiClient;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.List;

public class ToolsFragment extends Fragment {

    private BrandPrefManager prefManager;
    private DatabaseHelper dbHelper;
    private GeminiApiClient apiClient;
    private SharedPreferences studioCache;

    private NestedScrollView scrollView;
    private LinearLayout tabReel, tabCaption, tabWhatsapp;
    private ImageView ivTabReel, ivTabCaption, ivTabWhatsapp;
    private TextView tvTabReel, tvTabCaption, tvTabWhatsapp;
    private LinearLayout layoutFormContainer;

    private EditText etProduct, etHighlights;
    private ImageButton btnClearProduct, btnAttachImage, btnRemoveAttachedImage;
    private LinearLayout layoutAttachedPreview;
    private ImageView ivAttachedThumb;
    private LinearLayout rowHighlightTags;
    private TextView tvHighlightsCounter;

    private TextView tvSelectedTone, tvSelectedLanguage;
    private LinearLayout layoutReelDuration;
    private TextView segDur15, segDur30, segDur60;

    private MaterialButton btnGenerate;
    private ProgressBar progressGenerate;

    private TextView tvTodaysIdeaText;
    private LinearLayout layoutRecentSection, containerRecentItems;

    private String currentTab = "Reel";
    private String selectedTone = "Friendly";
    private String selectedLanguage = "Bilingual";
    private String selectedDuration = "30s";
    private String attachedPhotoNote = "";
    private boolean isGenerating = false;
    private int ideaIndex = 0;

    private final List<String[]> dailyIdeas = Arrays.asList(
            new String[]{"LED Emergency Light", "Loadshedding demo reel for LED Emergency Light", "30 LEDs, up to 4 hours backup, Rs. 1,450, Free delivery in Rawalpindi"},
            new String[]{"Wireless Earbuds", "Unboxing & bass test reel for Wireless Earbuds", "24h battery backup, gaming mode, special weekend offer"},
            new String[]{"20,000mAh Power Bank", "Fast charging comparison for Power Bank", "22.5W fast charge, dual USB output, limited stock"},
            new String[]{"Smart RGB Strip Light", "Room makeover before/after with RGB Light", "Remote + mobile app control, easy peel & stick, Rs. 1,200"}
    );

    private final ActivityResultLauncher<String> productImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    attachedPhotoNote = " (Product photo attached for visual showcase)";
                    ivAttachedThumb.setImageURI(uri);
                    layoutAttachedPreview.setVisibility(View.VISIBLE);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tools, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefManager = new BrandPrefManager(requireContext());
        dbHelper = new DatabaseHelper(requireContext());
        apiClient = new GeminiApiClient();
        studioCache = requireContext().getSharedPreferences("studio_draft_cache", Context.MODE_PRIVATE);

        bindViews(view);
        loadDefaultsFromSettings();
        restoreUnsavedDraft();
        checkIncomingTransfer();
        setupSleekHighlightTags();
        setupListeners(view);
        updateTabUI(false);
        updateDurationUI();
        updateGenerateButtonState();
        renderRecentItems();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDefaultsFromSettings();
    }

    private void bindViews(View v) {
        scrollView = v.findViewById(R.id.studioScrollView);
        tabReel = v.findViewById(R.id.tabReel);
        tabCaption = v.findViewById(R.id.tabCaption);
        tabWhatsapp = v.findViewById(R.id.tabWhatsapp);
        ivTabReel = v.findViewById(R.id.ivTabReel);
        ivTabCaption = v.findViewById(R.id.ivTabCaption);
        ivTabWhatsapp = v.findViewById(R.id.ivTabWhatsapp);
        tvTabReel = v.findViewById(R.id.tvTabReel);
        tvTabCaption = v.findViewById(R.id.tvTabCaption);
        tvTabWhatsapp = v.findViewById(R.id.tvTabWhatsapp);
        layoutFormContainer = v.findViewById(R.id.layoutFormContainer);

        etProduct = v.findViewById(R.id.etProductInput);
        btnClearProduct = v.findViewById(R.id.btnClearProduct);
        btnAttachImage = v.findViewById(R.id.btnAttachProductImage);
        layoutAttachedPreview = v.findViewById(R.id.layoutAttachedImagePreview);
        ivAttachedThumb = v.findViewById(R.id.ivAttachedThumb);
        btnRemoveAttachedImage = v.findViewById(R.id.btnRemoveAttachedImage);

        etHighlights = v.findViewById(R.id.etHighlightsInput);
        tvHighlightsCounter = v.findViewById(R.id.tvHighlightsCounter);
        rowHighlightTags = v.findViewById(R.id.rowHighlightTags);

        tvSelectedTone = v.findViewById(R.id.tvSelectedTone);
        tvSelectedLanguage = v.findViewById(R.id.tvSelectedLanguage);
        layoutReelDuration = v.findViewById(R.id.layoutReelDuration);
        segDur15 = v.findViewById(R.id.segDur15);
        segDur30 = v.findViewById(R.id.segDur30);
        segDur60 = v.findViewById(R.id.segDur60);

        btnGenerate = v.findViewById(R.id.btnGenerateStudio);
        progressGenerate = v.findViewById(R.id.progressGenerate);

        tvTodaysIdeaText = v.findViewById(R.id.tvTodaysIdeaText);
        layoutRecentSection = v.findViewById(R.id.layoutRecentSection);
        containerRecentItems = v.findViewById(R.id.containerRecentItems);
    }

    private void loadDefaultsFromSettings() {
        selectedTone = prefManager.getDefaultTone();
        selectedLanguage = prefManager.getDefaultLanguage();
        if ("Roman Urdu".equals(selectedLanguage)) selectedLanguage = "Bilingual";

        tvSelectedTone.setText(selectedTone);
        tvSelectedLanguage.setText(selectedLanguage);
    }

    private void restoreUnsavedDraft() {
        String savedProd = studioCache.getString("draft_product", "");
        String savedHigh = studioCache.getString("draft_highlights", "");
        if (!savedProd.isEmpty()) etProduct.setText(savedProd);
        if (!savedHigh.isEmpty()) etHighlights.setText(savedHigh);
        btnClearProduct.setVisibility(savedProd.isEmpty() ? View.GONE : View.VISIBLE);
        tvHighlightsCounter.setText(savedHigh.length() + "/200");
    }

    private void checkIncomingTransfer() {
        SharedPreferences transferPrefs = requireContext().getSharedPreferences("studio_transfer", Context.MODE_PRIVATE);
        String transferredProduct = transferPrefs.getString("pending_product", "");
        String transferredHighlights = transferPrefs.getString("pending_highlights", "");
        if (!transferredProduct.isEmpty() || !transferredHighlights.isEmpty()) {
            if (!transferredProduct.isEmpty()) etProduct.setText(transferredProduct);
            if (!transferredHighlights.isEmpty()) etHighlights.setText(transferredHighlights);
            transferPrefs.edit().clear().apply();
        }
    }

    // Sleek, minimal pill tags without '+' symbols
    private void setupSleekHighlightTags() {
        rowHighlightTags.removeAllViews();
        String[][] tags = {
                {"Price", "Price: Rs. "},
                {"Offer", "Special Offer: "},
                {"Free Delivery", "Free home delivery, "},
                {"Limited Stock", "Limited stock available"}
        };

        for (String[] t : tags) {
            TextView pill = new TextView(requireContext());
            pill.setText(t[0]);
            pill.setTextSize(12f);
            pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            pill.setGravity(Gravity.CENTER);
            pill.setPadding((int) dpToPx(12), (int) dpToPx(5), (int) dpToPx(12), (int) dpToPx(5));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(ContextCompat.getColor(requireContext(), R.color.bg_input));
            bg.setCornerRadius(dpToPx(20));
            bg.setStroke((int) dpToPx(1), ContextCompat.getColor(requireContext(), R.color.border_light));
            pill.setBackground(bg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) dpToPx(7));
            pill.setLayoutParams(lp);

            pill.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                insertTextAtCursor(etHighlights, t[1]);
            });
            rowHighlightTags.addView(pill);
        }
    }

    private void insertTextAtCursor(EditText editText, String textToInsert) {
        int start = Math.max(editText.getSelectionStart(), 0);
        int end = Math.max(editText.getSelectionEnd(), 0);
        Editable editable = editText.getText();
        String prefix = (start > 0 && editable.charAt(start - 1) != ' ' && editable.charAt(start - 1) != '\n') ? " " : "";
        String finalStr = prefix + textToInsert;
        if (editable.length() + finalStr.length() <= 200) {
            editable.replace(Math.min(start, end), Math.max(start, end), finalStr);
        }
    }

    private void setupListeners(View root) {
        tabReel.setOnClickListener(v -> switchTab("Reel", v));
        tabCaption.setOnClickListener(v -> switchTab("Caption", v));
        tabWhatsapp.setOnClickListener(v -> switchTab("WhatsApp", v));

        etProduct.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String txt = s.toString();
                btnClearProduct.setVisibility(txt.trim().isEmpty() ? View.GONE : View.VISIBLE);
                studioCache.edit().putString("draft_product", txt).apply();
                updateGenerateButtonState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnClearProduct.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            etProduct.setText("");
        });

        btnAttachImage.setOnClickListener(v -> productImageLauncher.launch("image/*"));
        btnRemoveAttachedImage.setOnClickListener(v -> {
            attachedPhotoNote = "";
            layoutAttachedPreview.setVisibility(View.GONE);
        });

        etHighlights.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String txt = s.toString();
                tvHighlightsCounter.setText(txt.length() + "/200");
                studioCache.edit().putString("draft_highlights", txt).apply();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Professional Rounded Selection Menu for Tone (No tick/radio circles)
        root.findViewById(R.id.btnSelectTone).setOnClickListener(v -> {
            String[][] toneOptions = {
                    {"Friendly", "Warm, helpful & conversational"},
                    {"Professional", "Clear, trustworthy & polished"},
                    {"Funny", "Lighthearted, witty & engaging"},
                    {"Urgent", "Action-driven for flash offers"}
            };
            showRoundedSelectorSheet("Select Tone", toneOptions, selectedTone, chosen -> {
                selectedTone = chosen;
                tvSelectedTone.setText(selectedTone);
            });
        });

        // Professional Rounded Selection Menu for Language (No tick/radio circles)
        root.findViewById(R.id.btnSelectLanguage).setOnClickListener(v -> {
            String[][] langOptions = {
                    {"Bilingual", "Natural Roman Urdu + English terms"},
                    {"Urdu", "Pure Urdu script (اردو)"},
                    {"English", "Clean, clear English"}
            };
            showRoundedSelectorSheet("Select Language", langOptions, selectedLanguage, chosen -> {
                selectedLanguage = chosen;
                tvSelectedLanguage.setText(selectedLanguage);
            });
        });

        segDur15.setOnClickListener(v -> selectDuration("15s", v));
        segDur30.setOnClickListener(v -> selectDuration("30s", v));
        segDur60.setOnClickListener(v -> selectDuration("60s", v));

        root.findViewById(R.id.cardTodaysIdea).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            String[] idea = dailyIdeas.get(ideaIndex);
            etProduct.setText(idea[0]);
            etHighlights.setText(idea[2]);
            scrollView.smoothScrollTo(0, 0);
            Toast.makeText(requireContext(), "Idea applied", Toast.LENGTH_SHORT).show();
        });

        root.findViewById(R.id.btnRefreshIdea).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            ideaIndex = (ideaIndex + 1) % dailyIdeas.size();
            tvTodaysIdeaText.setText(dailyIdeas.get(ideaIndex)[1]);
        });

        btnGenerate.setOnClickListener(v -> {
            if (isGenerating) return;
            String prod = etProduct.getText().toString().trim();
            if (prod.isEmpty()) return;
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            startGeneration(prod, etHighlights.getText().toString().trim());
        });
    }

    private interface OnOptionPicked {
        void onPick(String value);
    }

    // Clean, professional rounded selection sheet without circular tick icons
    private void showRoundedSelectorSheet(String title, String[][] options, String currentVal, OnOptionPicked callback) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_card));
        root.setPadding((int) dpToPx(20), (int) dpToPx(12), (int) dpToPx(20), (int) dpToPx(24));

        View handle = new View(requireContext());
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams((int) dpToPx(36), (int) dpToPx(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = (int) dpToPx(14);
        handle.setLayoutParams(handleLp);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(ContextCompat.getColor(requireContext(), R.color.border_light));
        handleBg.setCornerRadius(dpToPx(2));
        handle.setBackground(handleBg);
        root.addView(handle);

        TextView tvHeader = new TextView(requireContext());
        tvHeader.setText(title);
        tvHeader.setTextSize(17f);
        tvHeader.setTypeface(null, Typeface.BOLD);
        tvHeader.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headLp.bottomMargin = (int) dpToPx(14);
        tvHeader.setLayoutParams(headLp);
        root.addView(tvHeader);

        for (String[] opt : options) {
            boolean isSelected = opt[0].equalsIgnoreCase(currentVal);

            LinearLayout itemBox = new LinearLayout(requireContext());
            itemBox.setOrientation(LinearLayout.VERTICAL);
            itemBox.setPadding((int) dpToPx(16), (int) dpToPx(12), (int) dpToPx(16), (int) dpToPx(12));
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            itemLp.bottomMargin = (int) dpToPx(10);
            itemBox.setLayoutParams(itemLp);

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setCornerRadius(dpToPx(14));
            if (isSelected) {
                cardBg.setColor(ContextCompat.getColor(requireContext(), R.color.primary_light));
                cardBg.setStroke((int) dpToPx(1), ContextCompat.getColor(requireContext(), R.color.primary));
            } else {
                cardBg.setColor(ContextCompat.getColor(requireContext(), R.color.bg_input));
                cardBg.setStroke((int) dpToPx(1), ContextCompat.getColor(requireContext(), R.color.border_light));
            }
            itemBox.setBackground(cardBg);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(opt[0]);
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(ContextCompat.getColor(requireContext(),
                    isSelected ? R.color.primary : R.color.text_primary));
            itemBox.addView(tvTitle);

            TextView tvSub = new TextView(requireContext());
            tvSub.setText(opt[1]);
            tvSub.setTextSize(12.5f);
            tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = (int) dpToPx(2);
            tvSub.setLayoutParams(subLp);
            itemBox.addView(tvSub);

            itemBox.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                callback.onPick(opt[0]);
                dialog.dismiss();
            });

            root.addView(itemBox);
        }

        dialog.setContentView(root);
        dialog.show();
    }

    private void switchTab(String target, View anchor) {
        if (currentTab.equals(target)) return;
        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        currentTab = target;
        updateTabUI(true);
    }

    private void updateTabUI(boolean animate) {
        LinearLayout[] tabs = {tabReel, tabCaption, tabWhatsapp};
        ImageView[] icons = {ivTabReel, ivTabCaption, ivTabWhatsapp};
        TextView[] labels = {tvTabReel, tvTabCaption, tvTabWhatsapp};
        String[] names = {"Reel", "Caption", "WhatsApp"};

        for (int i = 0; i < 3; i++) {
            boolean active = names[i].equals(currentTab);
            tabs[i].setBackgroundResource(active ? R.drawable.bg_pill_input : 0);
            if (active) {
                tabs[i].setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary));
                icons[i].setImageTintList(ColorStateList.valueOf(Color.WHITE));
                labels[i].setTextColor(Color.WHITE);
            } else {
                icons[i].setImageTintList(ContextCompat.getColorStateList(requireContext(), R.color.text_secondary));
                labels[i].setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            }
        }

        if (animate) {
            layoutFormContainer.setAlpha(0.65f);
            layoutFormContainer.animate().alpha(1f).setDuration(180).start();
        }

        if ("Reel".equals(currentTab)) {
            layoutReelDuration.setVisibility(View.VISIBLE);
            layoutReelDuration.setAlpha(0f);
            layoutReelDuration.animate().alpha(1f).setDuration(180).start();
        } else {
            layoutReelDuration.setVisibility(View.GONE);
        }

        updateGenerateButtonState();
    }

    private void selectDuration(String dur, View anchor) {
        anchor.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        selectedDuration = dur;
        updateDurationUI();
    }

    private void updateDurationUI() {
        TextView[] segs = {segDur15, segDur30, segDur60};
        String[] durs = {"15s", "30s", "60s"};
        for (int i = 0; i < 3; i++) {
            boolean active = durs[i].equals(selectedDuration);
            segs[i].setBackgroundResource(active ? R.drawable.bg_pill_input : 0);
            if (active) {
                segs[i].setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary));
                segs[i].setTextColor(Color.WHITE);
            } else {
                segs[i].setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            }
        }
    }

    private void updateGenerateButtonState() {
        if (isGenerating) return;
        boolean hasProduct = !etProduct.getText().toString().trim().isEmpty();
        btnGenerate.setEnabled(hasProduct);

        String label;
        if ("Reel".equals(currentTab)) label = "Generate Reel Script";
        else if ("Caption".equals(currentTab)) label = "Generate Caption";
        else label = "Generate Message";

        btnGenerate.setText(label);
        btnGenerate.setBackgroundTintList(ContextCompat.getColorStateList(
                requireContext(), hasProduct ? R.color.primary : R.color.border_light));
        btnGenerate.setTextColor(hasProduct ? Color.WHITE : ContextCompat.getColor(requireContext(), R.color.text_hint));
        btnGenerate.setIconTint(ColorStateList.valueOf(hasProduct ? Color.WHITE : ContextCompat.getColor(requireContext(), R.color.text_hint)));
    }

    private void startGeneration(String product, String highlights) {
        isGenerating = true;
        btnGenerate.setEnabled(false);
        btnGenerate.setIcon(null);
        btnGenerate.setText("Generating…");
        progressGenerate.setVisibility(View.VISIBLE);

        String brand = prefManager.getBrandName().isEmpty() ? "Friends Electro Mart" : prefManager.getBrandName();
        String langRule = "Urdu".equals(selectedLanguage)
                ? "Write strictly in Urdu script."
                : ("Bilingual".equals(selectedLanguage)
                   ? "Write in natural Pakistani Roman Urdu mixed with English product terms."
                   : "Write strictly in clear, engaging English.");

        String taskType = "Reel".equals(currentTab)
                ? "a " + selectedDuration + " Instagram/TikTok Reel script"
                : ("Caption".equals(currentTab) ? "an engaging social media ad caption with hashtags" : "a friendly WhatsApp sales pitch message");

        String prompt = "You are a marketing copywriter for " + brand + ". " +
                "Tone: " + selectedTone + ". " + langRule + "\n" +
                "Create " + taskType + " for Product: " + product + attachedPhotoNote +
                (highlights.isEmpty() ? "" : "\nHighlights: " + highlights) + "\n\n" +
                "Format the output strictly into these 3 labeled sections without markdown asterisks:\n" +
                "HOOK:\n[opening line]\n\n" +
                "BODY:\n[main points / demo]\n\n" +
                "CTA:\n[call to action]";

        apiClient.generateContent(requireContext(), prompt, new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String responseText) {
                if (!isAdded()) return;
                finishLoadingState();
                saveRecentItem(product, highlights, currentTab);
                studioCache.edit().remove("draft_product").remove("draft_highlights").apply();
                renderRecentItems();

                String[] parsed = parseResultSections(responseText);
                showResultBottomSheet(product, parsed[0], parsed[1], parsed[2]);
            }

            @Override
            public void onError(String errorMessage) {
                if (!isAdded()) return;
                finishLoadingState();
                Snackbar.make(btnGenerate, "Could not generate right now. Check internet & retry.", Snackbar.LENGTH_LONG)
                        .setAction("Retry", v -> startGeneration(product, highlights))
                        .show();
            }
        });
    }

    private void finishLoadingState() {
        isGenerating = false;
        progressGenerate.setVisibility(View.GONE);
        btnGenerate.setIconResource(R.drawable.ic_sparkle_white);
        updateGenerateButtonState();
    }

    private String[] parseResultSections(String raw) {
        String clean = raw.replace("**", "").trim();
        String hook = "", body = "", cta = "";

        int idxHook = clean.toUpperCase().indexOf("HOOK:");
        int idxBody = clean.toUpperCase().indexOf("BODY:");
        int idxCta = clean.toUpperCase().indexOf("CTA:");

        if (idxHook != -1 && idxBody != -1 && idxCta != -1 && idxHook < idxBody && idxBody < idxCta) {
            hook = clean.substring(idxHook + 5, idxBody).trim();
            body = clean.substring(idxBody + 5, idxCta).trim();
            cta = clean.substring(idxCta + 4).trim();
        } else {
            String[] lines = clean.split("\n\n");
            hook = lines.length > 0 ? lines[0].trim() : clean;
            body = lines.length > 1 ? lines[1].trim() : clean;
            cta = lines.length > 2 ? lines[2].trim() : "DM or WhatsApp us today to order!";
        }
        return new String[]{hook, body, cta};
    }

    private void showResultBottomSheet(String product, String hook, String body, String cta) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_generated_result, null);
        sheet.setContentView(v);

        TextView tvTitle = v.findViewById(R.id.tvResultSheetTitle);
        TextView tvBadge = v.findViewById(R.id.tvResultMetaBadge);
        TextView tvHookHead = v.findViewById(R.id.tvHookHeading);
        TextView tvHook = v.findViewById(R.id.tvResultHook);
        TextView tvBody = v.findViewById(R.id.tvResultBody);
        TextView tvCta = v.findViewById(R.id.tvResultCta);

        String categoryLabel = "Reel".equals(currentTab) ? "Reel Script"
                : ("Caption".equals(currentTab) ? "Ad Caption" : "WhatsApp Pitch");

        tvTitle.setText("Generated " + categoryLabel);
        tvBadge.setText(("Reel".equals(currentTab) ? selectedDuration + " • " : "") + selectedTone + " • " + selectedLanguage);
        tvHookHead.setText("Reel".equals(currentTab) ? "HOOK (0-3s)" : "OPENING LINE");

        tvHook.setText(hook);
        tvBody.setText(body);
        tvCta.setText(cta);

        String formattedFull = hook + "\n\n" + body + "\n\n" + cta;

        v.findViewById(R.id.btnResultCopy).setOnClickListener(btn -> {
            ClipboardManager cb = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cb.setPrimaryClip(ClipData.newPlainText("AdCraft Content", formattedFull));
            Toast.makeText(requireContext(), "Copied to clipboard", Toast.LENGTH_SHORT).show();
        });

        v.findViewById(R.id.btnResultSave).setOnClickListener(btn -> {
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            long id = dbHelper.insertDraft(product, categoryLabel, formattedFull);
            if (id != -1) {
                Toast.makeText(requireContext(), "Saved to Vault", Toast.LENGTH_SHORT).show();
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).updateSavedBadge();
                }
                sheet.dismiss();
            }
        });

        v.findViewById(R.id.btnResultRegenerate).setOnClickListener(btn -> {
            sheet.dismiss();
            startGeneration(product, etHighlights.getText().toString().trim());
        });

        v.findViewById(R.id.btnResultShare).setOnClickListener(btn -> {
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_TEXT, formattedFull);
            startActivity(Intent.createChooser(sendIntent, "Share via"));
        });

        sheet.show();
    }

    private void saveRecentItem(String product, String highlights, String type) {
        try {
            JSONArray arr = new JSONArray(studioCache.getString("recent_list", "[]"));
            JSONArray updated = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("product", product);
            item.put("highlights", highlights);
            item.put("type", type);
            item.put("time", System.currentTimeMillis());
            updated.put(item);

            for (int i = 0; i < arr.length() && updated.length() < 3; i++) {
                JSONObject old = arr.getJSONObject(i);
                if (!old.optString("product").equalsIgnoreCase(product)) {
                    updated.put(old);
                }
            }
            studioCache.edit().putString("recent_list", updated.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void renderRecentItems() {
        containerRecentItems.removeAllViews();
        try {
            JSONArray arr = new JSONArray(studioCache.getString("recent_list", "[]"));
            if (arr.length() == 0) {
                layoutRecentSection.setVisibility(View.GONE);
                return;
            }
            layoutRecentSection.setVisibility(View.VISIBLE);

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String prod = obj.optString("product");
                String high = obj.optString("highlights");
                String type = obj.optString("type", "Reel");
                long ts = obj.optLong("time", System.currentTimeMillis());

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, (int) dpToPx(46));
                params.bottomMargin = (int) dpToPx(8);
                row.setLayoutParams(params);
                row.setPadding((int) dpToPx(12), 0, (int) dpToPx(12), 0);
                row.setBackgroundResource(R.drawable.bg_input_box);

                ImageView ivType = new ImageView(requireContext());
                ivType.setLayoutParams(new LinearLayout.LayoutParams((int) dpToPx(16), (int) dpToPx(16)));
                ivType.setImageResource("Reel".equals(type) ? R.drawable.ic_video_reel
                        : ("Caption".equals(type) ? R.drawable.ic_caption_post : R.drawable.ic_whatsapp_chat));
                ivType.setImageTintList(ContextCompat.getColorStateList(requireContext(), R.color.primary));
                row.addView(ivType);

                TextView tvName = new TextView(requireContext());
                LinearLayout.LayoutParams nParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                nParams.setMarginStart((int) dpToPx(10));
                tvName.setLayoutParams(nParams);
                tvName.setText(prod);
                tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                tvName.setTextSize(14f);
                tvName.setMaxLines(1);
                row.addView(tvName);

                TextView tvTime = new TextView(requireContext());
                tvTime.setText(formatRelativeTime(ts));
                tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_hint));
                tvTime.setTextSize(12f);
                row.addView(tvTime);

                row.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    etProduct.setText(prod);
                    etHighlights.setText(high);
                    switchTab(type, v);
                    scrollView.smoothScrollTo(0, 0);
                });

                containerRecentItems.addView(row);
            }
        } catch (Exception e) {
            layoutRecentSection.setVisibility(View.GONE);
        }
    }

    private String formatRelativeTime(long pastMs) {
        long diffMin = Math.max(1, (System.currentTimeMillis() - pastMs) / 60000);
        if (diffMin < 60) return diffMin + "m ago";
        long diffHr = diffMin / 60;
        if (diffHr < 24) return diffHr + "h ago";
        return (diffHr / 24) + "d ago";
    }

    private float dpToPx(int dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}