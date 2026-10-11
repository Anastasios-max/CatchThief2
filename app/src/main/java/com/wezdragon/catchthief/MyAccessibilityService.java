package com.wezdragon.catchthief;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

public class MyAccessibilityService extends AccessibilityService {

    private static final String TAG = "CyberShield_Access";
    private static final String PREFS_NAME = "CyberShieldSettings";

    // Ακριβής αντιστοίχιση με τα keys του ExperimentalActivity
    private static final String KEY_BLOCK_POWER = "exp_block_power";
    private static final String KEY_BLOCK_NOTIFICATIONS = "exp_block_notifications";

    private KeyguardManager keyguardManager;
    private SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;

        String packageName = pkg.toString();
        boolean isLocked = keyguardManager != null && keyguardManager.isKeyguardLocked();

        // 1. Μπλοκάρισμα Quick Settings / Κουρτίνας ειδοποιήσεων στην οθόνη κλειδώματος
        boolean blockNotifications = prefs.getBoolean(KEY_BLOCK_NOTIFICATIONS, false);
        if (isLocked && blockNotifications) {
            if ("com.android.systemui".equals(packageName) &&
                event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                performGlobalAction(GLOBAL_ACTION_BACK);
                return;
            }
        }

        // 2. Αποτροπή Τερματισμού (Power Menu) στην οθόνη κλειδώματος
        boolean blockPower = prefs.getBoolean(KEY_BLOCK_POWER, false);
        if (isLocked && blockPower) {
            if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                CharSequence className = event.getClassName();
                if (className != null && className.toString().toLowerCase().contains("power")) {
                    performGlobalAction(GLOBAL_ACTION_BACK);
                }
            }
        }
    }

    @Override
    public void onInterrupt() {
        Log.w(TAG, "Η υπηρεσία προσβασιμότητας διακόπηκε.");
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.i(TAG, "Υπηρεσία CyberShield συνδέθηκε επιτυχώς.");

        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED | AccessibilityEvent.TYPE_WINDOWS_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS |
                     AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS |
                     AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        info.notificationTimeout = 50;

        setServiceInfo(info);
    }
}
