package com.zeronetcontrol;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ZeronetMainActivity";

    // SharedPreferences Keys
    private static final String PREFS_NAME = "MyHelperPrefs";
    private static final String KEY_SECRET_CODE = "SecretCode";
    private static final String KEY_EMERGENCY_NUMBER = "EmergencyNumber";
    private static final String KEY_SIM_SERIAL = "OriginalSimSerial";

    private static final int PERMISSION_REQUEST_CODE = 1001;
    private static final int DEVICE_ADMIN_REQUEST_CODE = 1002;

    // UI Elements
    private EditText etSecretCode, etEmergencyNumber;
    private TextView tvStatusAdmin, tvStatusSim;
    private Button btnActivateAdmin, btnSaveConfig;

    // Permissions needed for all features
    private final String[] DANGEROUS_PERMISSIONS = new String[]{
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_STATE // Needed for TelephonyManager
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // NOTE: You must create a layout file named 'activity_main.xml' 
        // with EditTexts for 'et_secret_code' and 'et_emergency_number'
        // and Buttons/TextViews for statuses.
        setContentView(R.layout.activity_main);

        // 1. Initialize UI components (assuming IDs from layout)
        etSecretCode = findViewById(R.id.et_secret_code);
        etEmergencyNumber = findViewById(R.id.et_emergency_number);
        tvStatusAdmin = findViewById(R.id.tv_status_admin);
        tvStatusSim = findViewById(R.id.tv_status_sim);
        btnActivateAdmin = findViewById(R.id.btn_activate_admin);
        btnSaveConfig = findViewById(R.id.btn_save_config);

        // 2. Load existing settings and check status
        loadConfiguration();
        updateAdminStatus();

        // 3. Set Listeners
        btnActivateAdmin.setOnClickListener(v -> promptForDeviceAdmin());
        btnSaveConfig.setOnClickListener(v -> saveConfiguration());

        // 4. Request all necessary runtime permissions on start
        checkAndRequestPermissions();
    }

    // --- CORE LOGIC FUNCTIONS ---

    // Saves user inputs and the device's SIM serial number
    private void saveConfiguration() {
        String code = etSecretCode.getText().toString().trim();
        String number = etEmergencyNumber.getText().toString().trim();

        if (code.isEmpty() || number.isEmpty()) {
            Toast.makeText(this, "Secret Code and Emergency Number are required.", Toast.LENGTH_LONG).show();
            return;
        }

        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();

        // Save user-defined values
        editor.putString(KEY_SECRET_CODE, code);
        editor.putString(KEY_EMERGENCY_NUMBER, number);

        // Save the current SIM serial for SIM change detection
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        String simSerial = tm.getSimSerialNumber();

        if (simSerial != null && !simSerial.isEmpty()) {
            editor.putString(KEY_SIM_SERIAL, simSerial);
            tvStatusSim.setText("SIM Serial Saved: Yes");
            Toast.makeText(this, "Configuration Saved and SIM Registered!", Toast.LENGTH_SHORT).show();
        } else {
            tvStatusSim.setText("SIM Serial Saved: Failed (SIM not detected or permission error)");
            Toast.makeText(this, "Configuration Saved, but SIM registration failed. Check SIM or permissions.", Toast.LENGTH_LONG).show();
        }

        editor.apply();
    }

    // Loads saved configuration into the UI
    private void loadConfiguration() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        String savedCode = prefs.getString(KEY_SECRET_CODE, "");
        String savedNumber = prefs.getString(KEY_EMERGENCY_NUMBER, "");
        boolean simRegistered = prefs.contains(KEY_SIM_SERIAL);

        etSecretCode.setText(savedCode);
        etEmergencyNumber.setText(savedNumber);
        tvStatusSim.setText(simRegistered ? "SIM Serial Saved: Yes" : "SIM Serial Saved: No");
    }

    // Updates the status display for Device Admin
    private void updateAdminStatus() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName componentName = new ComponentName(this, AdminReceiver.class);

        if (dpm.isAdminActive(componentName)) {
            tvStatusAdmin.setText("Device Admin: ACTIVE (Lock enabled)");
            btnActivateAdmin.setText("Admin Active");
            btnActivateAdmin.setEnabled(false);
        } else {
            tvStatusAdmin.setText("Device Admin: INACTIVE (Remote lock NOT functional)");
            btnActivateAdmin.setText("Activate Admin");
            btnActivateAdmin.setEnabled(true);
        }
    }

    // --- DEVICE ADMIN LOGIC ---

    private void promptForDeviceAdmin() {
        ComponentName componentName = new ComponentName(this, AdminReceiver.class);
        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);

        intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName);
        intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Zeronet Control requires Device Admin to execute remote LOCK and WIPE commands.");

        startActivityForResult(intent, DEVICE_ADMIN_REQUEST_CODE);
    }

    // --- PERMISSION LOGIC ---

    private void checkAndRequestPermissions() {
        List<String> listPermissionsNeeded = new ArrayList<>();

        for (String perm : DANGEROUS_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                listPermissionsNeeded.add(perm);
            }
        }

        if (!listPermissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    listPermissionsNeeded.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        }
    }

    // --- ACTIVITY RESULT HANDLERS ---

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == DEVICE_ADMIN_REQUEST_CODE) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, "Device Admin Activated successfully.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Device Admin denied. Remote lock features will not work.", Toast.LENGTH_LONG).show();
            }
            updateAdminStatus(); // Update UI regardless of result
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                Toast.makeText(this, "All security permissions granted.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Some crucial permissions denied. Remote functions may fail.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
