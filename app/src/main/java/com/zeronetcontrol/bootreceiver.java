package com.zeronetcontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.telephony.TelephonyManager;
import android.telephony.SmsManager;
import android.util.Log;

// This BroadcastReceiver runs when the device finishes booting.
// It checks if the installed SIM card matches the one saved by the user.
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";
    private static final String PREFS_NAME = "MyHelperPrefs";
    private static final String SIM_SERIAL_KEY = "OriginalSimSerial";
    private static final String EMERGENCY_NUMBER_KEY = "EmergencyNumber";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Check if the intent is for boot completion
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Device booted. Starting SIM check.");

            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String originalSimSerial = prefs.getString(SIM_SERIAL_KEY, null);
            String emergencyNumber = prefs.getString(EMERGENCY_NUMBER_KEY, null);

            // Only proceed if the user has configured the app (i.e., saved the SIM serial and number)
            if (originalSimSerial == null || emergencyNumber == null) {
                Log.i(TAG, "App not fully configured. Skipping SIM change check.");
                return;
            }

            try {
                TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
                String currentSimSerial = tm.getSimSerialNumber();

                // Check if the current SIM serial is different from the original saved one
                if (currentSimSerial != null && !currentSimSerial.equals(originalSimSerial)) {
                    Log.w(TAG, "SIM Change Detected! Original: " + originalSimSerial + ", Current: " + currentSimSerial);

                    String alertMessage = "SIM CHANGE ALERT: Unauthorized SIM detected in your phone (Zeronet Control).";

                    // Attempt to get the new SIM's number (might be null depending on carrier/OS)
                    String newLineNumber = tm.getLine1Number();
                    if (newLineNumber != null && !newLineNumber.isEmpty()) {
                        alertMessage += " New number (if available): " + newLineNumber;
                    }

                    // Use SmsManager to send alert to the emergency contact
                    SmsManager smsManager = SmsManager.getDefault();
                    smsManager.sendTextMessage(emergencyNumber, null, alertMessage, null, null);
                    Log.i(TAG, "SIM change alert SMS sent to: " + emergencyNumber);
                } else {
                    Log.i(TAG, "SIM is the same or not detected. No alert sent.");
                }
            } catch (SecurityException e) {
                Log.e(TAG, "SecurityException: READ_PHONE_STATE permission denied for TelephonyManager.", e);
            } catch (Exception e) {
                Log.e(TAG, "Error during SIM check: " + e.getMessage(), e);
            }
        }
    }
}
