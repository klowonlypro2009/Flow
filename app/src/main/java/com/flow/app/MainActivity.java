package com.flow.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.flow.app.databinding.ActivityMainBinding;
import com.flow.app.ui.ChatActivity;
import com.google.android.material.navigation.NavigationBarView;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_VOICE = 5102;
    private static final String MEMORY_PREFS = "flow_memory";
    private static final String MEMORY_KEY = "items";
    private ActivityMainBinding binding;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        binding.voiceButton.setOnClickListener(v -> startVoiceInput());
        binding.messageButton.setOnClickListener(v -> openChat(null));
        binding.navigation.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        binding.navigation.setOnItemSelectedListener(item -> {
            showSection(item.getItemId());
            return true;
        });
    }

    private void showSection(int itemId) {
        if (itemId == R.id.nav_home) {
            binding.sectionTitle.setText(R.string.home_title);
            binding.sectionDescription.setText(R.string.home_description);
            binding.statusLabel.setText(R.string.status_ready);
        } else if (itemId == R.id.nav_chat) {
            openChat(null);
        } else if (itemId == R.id.nav_tools) {
            showTools();
        } else if (itemId == R.id.nav_memory) {
            showMemory();
        } else if (itemId == R.id.nav_settings) {
            showSettings();
        }
    }

    private void openChat(String message) {
        Intent intent = new Intent(this, ChatActivity.class);
        if (message != null) intent.putExtra("flow_initial_message", message);
        startActivity(intent);
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to FLOW");
        try { startActivityForResult(intent, REQUEST_VOICE); }
        catch (Exception e) {
            Toast.makeText(this, "Speech recognition is not available on this device.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_VOICE && resultCode == Activity.RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) openChat(results.get(0));
        }
    }

    private void showTools() {
        String[] choices = {"Calculator", "Quick notes"};
        new AlertDialog.Builder(this).setTitle("FLOW Tools")
                .setItems(choices, (dialog, which) -> {
                    if (which == 0) showCalculator(); else showQuickNotes();
                }).setNegativeButton("Close", null).show();
    }

    private void showCalculator() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint("Example: (12 + 8) * 3");
        new AlertDialog.Builder(this).setTitle("Calculator").setMessage("Enter a basic arithmetic expression.")
                .setView(input).setPositiveButton("Calculate", (d, w) -> {
                    try {
                        double result = new Arithmetic(input.getText().toString()).parse();
                        String answer = (result == Math.rint(result)) ? Long.toString((long) result) : Double.toString(result);
                        new AlertDialog.Builder(this).setTitle("Result").setMessage(answer).setPositiveButton("OK", null).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Invalid expression. Use numbers and + − × ÷ parentheses.", Toast.LENGTH_LONG).show();
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showQuickNotes() {
        SharedPreferences prefs = getSharedPreferences(MEMORY_PREFS, MODE_PRIVATE);
        EditText input = new EditText(this);
        input.setHint("Write a note to keep on this device");
        input.setMinLines(3);
        new AlertDialog.Builder(this).setTitle("Quick note").setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String note = input.getText().toString().trim();
                    if (!note.isEmpty()) {
                        String old = prefs.getString("notes", "");
                        prefs.edit().putString("notes", old.isEmpty() ? note : old + "\n\n" + note).apply();
                        Toast.makeText(this, "Note saved on this device.", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showMemory() {
        SharedPreferences prefs = getSharedPreferences(MEMORY_PREFS, MODE_PRIVATE);
        String memories = prefs.getString(MEMORY_KEY, "");
        String notes = prefs.getString("notes", "");
        String body = (memories.isEmpty() ? "No saved memories yet." : "SAVED MEMORIES\n" + memories)
                + (notes.isEmpty() ? "" : "\n\nQUICK NOTES\n" + notes);
        new AlertDialog.Builder(this).setTitle("FLOW Memory").setMessage(body)
                .setPositiveButton("Add memory", (d, w) -> addMemory())
                .setNeutralButton("Clear all", (d, w) -> new AlertDialog.Builder(this)
                        .setTitle("Clear local memory?").setMessage("This removes saved memories and quick notes from this device.")
                        .setPositiveButton("Clear", (x, y) -> {
                            prefs.edit().remove(MEMORY_KEY).remove("notes").apply();
                            Toast.makeText(this, "Local memory cleared.", Toast.LENGTH_SHORT).show();
                        }).setNegativeButton("Cancel", null).show())
                .setNegativeButton("Close", null).show();
    }

    private void addMemory() {
        EditText input = new EditText(this);
        input.setHint("Example: I prefer concise explanations");
        input.setMinLines(2);
        new AlertDialog.Builder(this).setTitle("Save a memory").setMessage("Only save information you want FLOW to remember.")
                .setView(input).setPositiveButton("Save", (d, w) -> {
                    String value = input.getText().toString().trim();
                    if (!value.isEmpty()) {
                        SharedPreferences prefs = getSharedPreferences(MEMORY_PREFS, MODE_PRIVATE);
                        String old = prefs.getString(MEMORY_KEY, "");
                        prefs.edit().putString(MEMORY_KEY, old.isEmpty() ? value : old + "\n" + value).apply();
                        Toast.makeText(this, "Memory saved locally.", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private void showSettings() {
        SharedPreferences prefs = getSharedPreferences("flow_settings", MODE_PRIVATE);
        String[] styles = {"Balanced", "Concise", "Detailed"};
        String current = prefs.getString("style", "Balanced");
        int selected = 0;
        for (int i = 0; i < styles.length; i++) if (styles[i].equals(current)) selected = i;
        new AlertDialog.Builder(this).setTitle("FLOW Settings")
                .setSingleChoiceItems(styles, selected, (dialog, which) -> {
                    prefs.edit().putString("style", styles[which]).apply();
                    Toast.makeText(this, "Response style: " + styles[which], Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }).setPositiveButton(prefs.getBoolean("speech_output", false) ? "Turn speech off" : "Turn speech on", (d, w) -> {
                    boolean enabled = !prefs.getBoolean("speech_output", false);
                    prefs.edit().putBoolean("speech_output", enabled).apply();
                    Toast.makeText(this, "Speech output " + (enabled ? "enabled" : "disabled") + ".", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Clear chat history", (d, w) ->
                        getSharedPreferences("flow_chat", MODE_PRIVATE).edit().remove("conversation").apply())
                .setNegativeButton("Close", null).show();
    }

    private static final class Arithmetic {
        private final String s; private int p;
        Arithmetic(String value) { s = value.replace(" ", ""); }
        double parse() { double v = expression(); if (p != s.length()) throw new IllegalArgumentException(); return v; }
        double expression() { double v = term(); while (p < s.length() && (s.charAt(p)=='+' || s.charAt(p)=='-')) { char op=s.charAt(p++); double n=term(); v=op=='+'?v+n:v-n; } return v; }
        double term() { double v=factor(); while (p<s.length() && (s.charAt(p)=='*' || s.charAt(p)=='/')) { char op=s.charAt(p++); double n=factor(); if(op=='/' && n==0) throw new ArithmeticException(); v=op=='*'?v*n:v/n; } return v; }
        double factor() {
            if(p<s.length() && (s.charAt(p)=='+' || s.charAt(p)=='-')) { char op=s.charAt(p++); return op=='-'?-factor():factor(); }
            if(p<s.length() && s.charAt(p)=='(') { p++; double v=expression(); if(p>=s.length() || s.charAt(p++)!=')') throw new IllegalArgumentException(); return v; }
            int start=p; while(p<s.length() && (Character.isDigit(s.charAt(p)) || s.charAt(p)=='.')) p++;
            if(start==p) throw new IllegalArgumentException(); return Double.parseDouble(s.substring(start,p));
        }
    }

    @Override protected void onDestroy() { super.onDestroy(); binding = null; }
}
