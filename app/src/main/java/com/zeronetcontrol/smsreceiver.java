package com.zeronetcontrol;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;
import android.telephony.SmsManager;

// This BroadcastReceiver listens for incoming SMS messages.
// It acts as the secure authentication gateway for remote commands.
public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";
    private static final String PREFS_NAME = "MyHelperPrefs";
    private static final String KEY_SECRET_CODE = "SecretCode";

    // Command structure example: $$1234 LOCK
    // This prefix is unique and unlikely to be used by other apps.
    private final String COMMAND_PREFIX = "$$";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Ensure the intent is indeed for a received SMS
        if (intent.getAction() != null && intent.getAction().equals("android.provider.Telephony.SMS_RECEIVED")) {

            // 1. Retrieve the saved secret code from SharedPreferences
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            // Default to a placeholder if user hasn't configured it yet (though configuration is mandatory)
            String savedSecretCode = prefs.getString(KEY_SECRET_CODE, "0000");
            String fullPrefix = COMMAND_PREFIX + savedSecretCode;

            Bundle bundle = intent.getExtras();
            if (bundle != null) {
                // Retrieve the SMS PDUs
                Object[] pdus = (Object[]) bundle.get("pdus");
                if (pdus != null && pdus.length > 0) {

                    // Assuming a single message part for simplicity
                    SmsMessage message = SmsMessage.createFromPdu((byte[]) pdus[0]);
                    String senderNumber = message.getOriginatingAddress();
                    String messageBody = message.getMessageBody().trim();

                    Log.d(TAG, "Received SMS from " + senderNumber + ": " + messageBody);

                    // 2. Check for the full authenticated prefix
                    if (messageBody.toUpperCase().startsWith(fullPrefix)) {

                        // --- Authentication successful ---
                        // IMPORTANT: Stop the SMS from reaching the default SMS app for security
                        abortBroadcast();

                        // 3. Extract the actual command (e.g., LOCK, LOCATE, GETCONTACT John Doe)
                        String command = messageBody.substring(fullPrefix.length()).trim();

                        Log.d(TAG, "Authenticated command received: " + command);

                        // 4. Dispatch the command to the Command Execution Service
                        Intent serviceIntent = new Intent(context, CommandExecutionService.class);
                        serviceIntent.putExtra("command", command);
                        serviceIntent.putExtra("sender", senderNumber);

                        context.startService(serviceIntent);

                    } else if (messageBody.toUpperCase().startsWith(COMMAND_PREFIX)) {
                        // Received command prefix but incorrect code
                        sendSmsResponse(senderNumber, "Authentication Failed.", context);
                        Log.w(TAG, "Authentication failed for sender: " + senderNumber);
                    }
                }
            }
        }
    }

    // Utility function to send simple response back (used for failed authentication)
    private void sendSmsResponse(String destinationAddress, String message, Context context) {
        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(destinationAddress, null, message, null, null);
        } catch (Exception e) {
            Log.e(TAG, "Failed to send SMS response: " + e.getMessage());
        }
    }
}


