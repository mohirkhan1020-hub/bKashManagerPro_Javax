package com.bkashmanager.pro;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_screen);

        PrefsManager prefs = new PrefsManager(this);
        ListView listView = findViewById(R.id.listViewItems);
        JSONArray txs = prefs.getTransactions();
        List<String> rows = new ArrayList<>();

        for (int i = 0; i < txs.length(); i++) {
            JSONObject t = txs.optJSONObject(i);
            if (t != null) {
                rows.add(String.format(Locale.getDefault(), "%s | %s (%s) | ৳%.2f",
                        t.optString("date"), t.optString("userName"), t.optString("method"), t.optDouble("amount")));
            }
        }
        listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
    }
}
