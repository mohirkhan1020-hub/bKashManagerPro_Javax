package com.bkashmanager.pro;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_screen);

        PrefsManager prefs = new PrefsManager(this);
        ListView listView = findViewById(R.id.listViewItems);
        JSONArray logs = prefs.getLogs();
        List<String> rows = new ArrayList<>();

        for (int i = 0; i < logs.length(); i++) {
            JSONObject l = logs.optJSONObject(i);
            if (l != null) {
                rows.add(l.optString("action") + " - " + l.optString("userName") + "\n" + l.optString("detail"));
            }
        }
        listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
    }
}
