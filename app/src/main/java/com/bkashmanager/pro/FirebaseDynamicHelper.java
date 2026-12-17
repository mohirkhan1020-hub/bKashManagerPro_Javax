package com.bkashmanager.pro;

import android.content.Context;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import org.json.JSONObject;

public class FirebaseDynamicHelper {
    private static final String CUSTOM_APP_NAME = "bKashCustomSyncApp";

    public static boolean initFromPrefs(Context context, PrefsManager prefs) {
        if (!prefs.hasFirebaseConfig()) return false;
        try {
            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setApiKey(prefs.getFbApiKey().trim())
                    .setDatabaseUrl(prefs.getFbDbUrl().trim())
                    .setApplicationId(prefs.getFbAppId().trim())
                    .setProjectId(prefs.getFbProjectId().trim())
                    .build();

            FirebaseApp app;
            try {
                app = FirebaseApp.getInstance(CUSTOM_APP_NAME);
                try {
                    app.delete();
                } catch (Exception ignored) {}
                app = FirebaseApp.initializeApp(context.getApplicationContext(), options, CUSTOM_APP_NAME);
            } catch (IllegalStateException e) {
                app = FirebaseApp.initializeApp(context.getApplicationContext(), options, CUSTOM_APP_NAME);
            }
            DatabaseReference rootRef = FirebaseDatabase.getInstance(app).getReference("bkash_manager_pro");
            JSONObject backup = prefs.exportAllAsJson();
            rootRef.child("latest_sync").setValue(backup.toString());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
