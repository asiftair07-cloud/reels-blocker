package com.reelblocker;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.TextView;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class BlockerAccessibilityService extends AccessibilityService {

    private SharedPreferences prefs;
    private WindowManager windowManager;
    private View overlayView;
    private Handler handler = new Handler(Looper.getMainLooper());
    private boolean overlayShown = false;
    private long temporaryAllowUntil = 0;

    // Package names of short video apps to fully block
    private static final Set<String> BLOCKED_PACKAGES = new HashSet<>(Arrays.asList(
        "com.zhiliaoapp.musically",      // TikTok
        "com.ss.android.ugc.trill",      // TikTok (some regions)
        "com.instagram.android",         // Instagram (Reels)
        "com.facebook.katana",           // Facebook (Reels)
        "com.facebook.lite",             // Facebook Lite
        "com.snapchat.android",          // Snapchat (Spotlight)
        "com.pinterest",                 // Pinterest (video pins)
        "com.reddit.frontpage",          // Reddit
        "com.google.android.youtube",    // YouTube (Shorts)
        "com.linkedin.android",          // LinkedIn (videos)
        "com.twitter.android",           // Twitter/X
        "com.mx.video",                  // MX Player
        "com.mxtech.videoplayer.ad"      // MX Player
    ));

    // Keywords in content descriptions / class names that indicate Shorts/Reels
    private static final Set<String> SHORTS_KEYWORDS = new HashSet<>(Arrays.asList(
        "shorts", "reels", "reel", "spotlight", "fyp", "for you",
        "foryou", "video feed", "short video"
    ));

    // Activity names that are specifically Shorts/Reels screens
    private static final Set<String> BLOCKED_ACTIVITIES = new HashSet<>(Arrays.asList(
        // YouTube Shorts
        "com.google.android.youtube.app.honeycomb.Shell$HomeActivity",
        // TikTok main
        "com.zhiliaoapp.musically.app.MainActivityFacade",
        // Instagram Reels tab (detected by window title)
        "com.instagram.android.activity.MainTabActivity"
    ));

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        prefs = getSharedPreferences("ReelBlocker", MODE_PRIVATE);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        // Check if temporarily allowed
        if (System.currentTimeMillis() < temporaryAllowUntil) return;

        // Check if blocker is enabled
        if (!prefs.getBoolean("enabled", true)) return;

        String packageName = event.getPackageName() != null ?
            event.getPackageName().toString() : "";

        // Check if this is a blocked app
        if (!BLOCKED_PACKAGES.contains(packageName)) {
            // If overlay is shown for another app, hide it
            if (overlayShown) hideOverlay();
            return;
        }

        int eventType = event.getEventType();

        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {

            // For TikTok — always block (entire app is short videos)
            if (packageName.equals("com.zhiliaoapp.musically") ||
                packageName.equals("com.ss.android.ugc.trill")) {
                showBlockOverlay(packageName, "TikTok");
                incrementStats();
                return;
            }

            // For other apps — check if user is on Reels/Shorts section
            if (isOnShortsSection(event, packageName)) {
                showBlockOverlay(packageName, getAppName(packageName));
                incrementStats();
            } else {
                hideOverlay();
            }
        }
    }

    private boolean isOnShortsSection(AccessibilityEvent event, String pkg) {
        // Check class name
        CharSequence className = event.getClassName();
        if (className != null) {
            String cn = className.toString().toLowerCase();
            for (String kw : SHORTS_KEYWORDS) {
                if (cn.contains(kw)) return true;
            }
        }

        // Check window title / content description
        CharSequence text = event.getText() != null && !event.getText().isEmpty()
            ? event.getText().get(0) : null;
        if (text != null) {
            String t = text.toString().toLowerCase();
            for (String kw : SHORTS_KEYWORDS) {
                if (t.contains(kw)) return true;
            }
        }

        // For YouTube — check if on Shorts tab
        if (pkg.equals("com.google.android.youtube")) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                // Look for Shorts navigation item being selected
                AccessibilityNodeInfo shortsNode = findNodeWithText(root, "Shorts");
                if (shortsNode != null && shortsNode.isSelected()) {
                    shortsNode.recycle();
                    root.recycle();
                    return true;
                }
                if (shortsNode != null) shortsNode.recycle();
                root.recycle();
            }
        }

        // For Instagram — check if on Reels tab
        if (pkg.equals("com.instagram.android")) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                AccessibilityNodeInfo reelsNode = findNodeWithText(root, "Reels");
                if (reelsNode != null && reelsNode.isSelected()) {
                    reelsNode.recycle();
                    root.recycle();
                    return true;
                }
                if (reelsNode != null) reelsNode.recycle();
                root.recycle();
            }
        }

        return false;
    }

    private AccessibilityNodeInfo findNodeWithText(AccessibilityNodeInfo node, String text) {
        if (node == null) return null;
        CharSequence nodeText = node.getText();
        CharSequence nodeDesc = node.getContentDescription();
        if ((nodeText != null && nodeText.toString().equalsIgnoreCase(text)) ||
            (nodeDesc != null && nodeDesc.toString().equalsIgnoreCase(text))) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            AccessibilityNodeInfo result = findNodeWithText(child, text);
            if (result != null) {
                if (child != result) child.recycle();
                return result;
            }
            if (child != null) child.recycle();
        }
        return null;
    }

    private void showBlockOverlay(String packageName, String appName) {
        if (overlayShown) return;

        handler.post(() -> {
            try {
                LayoutInflater inflater = LayoutInflater.from(this);
                overlayView = inflater.inflate(R.layout.overlay_block, null);

                int saved = prefs.getInt("minutesSaved", 0);
                int blocked = prefs.getInt("totalBlocked", 0);

                TextView tvApp = overlayView.findViewById(R.id.tvAppName);
                TextView tvSaved = overlayView.findViewById(R.id.tvMinutesSaved);
                TextView tvBlocked = overlayView.findViewById(R.id.tvTotalBlocked);
                Button btnBack = overlayView.findViewById(R.id.btnGoBack);
                Button btnAllow = overlayView.findViewById(R.id.btnAllowOnce);

                tvApp.setText("🚫 " + appName + " Blocked");
                tvSaved.setText(saved + " min");
                tvBlocked.setText(blocked + "");

                btnBack.setOnClickListener(v -> {
                    hideOverlay();
                    // Navigate back
                    performGlobalAction(GLOBAL_ACTION_BACK);
                    performGlobalAction(GLOBAL_ACTION_HOME);
                });

                btnAllow.setOnClickListener(v -> {
                    hideOverlay();
                    // Allow for 5 minutes
                    temporaryAllowUntil = System.currentTimeMillis() + 5 * 60 * 1000;
                });

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );
                params.gravity = Gravity.TOP | Gravity.LEFT;

                windowManager.addView(overlayView, params);
                overlayShown = true;

                // Make buttons focusable after adding
                overlayView.setFocusable(true);
                overlayView.setFocusableInTouchMode(true);

                WindowManager.LayoutParams focusParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );
                windowManager.updateViewLayout(overlayView, focusParams);

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void hideOverlay() {
        if (!overlayShown || overlayView == null) return;
        handler.post(() -> {
            try {
                windowManager.removeView(overlayView);
                overlayView = null;
                overlayShown = false;
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void incrementStats() {
        int blocked = prefs.getInt("totalBlocked", 0);
        int minutes = prefs.getInt("minutesSaved", 0);
        prefs.edit()
            .putInt("totalBlocked", blocked + 1)
            .putInt("minutesSaved", minutes + 2) // avg 2 min per block
            .apply();
    }

    private String getAppName(String pkg) {
        switch (pkg) {
            case "com.google.android.youtube": return "YouTube Shorts";
            case "com.instagram.android": return "Instagram Reels";
            case "com.facebook.katana":
            case "com.facebook.lite": return "Facebook Reels";
            case "com.snapchat.android": return "Snapchat Spotlight";
            case "com.pinterest": return "Pinterest Videos";
            case "com.reddit.frontpage": return "Reddit Videos";
            case "com.linkedin.android": return "LinkedIn Videos";
            case "com.twitter.android": return "Twitter/X Videos";
            default: return "Short Videos";
        }
    }

    @Override
    public void onInterrupt() {
        hideOverlay();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        hideOverlay();
    }
}
