package com.ahsan.adcraftai.fragments;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ahsan.adcraftai.R;
import com.ahsan.adcraftai.activities.MainActivity;
import com.ahsan.adcraftai.adapters.ChatAdapter;
import com.ahsan.adcraftai.data.BrandPrefManager;
import com.ahsan.adcraftai.data.ChatMessage;
import com.ahsan.adcraftai.data.DatabaseHelper;
import com.ahsan.adcraftai.data.GeminiApiClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ChatFragment extends Fragment implements ChatAdapter.ChatActionListener {

    private RecyclerView recyclerChat;
    private ScrollView layoutEmptyGrid;
    private HorizontalScrollView followUpChipsScroll;
    private EditText etChatInput;
    private ImageButton btnSendChat, btnVoiceInput;

    private ChatAdapter adapter;
    private final List<ChatMessage> messages = new ArrayList<>();
    private BrandPrefManager prefManager;
    private DatabaseHelper dbHelper;
    private GeminiApiClient apiClient;

    private boolean isSending = false;
    private String lastUserPrompt = "";

    private final ActivityResultLauncher<Intent> voiceLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty()) {
                        etChatInput.setText(matches.get(0));
                        etChatInput.setSelection(etChatInput.getText().length());
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        prefManager = new BrandPrefManager(requireContext());
        dbHelper = new DatabaseHelper(requireContext());
        apiClient = new GeminiApiClient();

        recyclerChat = view.findViewById(R.id.recyclerChat);
        layoutEmptyGrid = view.findViewById(R.id.layoutEmptyGrid);
        followUpChipsScroll = view.findViewById(R.id.followUpChipsScroll);
        etChatInput = view.findViewById(R.id.etChatInput);
        btnSendChat = view.findViewById(R.id.btnSendChat);
        btnVoiceInput = view.findViewById(R.id.btnVoiceInput);

        adapter = new ChatAdapter(requireContext(), messages, this);
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        layoutManager.setStackFromEnd(true);
        recyclerChat.setLayoutManager(layoutManager);
        recyclerChat.setAdapter(adapter);

        // Load saved chat history from SQLite
        messages.clear();
        messages.addAll(dbHelper.getAllChatMessages());
        updateEmptyOrChatState();

        // Auto-scroll when keyboard opens
        recyclerChat.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (bottom < oldBottom && !messages.isEmpty()) {
                recyclerChat.post(() -> recyclerChat.scrollToPosition(messages.size() - 1));
            }
        });

        // Smart Send button state watcher
        etChatInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateSendButtonState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 2x2 Grid Starter Cards
        view.findViewById(R.id.gridCard1).setOnClickListener(v ->
                sendUserQuery("Create a 7-day Instagram & Facebook Reels plan for FEM electronics & hardware products."));
        view.findViewById(R.id.gridCard2).setOnClickListener(v ->
                sendUserQuery("Suggest 3 bundle & PKR pricing offers to boost slow online sales in Pakistan."));
        view.findViewById(R.id.gridCard3).setOnClickListener(v ->
                sendUserQuery("Give me 5 viral 3-second Reel hooks for LED lights, earbuds, and student kits."));
        view.findViewById(R.id.gridCard4).setOnClickListener(v ->
                sendUserQuery("Write a short WhatsApp closing script for customers asking price & delivery charges."));

        // Follow-up Chips
        view.findViewById(R.id.chipFollow1).setOnClickListener(v ->
                sendUserQuery("Give me 3 scroll-stopping hooks for this."));
        view.findViewById(R.id.chipFollow2).setOnClickListener(v ->
                sendUserQuery("Turn this into a 7-day content plan."));
        view.findViewById(R.id.chipFollow3).setOnClickListener(v ->
                sendUserQuery("Write a ready-to-post Instagram & Facebook caption for this."));

        // Voice Mic Button
        btnVoiceInput.setOnClickListener(v -> {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your marketing question...");
            try {
                voiceLauncher.launch(intent);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Voice input not supported on this device", Toast.LENGTH_SHORT).show();
            }
        });

        // New / Clear Chat Confirmation
        view.findViewById(R.id.btnClearChat).setOnClickListener(v -> {
            if (messages.isEmpty()) return;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Start New Chat?")
                    .setMessage("This will clear your current conversation history.")
                    .setPositiveButton("Clear", (dialog, which) -> {
                        dbHelper.clearChatHistory();
                        messages.clear();
                        adapter.notifyDataSetChanged();
                        followUpChipsScroll.setVisibility(View.GONE);
                        updateEmptyOrChatState();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnSendChat.setOnClickListener(v -> {
            String query = etChatInput.getText().toString().trim();
            if (!query.isEmpty() && !isSending) {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                etChatInput.setText("");
                sendUserQuery(query);
            }
        });

        return view;
    }

    private void updateEmptyOrChatState() {
        if (messages.isEmpty()) {
            layoutEmptyGrid.setVisibility(View.VISIBLE);
            recyclerChat.setVisibility(View.GONE);
        } else {
            layoutEmptyGrid.setVisibility(View.GONE);
            recyclerChat.setVisibility(View.VISIBLE);
            recyclerChat.scrollToPosition(messages.size() - 1);
        }
    }

    private void updateSendButtonState() {
        boolean hasText = etChatInput.getText() != null && !etChatInput.getText().toString().trim().isEmpty();
        boolean active = hasText && !isSending;
        btnSendChat.setEnabled(active);
        btnSendChat.setBackgroundTintList(ContextCompat.getColorStateList(
                requireContext(), active ? R.color.primary : R.color.border_light));
    }

    private String buildFemSystemPrompt() {
        return "You are the AI Marketing Strategist for " + prefManager.getBrandName() +
                " (" + prefManager.getNiche() + "), an online electronics, gadgets, and engineering project store in Pakistan.\n" +
                "RULES:\n" +
                "1. Directly answer the user's SPECIFIC question first with accurate, practical advice.\n" +
                "2. Tailor examples to Pakistani social media (Instagram, Facebook, WhatsApp, TikTok) and PKR (Rs.) pricing.\n" +
                "3. Use clear, natural English (or Roman Urdu + English mix if the user writes in Urdu/Roman Urdu).\n" +
                "4. Format with clean bullet points and bold headings. Keep responses focused (120-200 words).";
    }

    private void sendUserQuery(String userText) {
        String clean = userText.trim();
        if (clean.isEmpty() || isSending) return;

        lastUserPrompt = clean;
        isSending = true;
        updateSendButtonState();
        followUpChipsScroll.setVisibility(View.GONE);

        // Remove trailing error bubble if retrying
        if (!messages.isEmpty() && messages.get(messages.size() - 1).isError()) {
            int errIdx = messages.size() - 1;
            messages.remove(errIdx);
            adapter.notifyItemRemoved(errIdx);
        }

        // Add user message & persist
        ChatMessage userMsg = new ChatMessage(clean, true);
        messages.add(userMsg);
        dbHelper.saveChatMessage(userMsg);
        adapter.notifyItemInserted(messages.size() - 1);
        updateEmptyOrChatState();

        // Add animated 3-dots typing placeholder
        ChatMessage typingMsg = new ChatMessage("", false, "", false, false, true);
        messages.add(typingMsg);
        int typingIndex = messages.size() - 1;
        adapter.notifyItemInserted(typingIndex);
        recyclerChat.scrollToPosition(typingIndex);

        apiClient.sendChatConversation(requireContext(), buildFemSystemPrompt(), messages, new GeminiApiClient.GeminiCallback() {
            @Override
            public void onSuccess(String responseText) {
                if (!isAdded()) return;
                ChatMessage replyMsg = new ChatMessage(responseText, false);
                messages.set(typingIndex, replyMsg);
                dbHelper.saveChatMessage(replyMsg);
                adapter.notifyItemChanged(typingIndex);

                // Smooth typewriter-feel reveal on the rendered markdown
                recyclerChat.scrollToPosition(typingIndex);
                isSending = false;
                updateSendButtonState();
                followUpChipsScroll.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String friendlyMessage) {
                if (!isAdded()) return;
                ChatMessage errMsg = new ChatMessage(friendlyMessage, false, "", false, true, false);
                messages.set(typingIndex, errMsg);
                adapter.notifyItemChanged(typingIndex);
                recyclerChat.scrollToPosition(typingIndex);
                isSending = false;
                updateSendButtonState();
            }
        });
    }

    @Override
    public void onSaveToVault(String content) {
        String smartTitle = DatabaseHelper.generateSmartTitle("", "Strategy Note", content);
        long id = dbHelper.insertDraft(smartTitle, "Strategy Note", content);
        if (id != -1) {
            Toast.makeText(requireContext(), "Saved to Vault", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).updateSavedBadge();
            }
        }
    }

    @Override
    public void onRegenerate(int botMessagePosition) {
        if (isSending || botMessagePosition <= 0) return;
        // Find preceding user message
        for (int i = botMessagePosition - 1; i >= 0; i--) {
            if (messages.get(i).isUser()) {
                String promptToRerun = messages.get(i).getText();
                messages.remove(botMessagePosition);
                adapter.notifyItemRemoved(botMessagePosition);
                sendUserQuery(promptToRerun);
                break;
            }
        }
    }

    @Override
    public void onUseInStudio(String content) {
        // Store in SharedPreferences so ToolsFragment auto-fills Highlights when opened
        requireContext().getSharedPreferences("studio_transfer", android.content.Context.MODE_PRIVATE)
                .edit()
                .putString("pending_highlights", content.length() > 220 ? content.substring(0, 220) : content)
                .apply();
        Toast.makeText(requireContext(), "Sent to AI Studio", Toast.LENGTH_SHORT).show();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchToTab(R.id.nav_tools);
        }
    }

    @Override
    public void onRetryLast() {
        if (!lastUserPrompt.isEmpty() && !isSending) {
            // Remove duplicate last user message before re-sending
            if (messages.size() >= 2 && messages.get(messages.size() - 1).isError()) {
                messages.remove(messages.size() - 1);
                messages.remove(messages.size() - 1);
                adapter.notifyDataSetChanged();
            }
            sendUserQuery(lastUserPrompt);
        }
    }
}