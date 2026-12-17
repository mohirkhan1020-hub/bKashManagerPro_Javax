package com.bkashmanager.pro;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PrefsManager {
    private static final String PREF_NAME = "bkash_manager_prefs";
    private static final String KEY_ROLE = "role";
    private static final String KEY_FB_API_KEY = "fb_api_key";
    private static final String KEY_FB_DB_URL = "fb_db_url";
    private static final String KEY_FB_APP_ID = "fb_app_id";
    private static final String KEY_FB_PROJECT_ID = "fb_project_id";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_LIFETIME_TURNOVER = "lifetime_turnover";
    private static final String KEY_USERS_JSON = "users_json";
    private static final String KEY_TX_JSON = "tx_json";
    private static final String KEY_LOGS_JSON = "logs_json";

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setRole(String role) { prefs.edit().putString(KEY_ROLE, role).apply(); }
    public String getRole() { return prefs.getString(KEY_ROLE, "USER"); }
    public boolean isAdmin() { return "ADMIN".equalsIgnoreCase(getRole()); }

    public void setBiometricEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_BIOMETRIC, enabled).apply(); }
    public boolean isBiometricEnabled() { return prefs.getBoolean(KEY_BIOMETRIC, false); }

    public void saveFirebaseConfig(String apiKey, String dbUrl, String appId, String projectId) {
        prefs.edit()
                .putString(KEY_FB_API_KEY, apiKey)
                .putString(KEY_FB_DB_URL, dbUrl)
                .putString(KEY_FB_APP_ID, appId)
                .putString(KEY_FB_PROJECT_ID, projectId)
                .apply();
    }

    public String getFbApiKey() { return prefs.getString(KEY_FB_API_KEY, ""); }
    public String getFbDbUrl() { return prefs.getString(KEY_FB_DB_URL, ""); }
    public String getFbAppId() { return prefs.getString(KEY_FB_APP_ID, ""); }
    public String getFbProjectId() { return prefs.getString(KEY_FB_PROJECT_ID, ""); }

    public boolean hasFirebaseConfig() {
        return !getFbApiKey().isEmpty() && !getFbDbUrl().isEmpty() && !getFbAppId().isEmpty();
    }

    public double getLifetimeTurnover() {
        return Double.longBitsToDouble(prefs.getLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(0.0)));
    }

    public void addLifetimeTurnover(double amount) {
        double updated = getLifetimeTurnover() + Math.abs(amount);
        prefs.edit().putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(updated)).apply();
    }

    public JSONArray getArray(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public void saveArray(String key, JSONArray array) {
        prefs.edit().putString(key, array.toString()).apply();
    }

    public JSONArray getUsers() { return getArray(KEY_USERS_JSON); }
    public void saveUsers(JSONArray arr) { saveArray(KEY_USERS_JSON, arr); }

    public JSONArray getTransactions() { return getArray(KEY_TX_JSON); }
    public void saveTransactions(JSONArray arr) { saveArray(KEY_TX_JSON, arr); }

    public JSONArray getLogs() { return getArray(KEY_LOGS_JSON); }
    public void saveLogs(JSONArray arr) { saveArray(KEY_LOGS_JSON, arr); }

    public void addLog(String action, String userName, String detail, String timeStr) {
        JSONArray logs = getLogs();
        JSONObject item = new JSONObject();
        try {
            item.put("action", action);
            item.put("userName", userName);
            item.put("detail", detail);
            item.put("time", timeStr);
            logs.put(0, item);
            saveLogs(logs);
        } catch (JSONException ignored) {}
    }

    public void addTransaction(String userName, String dateStr, String method, double deltaAmount, String type) {
        JSONArray txs = getTransactions();
        JSONObject item = new JSONObject();
        try {
            item.put("userName", userName);
            item.put("date", dateStr);
            item.put("method", method);
            item.put("amount", deltaAmount);
            item.put("type", type);
            txs.put(0, item);
            saveTransactions(txs);
            addLifetimeTurnover(deltaAmount);
        } catch (JSONException ignored) {}
    }

    public JSONObject exportAllAsJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", "bKash Manager Pro");
        root.put("lifetimeTurnover", getLifetimeTurnover());
        root.put("users", getUsers());
        root.put("transactions", getTransactions());
        root.put("logs", getLogs());
        root.put("firebaseConfig", new JSONObject()
                .put("apiKey", getFbApiKey())
                .put("databaseUrl", getFbDbUrl())
                .put("appId", getFbAppId())
                .put("projectId", getFbProjectId()));
        return root;
    }

    public void importAllFromJson(String jsonString) throws JSONException {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            throw new JSONException("Empty backup content");
        }
        JSONObject root = new JSONObject(jsonString);
        JSONArray importedUsers = root.optJSONArray("users");
        JSONArray importedTx = root.optJSONArray("transactions");
        JSONArray importedLogs = root.optJSONArray("logs");

        if (importedUsers == null && importedTx == null) {
            throw new JSONException("Invalid backup format");
        }

        saveUsers(importedUsers != null ? importedUsers : new JSONArray());
        saveTransactions(importedTx != null ? importedTx : new JSONArray());
        saveLogs(importedLogs != null ? importedLogs : new JSONArray());

        double lt = root.optDouble("lifetimeTurnover", 0.0);
        if (Double.isNaN(lt) || Double.isInfinite(lt) || lt < 0) lt = 0.0;
        prefs.edit().putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(lt)).apply();

        if (root.has("firebaseConfig") && !root.isNull("firebaseConfig")) {
            JSONObject fb = root.optJSONObject("firebaseConfig");
            if (fb != null) {
                saveFirebaseConfig(
                        fb.optString("apiKey", getFbApiKey()),
                        fb.optString("databaseUrl", getFbDbUrl()),
                        fb.optString("appId", getFbAppId()),
                        fb.optString("projectId", getFbProjectId())
                );
            }
        }
        String nowTime = new SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(new Date());
        addLog("IMPORT_BACKUP", "System", "Offline JSON backup imported", nowTime);
    }

    public void clearAllData() {
        prefs.edit()
                .putString(KEY_USERS_JSON, "[]")
                .putString(KEY_TX_JSON, "[]")
                .putString(KEY_LOGS_JSON, "[]")
                .putLong(KEY_LIFETIME_TURNOVER, Double.doubleToLongBits(0.0))
                .apply();
    }
}
