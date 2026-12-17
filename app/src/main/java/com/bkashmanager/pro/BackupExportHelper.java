package com.bkashmanager.pro;

import android.content.Context;
import android.os.Environment;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BackupExportHelper {

    private static File getBackupFolder(Context context) {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File folder = new File(downloads, "bKashManagerBackups");
        if (!folder.exists() && !folder.mkdirs()) {
            return context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        }
        return folder;
    }

    public static File exportJsonBackup(Context context, PrefsManager prefs) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File folder = getBackupFolder(context);
        File outFile = new File(folder, "bkash_backup_" + stamp + ".json");
        String jsonText = prefs.exportAllAsJson().toString(2);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(jsonText.getBytes(StandardCharsets.UTF_8));
        }
        prefs.addLog("EXPORT_BACKUP", "System", "JSON exported: " + outFile.getName(), stamp);
        return outFile;
    }

    public static File exportCsvStatement(Context context, PrefsManager prefs) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File folder = getBackupFolder(context);
        File outFile = new File(folder, "bkash_statement_" + stamp + ".csv");

        StringBuilder csv = new StringBuilder();
        csv.append("Name,Mobile,Method,Lenden,Paid,Due,Date\n");

        JSONArray users = prefs.getUsers();
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u == null) continue;
            double lenden = u.optDouble("lenden", 0.0);
            double paid = u.optDouble("paid", 0.0);
            double due = Math.max(0.0, lenden - paid);
            csv.append(escapeCsv(u.optString("name", ""))).append(",")
                    .append(escapeCsv(u.optString("mobile", ""))).append(",")
                    .append(escapeCsv(u.optString("method", "bKash"))).append(",")
                    .append(String.format(Locale.US, "%.2f", lenden)).append(",")
                    .append(String.format(Locale.US, "%.2f", paid)).append(",")
                    .append(String.format(Locale.US, "%.2f", due)).append(",")
                    .append(escapeCsv(u.optString("date", ""))).append("\n");
        }

        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(csv.toString().getBytes(StandardCharsets.UTF_8));
        }
        prefs.addLog("EXPORT_CSV", "System", "CSV exported: " + outFile.getName(), stamp);
        return outFile;
    }

    private static String escapeCsv(String raw) {
        String safe = raw == null ? "" : raw.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }
}
