package com.flow.app;

import android.os.Bundle;
import android.content.Intent;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.flow.app.databinding.ActivityMainBinding;
import com.flow.app.ui.ChatActivity;
import com.google.android.material.navigation.NavigationBarView;

/** FLOW application entry point. UI navigation only; assistant services are added in later milestones. */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.voiceButton.setOnClickListener(v -> showComingSoon("Speech recognition"));
        binding.messageButton.setOnClickListener(v -> openChat());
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
            openChat();
        } else if (itemId == R.id.nav_tools) {
            setSection(R.string.tools_title, R.string.tools_placeholder);
        } else if (itemId == R.id.nav_memory) {
            setSection(R.string.memory_title, R.string.memory_placeholder);
        } else if (itemId == R.id.nav_settings) {
            setSection(R.string.settings_title, R.string.settings_placeholder);
        }
    }

    private void openChat() {
        startActivity(new Intent(this, ChatActivity.class));
    }

    private void setSection(int title, int description) {
        binding.sectionTitle.setText(title);
        binding.sectionDescription.setText(description);
        binding.statusLabel.setText(R.string.status_foundation);
    }

    private void showComingSoon(String feature) {
        Toast.makeText(this, feature + " will be added in a later milestone.",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
