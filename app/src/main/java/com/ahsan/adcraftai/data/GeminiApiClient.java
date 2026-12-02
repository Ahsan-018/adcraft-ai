package com.ahsan.adcraftai.data;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.ahsan.adcraftai.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiApiClient {

    private static final String TAG = "AdCraftGeminiAPI";
    private static String lockedWorkingModel = null;
    private static final List<String> discoveredModels = new ArrayList<>();
    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final Handler mainHandler;

    public interface GeminiCallback {
        void onSuccess(String responseText);
        void onError(String friendlyMessage);
    }

    public GeminiApiClient() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void generateContent(Context context, String prompt, GeminiCallback callback) {
        if (prompt == null || prompt.trim().isEmpty()) return;
        List<ChatMessage> singleTurn = new ArrayList<>();
        singleTurn.add(new ChatMessage(prompt.trim(), true));
        sendChatConversation(context, "", singleTurn, callback);
    }

    public void sendChatConversation(Context context, String systemInstruction, List<ChatMessage> history, GeminiCallback callback) {
        if (!isNetworkAvailable(context)) {
            mainHandler.post(() -> callback.onError("You're offline. Check your internet connection."));
            return;
        }

        String apiKey = BuildConfig.GEMINI_API_KEY.trim();
        if (apiKey.isEmpty()) {
            mainHandler.post(() -> callback.onError("API key missing in local.properties."));
            return;
        }

        // If we already found a fast working model, use it immediately (~1.5s response)
        if (lockedWorkingModel != null) {
            callModel(lockedWorkingModel, apiKey, systemInstruction, history, callback, true);
            return;
        }

        // Otherwise, ask Google API which models are enabled for this exact API key
        discoverAndRun(apiKey, systemInstruction, history, callback);
    }

    private void discoverAndRun(
            String apiKey,
            String systemInstruction,
            List<ChatMessage> history,
            GeminiCallback callback
    ) {
        String listUrl = "https://generativelanguage.googleapis.com/v1beta/models?key=" + apiKey;
        Request req = new Request.Builder().url(listUrl).get().build();

        client.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mainHandler.post(() -> callback.onError("Network timeout: " + e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String raw = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    String err = extractErrorMessage(raw);
                    mainHandler.post(() -> callback.onError("API Error (" + response.code() + "): " + err));
                    return;
                }

                try {
                    JSONArray models = new JSONObject(raw).getJSONArray("models");
                    discoveredModels.clear();

                    String bestFlashLite = null;
                    String bestFlash = null;
                    String bestOther = null;

                    for (int i = 0; i < models.length(); i++) {
                        JSONObject m = models.getJSONObject(i);
                        String name = m.getString("name"); // e.g. "models/gemini-2.5-flash"
                        JSONArray methods = m.optJSONArray("supportedGenerationMethods");

                        boolean canGenerate = false;
                        if (methods != null) {
                            for (int j = 0; j < methods.length(); j++) {
                                if ("generateContent".equals(methods.getString(j))) {
                                    canGenerate = true;
                                    break;
                                }
                            }
                        }

                        if (!canGenerate) continue;
                        if (name.contains("embedding") || name.contains("vision") || name.contains("imagen") || name.contains("tts")) continue;

                        if (name.contains("flash-lite")) {
                            bestFlashLite = name;
                        } else if (name.contains("flash") && !name.contains("thinking")) {
                            bestFlash = name;
                        } else if (name.contains("gemini") || name.contains("gemma")) {
                            if (bestOther == null) bestOther = name;
                        }
                    }

                    if (bestFlashLite != null) discoveredModels.add(bestFlashLite);
                    if (bestFlash != null && !discoveredModels.contains(bestFlash)) discoveredModels.add(bestFlash);
                    if (bestOther != null && !discoveredModels.contains(bestOther)) discoveredModels.add(bestOther);

                    if (discoveredModels.isEmpty()) {
                        mainHandler.post(() -> callback.onError("No text generation models enabled on this API key."));
                        return;
                    }

                    Log.i(TAG, "Enabled models for key: " + discoveredModels);
                    tryDiscoveredIndex(0, apiKey, systemInstruction, history, callback);

                } catch (Exception e) {
                    mainHandler.post(() -> callback.onError("Model discovery error: " + e.getMessage()));
                }
            }
        });
    }

    private void tryDiscoveredIndex(
            int idx,
            String apiKey,
            String systemInstruction,
            List<ChatMessage> history,
            GeminiCallback callback
    ) {
        if (idx >= discoveredModels.size()) {
            mainHandler.post(() -> callback.onError("All available models are busy right now. Please tap Retry."));
            return;
        }

        String modelName = discoveredModels.get(idx);
        callModelWithFallback(modelName, idx, apiKey, systemInstruction, history, callback);
    }

    private void callModel(
            String modelName,
            String apiKey,
            String systemInstruction,
            List<ChatMessage> history,
            GeminiCallback callback,
            boolean rediscoverOnFail
    ) {
        callModelInternal(modelName, -1, rediscoverOnFail, apiKey, systemInstruction, history, callback);
    }

    private void callModelWithFallback(
            String modelName,
            int listIdx,
            String apiKey,
            String systemInstruction,
            List<ChatMessage> history,
            GeminiCallback callback
    ) {
        callModelInternal(modelName, listIdx, false, apiKey, systemInstruction, history, callback);
    }

    private void callModelInternal(
            String modelName,
            int listIdx,
            boolean rediscoverOnFail,
            String apiKey,
            String systemInstruction,
            List<ChatMessage> history,
            GeminiCallback callback
    ) {
        try {
            JSONObject rootBody = new JSONObject();
            JSONArray contentsArray = new JSONArray();
            String lastRole = "";
            boolean systemInjected = (systemInstruction == null || systemInstruction.trim().isEmpty());

            for (ChatMessage msg : history) {
                if (msg.isGreeting() || msg.isError() || msg.isTyping()) continue;
                String cleanText = msg.getText() != null ? msg.getText().trim() : "";
                if (cleanText.isEmpty()) continue;

                String role = msg.isUser() ? "user" : "model";

                if (contentsArray.length() == 0 && !role.equals("user")) {
                    continue;
                }

                if (role.equals("user") && !systemInjected) {
                    cleanText = "Instructions:\n" + systemInstruction.trim() +
                            "\n\nAnswer the user's exact question clearly:\n" + cleanText;
                    systemInjected = true;
                }

                if (role.equals(lastRole) && contentsArray.length() > 0) {
                    JSONObject prevObj = contentsArray.getJSONObject(contentsArray.length() - 1);
                    JSONArray prevParts = prevObj.getJSONArray("parts");
                    String merged = prevParts.getJSONObject(0).getString("text") + "\n" + cleanText;
                    prevParts.getJSONObject(0).put("text", merged);
                } else {
                    JSONObject part = new JSONObject().put("text", cleanText);
                    JSONObject contentObj = new JSONObject()
                            .put("role", role)
                            .put("parts", new JSONArray().put(part));
                    contentsArray.put(contentObj);
                    lastRole = role;
                }
            }

            if (contentsArray.length() == 0) return;

            rootBody.put("contents", contentsArray);

            String cleanModel = modelName.startsWith("models/") ? modelName.substring(7) : modelName;
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                    cleanModel + ":generateContent?key=" + apiKey;

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("Content-Type", "application/json")
                    .post(RequestBody.create(rootBody.toString(), JSON_MEDIA))
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    if (rediscoverOnFail) {
                        lockedWorkingModel = null;
                        discoverAndRun(apiKey, systemInstruction, history, callback);
                    } else if (listIdx >= 0) {
                        tryDiscoveredIndex(listIdx + 1, apiKey, systemInstruction, history, callback);
                    } else {
                        mainHandler.post(() -> callback.onError("Network error: " + e.getMessage()));
                    }
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    String rawBody = response.body() != null ? response.body().string() : "";
                    int code = response.code();

                    if (!response.isSuccessful()) {
                        Log.e(TAG, "Failed (" + cleanModel + ") HTTP " + code + ": " + rawBody);

                        if (rediscoverOnFail) {
                            lockedWorkingModel = null;
                            discoverAndRun(apiKey, systemInstruction, history, callback);
                            return;
                        }

                        if (listIdx >= 0 && (code == 404 || code == 503 || code == 429 || code == 400)) {
                            tryDiscoveredIndex(listIdx + 1, apiKey, systemInstruction, history, callback);
                            return;
                        }

                        String reason = extractErrorMessage(rawBody);
                        mainHandler.post(() -> callback.onError("Error (" + code + "): " + reason));
                        return;
                    }

                    try {
                        lockedWorkingModel = cleanModel;
                        JSONObject json = new JSONObject(rawBody);
                        String reply = json.getJSONArray("candidates")
                                .getJSONObject(0)
                                .getJSONObject("content")
                                .getJSONArray("parts")
                                .getJSONObject(0)
                                .getString("text");
                        mainHandler.post(() -> callback.onSuccess(reply.trim()));
                    } catch (Exception parseEx) {
                        mainHandler.post(() -> callback.onError("Response parse error. Please retry."));
                    }
                }
            });

        } catch (Exception e) {
            mainHandler.post(() -> callback.onError("Error: " + e.getMessage()));
        }
    }

    private String extractErrorMessage(String rawBody) {
        try {
            JSONObject err = new JSONObject(rawBody).optJSONObject("error");
            if (err != null && err.has("message")) {
                return err.getString("message");
            }
        } catch (Exception ignored) {}
        return "Service unavailable.";
    }

    private boolean isNetworkAvailable(Context context) {
        if (context == null) return false;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }
}