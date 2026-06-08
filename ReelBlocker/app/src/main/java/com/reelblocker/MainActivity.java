package com.reelblocker;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Switch masterSwitch;
    private Button btnEnableService;
    private TextView tvStatus, tvStats, tvServiceStatus;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("ReelBlocker", MODE_PRIVATE);

        masterSwitch    = findViewById(R.id.masterSwitch);
        btnEnableService = findViewById(R.id.btnEnableService);
        tvStatus        = findViewById(R.id.tvStatus);
        tvStats         = findViewById(R.id.tvStats);
        tvServiceStatus = findViewById(R.id.tvServiceStatus);

        // Restore saved state
        masterSwitch.setChecked(prefs.getBoolean("enabled", true));

        masterSwitch.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("enabled", isChecked).apply();
            updateStatusUI(isChecked);
            Toast.makeText(this,
                isChecked ? "🛡️ Blocker is ON" : "⏸️ Blocker is paused",
                Toast.LENGTH_SHORT).show();
        });

        btnEnableService.setOnClickListener(v -> {
            // Open Accessibility Settings
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
            Toast.makeText(this,
                "Find 'Reels Blocker' and enable it",
                Toast.LENGTH_LONG).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    private void updateUI() {
        boolean serviceEnabled = isAccessibilityServiceEnabled();
        boolean masterOn = prefs.getBoolean("enabled", true);
        int blocked = prefs.getInt("totalBlocked", 0);
        int minutes = prefs.getInt("minutesSaved", 0);

        if (serviceEnabled) {
            tvServiceStatus.setText("✅ Accessibility Service: Active");
            tvServiceStatus.setTextColor(getColor(R.color.green));
            btnEnableService.setText("⚙️ Accessibility Settings");
        } else {
            tvServiceStatus.setText("⚠️ Accessibility Service: NOT enabled");
            tvServiceStatus.setTextColor(getColor(R.color.orange));
            btnEnableService.setText("👉 Enable Service (Required)");
        }

        masterSwitch.setChecked(masterOn);
        updateStatusUI(masterOn && serviceEnabled);

        tvStats.setText(
            "📊 Stats\n\n" +
            "🚫 Videos Blocked: " + blocked + "\n" +
            "⏱️ Minutes Saved: " + minutes + "\n" +
            "📅 Hours Saved: " + (minutes / 60) + "h " + (minutes % 60) + "m"
        );
    }

    private void updateStatusUI(boolean active) {
        if (active) {
            tvStatus.setText("🛡️ BLOCKING ACTIVE\nShort videos are being blocked");
            tvStatus.setBackgroundResource(R.drawable.bg_status_active);
        } else {
            tvStatus.setText("⏸️ BLOCKER PAUSED\nShort videos are NOT blocked");
            tvStatus.setBackgroundResource(R.drawable.bg_status_inactive);
        }
    }

    private boolean isAccessibilityServiceEnabled() {
        AccessibilityManager am =
            (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        List<AccessibilityServiceInfo> services =
            am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        for (AccessibilityServiceInfo info : services) {
            ServiceInfo si = info.getResolveInfo().serviceInfo;
            if (si.packageName.equals(getPackageName()) &&
                si.name.equals(BlockerAccessibilityService.class.getName())) {
                return true;
            }
        }
        return false;
    }
}
