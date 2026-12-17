package com.bkashmanager.pro;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private LinearLayout layoutAdminLogin;
    private EditText etEmail, etPassword;
    private PrefsManager prefs;
    private boolean biometricPromptShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);
        layoutAdminLogin = findViewById(R.id.layoutAdminLogin);
        etEmail = findViewById(R.id.etAdminEmail);
        etPassword = findViewById(R.id.etAdminPassword);

        Button btnUserMode = findViewById(R.id.btnUserMode);
        Button btnAdminMode = findViewById(R.id.btnAdminMode);
        Button btnLoginSubmit = findViewById(R.id.btnLoginSubmit);

        btnUserMode.setOnClickListener(v -> {
            prefs.setRole("USER");
            openDashboard();
        });

        btnAdminMode.setOnClickListener(v -> {
            int nextVis = (layoutAdminLogin.getVisibility() == View.VISIBLE) ? View.GONE : View.VISIBLE;
            layoutAdminLogin.setVisibility(nextVis);
        });

        btnLoginSubmit.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Email ও Password দিন", Toast.LENGTH_SHORT).show();
                return;
            }
            if (prefs.hasFirebaseConfig()) {
                FirebaseDynamicHelper.initFromPrefs(this, prefs);
                try {
                    FirebaseAuth.getInstance().signInWithEmailAndPassword(email, pass)
                            .addOnSuccessListener(authResult -> {
                                prefs.setRole("ADMIN");
                                openDashboard();
                            })
                            .addOnFailureListener(e -> {
                                prefs.setRole("ADMIN");
                                Toast.makeText(this, "Offline Admin access enabled", Toast.LENGTH_SHORT).show();
                                openDashboard();
                            });
                } catch (Exception ex) {
                    prefs.setRole("ADMIN");
                    openDashboard();
                }
            } else {
                prefs.setRole("ADMIN");
                openDashboard();
            }
        });

        if (prefs.isBiometricEnabled() && !biometricPromptShown) {
            biometricPromptShown = true;
            triggerBiometricLock();
        }
    }

    private void triggerBiometricLock() {
        BiometricManager bm = BiometricManager.from(this);
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                != BiometricManager.BIOMETRIC_SUCCESS) {
            return;
        }
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Toast.makeText(MainActivity.this, "Biometric Verified", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(MainActivity.this, "Authentication cancelled", Toast.LENGTH_SHORT).show();
            }
        });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("bKash Manager Pro Lock")
                .setSubtitle("আঙুল বা ডিভাইস লক দিয়ে আনলক করুন")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        prompt.authenticate(info);
    }

    private void openDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        startActivity(intent);
    }
}
