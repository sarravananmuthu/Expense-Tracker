package com.example.expensetracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.HashMap;
import java.util.Map;

public class SettingsActivity extends AppCompatActivity {

    private LinearLayout limitsContainer;
    private MaterialButton btnSaveLimits;
    private Map<String, EditText> limitInputs = new HashMap<>();
    
    private final String[] categories = {
            "Food & Dining", "Transportation", "Shopping", 
            "Entertainment", "Bills & Utilities", "Healthcare", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        limitsContainer = findViewById(R.id.limitsContainer);
        btnSaveLimits = findViewById(R.id.btnSaveLimits);
        findViewById(R.id.settingsBackButton).setOnClickListener(v -> finish());

        populateLimits();

        btnSaveLimits.setOnClickListener(v -> saveLimits());
    }

    private void populateLimits() {
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String category : categories) {
            View view = inflater.inflate(R.layout.item_limit_setting, limitsContainer, false);
            TextView catName = view.findViewById(R.id.limitCategoryName);
            EditText limitInput = view.findViewById(R.id.limitAmountInput);
            
            catName.setText(category);
            double currentLimit = DataManager.getInstance().getCategoryLimit(this, category);
            if (currentLimit > 0) {
                limitInput.setText(String.valueOf(currentLimit));
            }
            
            limitInputs.put(category, limitInput);
            limitsContainer.addView(view);
        }
    }

    private void saveLimits() {
        for (String category : categories) {
            EditText input = limitInputs.get(category);
            String val = input.getText().toString().trim();
            double limit = val.isEmpty() ? 0 : Double.parseDouble(val);
            DataManager.getInstance().setCategoryLimit(this, category, limit);
        }
        Toast.makeText(this, "Limits saved successfully!", Toast.LENGTH_SHORT).show();
        finish();
    }
}