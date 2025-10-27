package com.zeronetcontrol;

import android.app.Service;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.IBinder;
import android.provider.ContactsContract;
import android.telephony.SmsManager;
import android.util.Log;
import android.Manifest;
import android.database.Cursor;
import android.content.pm.PackageManager;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.List;

// This service executes authenticated commands received by the SmsReceiver.
// It performs long-running tasks like GPS lookup and device administration.
public class CommandExecutionService extends Service {

    private static final String TAG = "CommandExecService";
    private String senderNumber; // The number to send the response back to

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not using binding for this service
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "Service Started. Executing command...");

        if (intent == null || !intent.hasExtra("command") || !intent.hasExtra("sender")) {
            Log.e(TAG, "Intent is null or missing command/sender data.");
            stopSelf();
            return START_NOT_STICKY;
        }

        // Retrieve command details passed from SmsReceiver
        String command = intent.getStringExtra("command").toUpperCase().trim();
        senderNumber = intent.getStringExtra("sender");
        String response = "Error: Unknown command or execution failed.";

        // Split command and argument (e.g., GETCONTACT John Doe)
        String[] parts = command.split("\\s+", 2);
        String action = parts[0];
        String argument = parts.length > 1 ? parts[1] : "";

        switch (action) {
            case "LOCK":
                response = executeLock();
                sendSmsResponse(senderNumber, response);
                stopSelf();
                break;
            case "LOCATE":
                // Location is asynchronous and stops the service inside its method
                executeLocation();
                break;
            case "GETCONTACT":
                response = executeGetContact(argument);
                sendSmsResponse(senderNumber, response);
                stopSelf();
                break;
            case "RING": // Sets ringer to normal (LOUD) and max volume
                response = executeChangeRingerMode(AudioManager.RINGER_MODE_NORMAL);
                sendSmsResponse(senderNumber, response);
                stopSelf();
                break;
            case "SILENT": // Sets ringer to silent
                response = executeChangeRingerMode(AudioManager.RINGER_MODE_SILENT);
                sendSmsResponse(senderNumber, response);
                stopSelf();
                break;
            default:
                sendSmsResponse(senderNumber, response);
                stopSelf();
                break;
        }

        // Return START_NOT_STICKY as the service will be explicitly stopped
        return START_NOT_STICKY;
    }

    // --- 1. DEVICE ADMINISTRATION (LOCK) ---
    private String executeLock() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName adminComponent = new ComponentName(this, AdminReceiver.class);

        if (dpm.isAdminActive(adminComponent)) {
            // Locks the screen immediately
            dpm.lockNow();
            return "SUCCESS: Device locked successfully.";
        } else {
            Log.e(TAG, "Device Admin access required for locking.");
            return "ERROR: Device Admin access is not enabled. Cannot lock.";
        }
    }

    // --- 2. LOCATION RETRIEVAL (LOCATE) ---
    private void executeLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            sendSmsResponse(senderNumber, "ERROR: Location permission denied.");
            stopSelf();
            return;
        }

        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        Location location = null;
        try {
            // Iterate through all enabled providers to get the best and most recent location
            List<String> providers = lm.getProviders(true);
            for (String provider : providers) {
                // Must check permissions again for getLastKnownLocation (Android requirement)
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

                    Location lastKnownLocation = lm.getLastKnownLocation(provider);
                    if (lastKnownLocation != null) {
                        // Use the most recent location found across all providers
                        if (location == null || lastKnownLocation.getTime() > location.getTime()) {
                            location = lastKnownLocation;
                        }
                    }
                }
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Location permission issue: " + e.getMessage());
        }

        String response;
        if (location != null) {
            double latitude = location.getLatitude();
            double longitude = location.getLongitude();
            String locationUrl = "http://maps.google.com/maps?q=" + latitude + "," + longitude;
            response = "LOCATION: Lat: " + latitude + ", Lon: " + longitude + ". Link: " + locationUrl;
        } else {
            response = "ERROR: Could not get current GPS location.";
        }

        sendSmsResponse(senderNumber, response);
        stopSelf(); // Stop service after sending location
    }

    // --- 3. DATA RETRIEVAL (GETCONTACT) ---
    private String executeGetContact(String name) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return "ERROR: Contact permission denied.";
        }

        if (name.isEmpty()) {
            return "ERROR: Please provide a contact name (e.g., GETCONTACT John Doe).";
        }

        String contactResult = "CONTACT NOT FOUND: No contact named '" + name + "' found.";
        // Create URI to filter contacts by name
        Uri uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(name));

        // Query the contacts database
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                // Get the contact ID
                String contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID));
                String displayName = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME));

                // Now query for the phone number using the contact ID
                try (Cursor phoneCursor = getContentResolver().query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        null,
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                        new String[]{contactId},
                        null)) {
                    if (phoneCursor != null && phoneCursor.moveToFirst()) {
                        String phoneNumber = phoneCursor.getString(phoneCursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER));
                        contactResult = "CONTACT: " + displayName + " - Phone: " + phoneNumber;
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error reading contacts: " + e.getMessage());
            return "ERROR: Internal error retrieving contact data.";
        }
        return contactResult;
    }

    // --- 4. RINGER MODE CONTROL (RING/SILENT) ---
    private String executeChangeRingerMode(int mode) {
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        // Check if the app is allowed to modify system settings (essential for Android M+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (!audioManager.isStreamMute(AudioManager.STREAM_RING) && !audioManager.isStreamMute(AudioManager.STREAM_NOTIFICATION)) {
                // If you were using a targetSdkVersion >= 23, you would need to check for
                // Settings.System.canWrite(context) and request permission.
                // For a simpler project setup, we assume basic audio changes are permitted.
            }
        }

        String modeName;
        if (mode == AudioManager.RINGER_MODE_NORMAL) {
            modeName = "NORMAL (LOUD)";
            audioManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
            // Set max volume to help user find the device
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING);
            audioManager.setStreamVolume(AudioManager.STREAM_RING, maxVolume, 0);

        } else if (mode == AudioManager.RINGER_MODE_SILENT) {
            modeName = "SILENT";
            audioManager.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        } else {
            return "ERROR: Invalid audio mode specified.";
        }

        return "SUCCESS: Ringer mode changed to " + modeName + ".";
    }

    // --- 5. UTILITY: SEND SMS RESPONSE ---
    private void sendSmsResponse(String destinationAddress, String message) {
        try {
            SmsManager smsManager = SmsManager.getDefault();
            // Since the response might be long (like GPS coordinates), split if necessary
            smsManager.sendTextMessage(destinationAddress, null, message, null, null);
            Log.d(TAG, "SMS Response sent to " + destinationAddress + ": " + message);
        } catch (Exception e) {
            Log.e(TAG, "SMS sending failed: " + e.getMessage());
        }
    }
}


