package com.flow.app.ui;

import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.app.AlertDialog;
import android.speech.tts.TextToSpeech;
import android.text.Html;
import android.text.Spanned;
import java.util.Locale;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.text.InputType;
import android.graphics.Typeface;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.flow.app.R;
import com.flow.app.ai.NativeAI;
import com.flow.app.databinding.ActivityChatBinding;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {
    private static final int PICK_MODEL = 4101;
    private static final String MODEL_NAME = "flow-model.gguf";
    private static final String PREFS_NAME = "flow_chat";
    private static final String HISTORY_KEY = "conversation";
    private static final String CLOUD_PREFS = "flow_cloud";
    private static final String CLOUD_URL = "worker_url";
    private static final String CLOUD_TOKEN = "access_token";
    private static final int MAX_HISTORY_MESSAGES = 5;
    private static final int MAX_PROMPT_CHARS = 4400;
    private static final int MAX_MESSAGE_CHARS = 1800;
    private static final String SYSTEM_PROMPT = "You are FLOW, a capable and practical on-device AI assistant. "
            + "Answer the user's actual question directly. Speak clear, natural English. "
            + "Be accurate, useful, and concise; use steps or examples when they make the answer clearer. "
            + "For difficult questions, explain the key reasoning briefly without revealing hidden chain-of-thought. "
            + "If information is missing or uncertain, say so instead of inventing details. "
            + "Never claim to have performed actions you did not perform.";
    private ActivityChatBinding binding;
    // One process-wide worker owns the native model. Activity recreation must not unload it.
    private static final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor();
    private static volatile boolean sharedModelReady;
    private static volatile boolean sharedModelLoading;
    private static volatile String sharedModelPath;
    // Generation belongs to the process, not to one Activity instance.
    private static volatile boolean sharedGenerationInProgress;
    private static volatile ChatActivity activeChatActivity;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable modelStateWatcher = new Runnable() {
        @Override public void run() {
            if (binding == null) return;
            File model = new File(getFilesDir(), MODEL_NAME);
            if (sharedModelReady && model.getAbsolutePath().equals(sharedModelPath)) {
                modelReady = true;
                binding.loadModelButton.setEnabled(true);
                binding.loadModelButton.setText("CHANGE MODEL");
                setStatus("LOCAL AI READY · ON-DEVICE");
            } else if (sharedModelLoading && model.getAbsolutePath().equals(sharedModelPath)) {
                modelReady = false;
                binding.loadModelButton.setEnabled(false);
                binding.loadModelButton.setText("LOADING MODEL…");
                setStatus("LOADING LOCAL MODEL · PLEASE WAIT…");
                mainHandler.postDelayed(this, 350);
            } else if (!sharedModelReady) {
                modelReady = false;
                binding.loadModelButton.setEnabled(true);
                binding.loadModelButton.setText("SELECT LOCAL MODEL");
                setStatus("MODEL LOAD FAILED · TRY AGAIN");
            }
        }
    };
    private final JSONArray conversation = new JSONArray();
    private boolean requestInProgress;
    private boolean modelReady;
    private TextView pendingResponseBubble;
    private TextToSpeech textToSpeech;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        activeChatActivity = this;
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());

            // Keep content inside system bars, then lift the composer above the
            // keyboard. On edge-to-edge Android versions adjustResize alone may
            // not move a bottom-constrained view when the IME opens.
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            ViewGroup.MarginLayoutParams composerParams =
                    (ViewGroup.MarginLayoutParams) binding.composer.getLayoutParams();
            int keyboardOverlap = Math.max(0, ime.bottom - bars.bottom);
            if (composerParams.bottomMargin != keyboardOverlap) {
                composerParams.bottomMargin = keyboardOverlap;
                binding.composer.setLayoutParams(composerParams);
            }
            return insets;
        });
        textToSpeech = new TextToSpeech(this, status -> { if (status == TextToSpeech.SUCCESS && textToSpeech != null) textToSpeech.setLanguage(Locale.getDefault()); });
        binding.backButton.setOnClickListener(v -> finish());
        binding.clearChatButton.setOnClickListener(v -> clearChat());
        binding.loadModelButton.setOnClickListener(v -> chooseModel());
        binding.cloudAiButton.setOnClickListener(v -> configureCloudAI());
        binding.sendButton.setOnClickListener(v -> sendMessage());
        binding.messageInput.setOnEditorActionListener((text, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendMessage(); return true; }
            return false;
        });

        conversation.put(newMessage("system", buildSystemPrompt()));
        restoreConversation();
        if (sharedGenerationInProgress) {
            requestInProgress = true;
            pendingResponseBubble = addBubble("Thinking…", false);
            binding.sendButton.setEnabled(false);
            binding.messageInput.setEnabled(false);
            setStatus("FLOW IS THINKING…");
        }
        if (conversation.length() == 1) {
            addBubble("Welcome to FLOW. Select a local GGUF model to begin chatting. Your conversations stay on this device.", false);
        }

        String initialMessage = getIntent().getStringExtra("flow_initial_message");
        if (initialMessage != null && !initialMessage.trim().isEmpty()) binding.messageInput.setText(initialMessage);

        File savedModel = new File(getFilesDir(), MODEL_NAME);
        if (isCloudConfigured()) {
            modelReady = false;
            setStatus("CLOUD AI AVAILABLE · ONLINE");
        } else if (savedModel.exists() && savedModel.length() > 100_000_000L) {
            if (sharedModelReady && savedModel.getAbsolutePath().equals(sharedModelPath)) {
                modelReady = true;
                binding.loadModelButton.setEnabled(true);
                binding.loadModelButton.setText("CHANGE MODEL");
                setStatus("LOCAL AI READY · ON-DEVICE");
            } else if (sharedModelLoading && savedModel.getAbsolutePath().equals(sharedModelPath)) {
                modelReady = false;
                binding.loadModelButton.setEnabled(false);
                binding.loadModelButton.setText("LOADING MODEL…");
                setStatus("LOADING LOCAL MODEL · PLEASE WAIT…");
                mainHandler.postDelayed(modelStateWatcher, 350);
            } else {
                loadModel(savedModel);
            }
        } else {
            modelReady = false;
            setStatus("MODEL REQUIRED · SELECT A .GGUF FILE");
        }
    }

    private boolean isCloudConfigured() {
        SharedPreferences prefs = getSharedPreferences(CLOUD_PREFS, MODE_PRIVATE);
        return !prefs.getString(CLOUD_URL, "").trim().isEmpty()
                && !prefs.getString(CLOUD_TOKEN, "").trim().isEmpty();
    }

    private void configureCloudAI() {
        SharedPreferences prefs = getSharedPreferences(CLOUD_PREFS, MODE_PRIVATE);
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        fields.setPadding(pad, dp(8), pad, 0);

        EditText endpoint = new EditText(this);
        endpoint.setSingleLine(true);
        endpoint.setHint("https://your-worker.workers.dev");
        endpoint.setText(prefs.getString(CLOUD_URL, ""));
        fields.addView(endpoint, new LinearLayout.LayoutParams(-1, -2));

        EditText token = new EditText(this);
        token.setSingleLine(true);
        token.setHint("FLOW access token");
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setText(prefs.getString(CLOUD_TOKEN, ""));
        fields.addView(token, new LinearLayout.LayoutParams(-1, -2));

        new AlertDialog.Builder(this)
                .setTitle("Connect FLOW Cloud AI")
                .setMessage("Enter your deployed Cloudflare Worker URL and its access token. Never enter your Gemini API key here.")
                .setView(fields)
                .setPositiveButton("SAVE", (dialog, which) -> {
                    String url = endpoint.getText().toString().trim();
                    String access = token.getText().toString().trim();
                    if (url.isEmpty() || access.isEmpty() || !url.startsWith("https://")) {
                        android.widget.Toast.makeText(this, "Enter a valid HTTPS Worker URL and access token.", android.widget.Toast.LENGTH_LONG).show();
                        return;
                    }
                    prefs.edit().putString(CLOUD_URL, url).putString(CLOUD_TOKEN, access).apply();
                    setStatus("CLOUD AI AVAILABLE · ONLINE");
                    android.widget.Toast.makeText(this, "Cloud AI settings saved on this device.", android.widget.Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("DISCONNECT", (dialog, which) -> {
                    prefs.edit().remove(CLOUD_URL).remove(CLOUD_TOKEN).apply();
                    setStatus(modelReady ? "LOCAL AI READY · ON-DEVICE" : "MODEL REQUIRED · SELECT A .GGUF FILE");
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private String buildSystemPrompt() {
        String style = getSharedPreferences("flow_settings", MODE_PRIVATE).getString("style", "Balanced");
        String memory = getSharedPreferences("flow_memory", MODE_PRIVATE).getString("items", "");
        String prompt = SYSTEM_PROMPT + " Response style: " + style + ".";
        if (!memory.trim().isEmpty()) prompt += " User-approved memories (context only): " + memory;
        return prompt;
    }

    private JSONObject newMessage(String role, String content) {
        JSONObject item = new JSONObject();
        try { item.put("role", role); item.put("content", content); } catch (Exception ignored) { }
        return item;
    }

    private void restoreConversation() {
        String saved = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(HISTORY_KEY, null);
        if (saved == null) return;
        try {
            JSONArray history = new JSONArray(saved);
            for (int i = Math.max(0, history.length() - MAX_HISTORY_MESSAGES); i < history.length(); i++) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role", "");
                String content = item.optString("content", "");
                if ((role.equals("user") || role.equals("assistant")) && !content.isEmpty()) {
                    conversation.put(newMessage(role, content));
                    addBubble(content, role.equals("user"));
                }
            }
        } catch (Exception ignored) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().remove(HISTORY_KEY).apply();
        }
    }

    private void saveConversation() {
        JSONArray history = new JSONArray();
        for (int i = 1; i < conversation.length(); i++) {
            JSONObject item = conversation.optJSONObject(i);
            if (item != null) history.put(item);
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putString(HISTORY_KEY, history.toString()).apply();
    }

    private void clearChat() {
        if (requestInProgress) return;
        while (conversation.length() > 0) conversation.remove(0);
        conversation.put(newMessage("system", SYSTEM_PROMPT));
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().remove(HISTORY_KEY).apply();
        binding.messageList.removeAllViews();
        addBubble("Chat cleared. I'm FLOW. Select a model if one isn't loaded, then start a new conversation.", false);
    }

    private void chooseModel() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_TITLE, "Choose a GGUF model");
        startActivityForResult(intent, PICK_MODEL);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_MODEL || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        setStatus("COPYING MODEL INTO FLOW…");
        binding.loadModelButton.setEnabled(false);
        inferenceExecutor.execute(() -> {
            File destination = new File(getFilesDir(), MODEL_NAME);
            File temporary = new File(getFilesDir(), MODEL_NAME + ".part");
            File backup = new File(getFilesDir(), MODEL_NAME + ".bak");
            try (InputStream input = getContentResolver().openInputStream(uri);
                 FileOutputStream output = new FileOutputStream(temporary)) {
                if (input == null) throw new IllegalStateException("Android could not open that file.");
                byte[] buffer = new byte[1024 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                output.getFD().sync();
                NativeAI.nativeUnload();
                sharedModelReady = false;
                sharedModelLoading = false;
                sharedModelPath = null;
                if (backup.exists()) backup.delete();
                boolean hadPreviousModel = destination.exists();
                if (hadPreviousModel && !destination.renameTo(backup))
                    throw new IllegalStateException("Could not safely back up the previous model.");
                if (!temporary.renameTo(destination)) {
                    if (hadPreviousModel) backup.renameTo(destination);
                    throw new IllegalStateException("Could not save the model in FLOW storage.");
                }
                sharedModelReady = false;
                sharedModelLoading = true;
                sharedModelPath = destination.getAbsolutePath();
                loadModelOnWorker(destination);
            } catch (Exception e) {
                temporary.delete();
                mainHandler.post(() -> {
                    if (binding == null) return;
                    modelReady = false;
                    sharedModelReady = false;
                    sharedModelLoading = false;
                    sharedModelPath = null;
                    setStatus("MODEL IMPORT FAILED");
                    addBubble("I couldn't import that model: " + e.getMessage(), false);
                    binding.loadModelButton.setEnabled(true);
                    binding.loadModelButton.setText("SELECT LOCAL MODEL");
                });
            }
        });
    }

    private void loadModel(File file) {
        if (sharedModelReady && file.getAbsolutePath().equals(sharedModelPath)) {
            modelReady = true;
            binding.loadModelButton.setEnabled(true);
            binding.loadModelButton.setText("CHANGE MODEL");
            setStatus("LOCAL AI READY · ON-DEVICE");
            return;
        }
        if (sharedModelLoading && file.getAbsolutePath().equals(sharedModelPath)) {
            binding.loadModelButton.setEnabled(false);
            setStatus("LOADING LOCAL MODEL · PLEASE WAIT…");
            mainHandler.removeCallbacks(modelStateWatcher);
            mainHandler.postDelayed(modelStateWatcher, 350);
            return;
        }
        sharedModelReady = false;
        sharedModelLoading = true;
        sharedModelPath = file.getAbsolutePath();
        modelReady = false;
        binding.loadModelButton.setEnabled(false);
        binding.loadModelButton.setText("LOADING MODEL…");
        setStatus("LOADING LOCAL MODEL · PLEASE WAIT…");
        inferenceExecutor.execute(() -> loadModelOnWorker(file));
    }

    private void loadModelOnWorker(File file) {
        boolean loaded = false;
        String error = null;
        try {
            int cores = Runtime.getRuntime().availableProcessors();
            int inferenceThreads = Math.max(2, Math.min(6, cores - 1));
            loaded = NativeAI.nativeLoadModel(file.getAbsolutePath(), inferenceThreads, 2048);
        }
        catch (Throwable t) { error = t.getMessage(); }
        final boolean success = loaded;
        final String detail = error;
        sharedModelReady = success;
        sharedModelLoading = false;
        sharedModelPath = success ? file.getAbsolutePath() : null;
        mainHandler.post(() -> {
            if (binding == null) return;
            modelReady = success;
            File backup = new File(getFilesDir(), MODEL_NAME + ".bak");
            if (success) backup.delete();
            binding.loadModelButton.setEnabled(true);
            binding.loadModelButton.setText(success ? "CHANGE MODEL" : "SELECT LOCAL MODEL");
            setStatus(success ? "LOCAL AI READY · ON-DEVICE" : "MODEL LOAD FAILED");
            if (!success) addBubble("I couldn't load this GGUF model. " +
                    (detail == null ? "Check that it is a compatible text model and that storage is available." : detail), false);
        });
    }

    private void sendMessage() {
        if (sharedGenerationInProgress || requestInProgress || binding == null) return;
        final SharedPreferences cloudPrefs = getSharedPreferences(CLOUD_PREFS, MODE_PRIVATE);
        final String cloudUrl = cloudPrefs.getString(CLOUD_URL, "").trim();
        final String cloudToken = cloudPrefs.getString(CLOUD_TOKEN, "").trim();
        final boolean useCloud = !cloudUrl.isEmpty() && !cloudToken.isEmpty();
        if (!modelReady && !useCloud) {
            setStatus("MODEL REQUIRED · SELECT A .GGUF FILE OR CONNECT CLOUD AI");
            chooseModel();
            return;
        }
        String message = binding.messageInput.getText() == null ? "" : binding.messageInput.getText().toString().trim();
        if (message.isEmpty()) return;
        addBubble(message, true);
        binding.messageInput.setText("");
        conversation.put(newMessage("user", message));
        saveConversation();
        requestInProgress = true;
        sharedGenerationInProgress = true;
        binding.sendButton.setEnabled(false);
        binding.messageInput.setEnabled(false);
        setStatus("FLOW IS THINKING…");
        pendingResponseBubble = addBubble("Thinking…", false);
        final String prompt = buildPrompt();
        inferenceExecutor.execute(() -> {
            String response;
            try {
                if (useCloud) {
                    try {
                        response = com.flow.app.ai.CloudAIClient.generate(cloudUrl, cloudToken, prompt);
                    } catch (Exception cloudError) {
                        if (modelReady) response = NativeAI.nativeGenerate(prompt, 192);
                        else response = "Cloud AI error: " + cloudError.getMessage();
                    }
                } else {
                    response = NativeAI.nativeGenerate(prompt, 192);
                }
            } catch (Throwable t) {
                response = "AI request failed: " + t.getMessage();
            }
            final String answer = cleanResponse(response);

            // Persist the completed answer even if the user left Chat while inference ran.
            android.content.Context app = getApplicationContext();
            SharedPreferences prefs = app.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            try {
                JSONArray saved = new JSONArray(prefs.getString(HISTORY_KEY, "[]"));
                JSONObject last = saved.optJSONObject(saved.length() - 1);
                if (last == null || !"assistant".equals(last.optString("role", ""))) {
                    saved.put(newMessage("assistant", answer));
                }
                while (saved.length() > MAX_HISTORY_MESSAGES) saved.remove(0);
                prefs.edit().putString(HISTORY_KEY, saved.toString()).apply();
            } catch (Exception ignored) { }

            sharedGenerationInProgress = false;
            mainHandler.post(() -> {
                ChatActivity screen = activeChatActivity;
                if (screen != null && screen.binding != null) screen.finishGeneration(answer);
            });
        });
    }

    private void finishGeneration(String answer) {
        if (binding == null) return;
        if (pendingResponseBubble != null) {
            binding.messageList.removeView(pendingResponseBubble);
            pendingResponseBubble = null;
        }
        JSONObject last = conversation.optJSONObject(conversation.length() - 1);
        if (last == null || !"assistant".equals(last.optString("role", ""))) {
            conversation.put(newMessage("assistant", answer));
        }
        trimHistory();
        saveConversation();
        addBubble(answer, false);
        requestInProgress = false;
        binding.sendButton.setEnabled(true);
        binding.messageInput.setEnabled(true);
        setStatus("LOCAL AI READY · ON-DEVICE");
    }

    private String buildPrompt() {
        trimHistory();
        String prompt = formatConversation();
        while (prompt.length() > MAX_PROMPT_CHARS && conversation.length() > 3) {
            conversation.remove(1);
            if (conversation.length() > 1) conversation.remove(1);
            prompt = formatConversation();
        }
        if (prompt.length() > MAX_PROMPT_CHARS && conversation.length() > 1) {
            JSONObject latest = conversation.optJSONObject(conversation.length() - 1);
            if (latest != null && "user".equals(latest.optString("role"))) {
                String content = latest.optString("content", "");
                if (content.length() > MAX_MESSAGE_CHARS) {
                    try { latest.put("content", content.substring(0, MAX_MESSAGE_CHARS / 2)
                            + "\n[...message shortened...]\n"
                            + content.substring(content.length() - MAX_MESSAGE_CHARS / 2)); }
                    catch (Exception ignored) { }
                }
            }
            prompt = formatConversation();
        }
        return prompt;
    }

    private void trimHistory() {
        while (conversation.length() > MAX_HISTORY_MESSAGES + 1) conversation.remove(1);
    }

    private String formatConversation() {
        StringBuilder prompt = new StringBuilder();
        for (int i = 0; i < conversation.length(); i++) {
            JSONObject item = conversation.optJSONObject(i);
            if (item == null) continue;
            prompt.append("<|im_start|>").append(item.optString("role", "user")).append('\n')
                    .append(item.optString("content", "")).append("<|im_end|>\n");
        }
        prompt.append("<|im_start|>assistant\n/no_think\n");
        return prompt.toString();
    }

    private String cleanResponse(String raw) {
        if (raw == null) return "The model returned no response. Please try again.";
        String result = raw.trim();
        int start = result.indexOf("<think>");
        int end = result.indexOf("</think>");
        if (start >= 0 && end > start)
            result = result.substring(0, start) + result.substring(end + "</think>".length());
        else if (start >= 0) result = result.substring(0, start);
        result = result.replace("</think>", "").replace("<think>", "").trim();
        return result.isEmpty() ? "I couldn't produce a visible answer. Please try again." : result;
    }

    private void setStatus(String status) { if (binding != null) binding.chatStatus.setText(status); }

    private TextView addBubble(String message, boolean fromUser) {
        TextView bubble = new TextView(this);
        String escaped = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        escaped = escaped.replaceAll("\\*\\*(.+?)\\*\\*", "<b>$1</b>").replace("\n", "<br>");
        Spanned formatted = Html.fromHtml(escaped, Html.FROM_HTML_MODE_COMPACT);
        bubble.setText(formatted);
        bubble.setTextColor(ContextCompat.getColor(this, R.color.flow_text_primary));
        bubble.setTextSize(14f);
        bubble.setLineSpacing(dp(3), 1f);
        bubble.setPadding(dp(14), dp(11), dp(14), dp(11));
        bubble.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        bubble.setBackgroundResource(fromUser ? R.drawable.bg_chat_user : R.drawable.bg_chat_assistant);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                fromUser ? (int) (getResources().getDisplayMetrics().widthPixels * 0.78f) : -1, -2);
        params.gravity = fromUser ? Gravity.END : Gravity.START;
        params.bottomMargin = dp(12);
        bubble.setOnLongClickListener(v -> { showMessageActions(message, fromUser); return true; });
        binding.messageList.addView(bubble, params);
        binding.chatScroll.post(() -> binding.chatScroll.fullScroll(android.view.View.FOCUS_DOWN));
        return bubble;
    }

    private void showMessageActions(String message, boolean fromUser) {
        String[] actions = fromUser ? new String[]{"Copy"} : new String[]{"Copy", "Read aloud", "Regenerate response"};
        new AlertDialog.Builder(this).setItems(actions, (dialog, which) -> {
            if (which == 0) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("FLOW message", message));
                android.widget.Toast.makeText(this, "Copied.", android.widget.Toast.LENGTH_SHORT).show();
            } else if (which == 1 && !fromUser) {
                if (getSharedPreferences("flow_settings", MODE_PRIVATE).getBoolean("speech_output", false) && textToSpeech != null)
                    textToSpeech.speak(message, TextToSpeech.QUEUE_FLUSH, null, "flow-response");
                else android.widget.Toast.makeText(this, "Enable speech output in FLOW Settings first.", android.widget.Toast.LENGTH_SHORT).show();
            } else if (which == 2 && !fromUser) {
                regenerateLastResponse();
            }
        }).show();
    }

    private void regenerateLastResponse() {
        if (requestInProgress || !modelReady) return;
        int assistantIndex = -1;
        int userIndex = -1;
        String lastUser = null;
        for (int i = conversation.length() - 1; i >= 1; i--) {
            JSONObject item = conversation.optJSONObject(i);
            if (item == null) continue;
            String role = item.optString("role", "");
            if (assistantIndex < 0 && "assistant".equals(role)) assistantIndex = i;
            if ("user".equals(role)) { userIndex = i; lastUser = item.optString("content", ""); break; }
        }
        if (userIndex < 1 || lastUser == null) return;
        if (assistantIndex > userIndex) conversation.remove(assistantIndex);
        conversation.remove(userIndex);
        binding.messageList.removeAllViews();
        for (int i = 1; i < conversation.length(); i++) {
            JSONObject item = conversation.optJSONObject(i);
            if (item != null) addBubble(item.optString("content", ""), "user".equals(item.optString("role", "")));
        }
        binding.messageInput.setText(lastUser);
        sendMessage();
    }

    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        mainHandler.removeCallbacks(modelStateWatcher);
        if (textToSpeech != null) { textToSpeech.stop(); textToSpeech.shutdown(); textToSpeech = null; }
        if (activeChatActivity == this) activeChatActivity = null;
        binding = null;
        super.onDestroy();
    }
}
