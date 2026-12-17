package com.bkashmanager.pro;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private EditText etApiKey, etDbUrl, etAppId, etProjectId;
    private TextView tvFirebaseStatus;
    private SwitchCompat switchBiometric;

    private final ActivityResultLauncher<String[]> pickBackupFileLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handlePickedBackupUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new PrefsManager(this);
        switchBiometric = findViewById(R.id.switchBiometric);
        etApiKey = findViewById(R.id.etFbApiKey);
        etDbUrl = findViewById(R.id.etFbDbUrl);
        etAppId = findViewById(R.id.etFbAppId);
        etProjectId = findViewById(R.id.etFbProjectId);
        tvFirebaseStatus = findViewById(R.id.tvFirebaseStatus);

        switchBiometric.setChecked(prefs.isBiometricEnabled());
        switchBiometric.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.setBiometricEnabled(isChecked);
            Toast.makeText(this, isChecked ? "Biometric Lock Enabled" : "Biometric Lock Disabled", Toast.LENGTH_SHORT).show();
        });

        etApiKey.setText(prefs.getFbApiKey());
        etDbUrl.setText(prefs.getFbDbUrl());
        etAppId.setText(prefs.getFbAppId());
        etProjectId.setText(prefs.getFbProjectId());
        updateFirebaseStatus();

        Button btnSaveFirebase = findViewById(R.id.btnSaveFirebase);
        btnSaveFirebase.setOnClickListener(v -> {
            prefs.saveFirebaseConfig(
                    etApiKey.getText().toString().trim(),
                    etDbUrl.getText().toString().trim(),
                    etAppId.getText().toString().trim(),
                    etProjectId.getText().toString().trim()
            );
            boolean ok = FirebaseDynamicHelper.initFromPrefs(this, prefs);
            updateFirebaseStatus();
            Toast.makeText(this, ok ? "Firebase Connected & Synced!" : "Firebase Config Saved!", Toast.LENGTH_SHORT).show();
        });

        Button btnExportJson = findViewById(R.id.btnExportJson);
        btnExportJson.setOnClickListener(v -> {
            try {
                File exported = BackupExportHelper.exportJsonBackup(this, prefs);
                Toast.makeText(this, "JSON Exported: " + exported.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        Button btnImportJson = findViewById(R.id.btnImportJson);
        btnImportJson.setOnClickListener(v ->
                pickBackupFileLauncher.launch(new String[]{"application/json", "text/*", "*/*"}));

        Button btnExportCsv = findViewById(R.id.btnExportCsv);
        btnExportCsv.setOnClickListener(v -> {
            try {
                File csvFile = BackupExportHelper.exportCsvStatement(this, prefs);
                Toast.makeText(this, "CSV Exported: " + csvFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "CSV failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        Button btnDeleteAll = findViewById(R.id.btnDeleteAllData);
        btnDeleteAll.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete All Data")
                .setMessage("সব ইউজার, লেনদেন ও লগ মুছে ফেলতে চান?")
                .setPositiveButton("Delete", (d, w) -> {
                    prefs.clearAllData();
                    Toast.makeText(this, "All data cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show());

        Button btnLogout = findViewById(R.id.btnSwitchLogout);
        btnLogout.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void updateFirebaseStatus() {
        tvFirebaseStatus.setText(prefs.hasFirebaseConfig()
                ? "Firebase Connected (Custom Runtime Config Active)"
                : "Firebase Not Set (Offline Mode Active)");
    }

    private void handlePickedBackupUri(Uri uri) {
        if (uri == null) return;
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            prefs.importAllFromJson(sb.toString());
            etApiKey.setText(prefs.getFbApiKey());
            etDbUrl.setText(prefs.getFbDbUrl());
            etAppId.setText(prefs.getFbAppId());
            etProjectId.setText(prefs.getFbProjectId());
            switchBiometric.setChecked(prefs.isBiometricEnabled());
            updateFirebaseStatus();
            Toast.makeText(this, "Backup Imported Successfully!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
