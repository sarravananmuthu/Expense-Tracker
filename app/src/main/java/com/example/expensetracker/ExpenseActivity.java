package com.example.expensetracker;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "expense_alerts_high";
    private EditText descInput, amountInput;
    private Spinner categorySpinner, filterSpinner;
    private MaterialButton btnAddExpense;
    private TextView totalSpendingText, expenseCountText, noExpensesText;
    private RecyclerView expensesRecyclerView;
    private ExpenseAdapter adapter;
    private ImageView settingsBtn;
    
    private final String[] categories = {
            "Food & Dining", "Transportation", "Shopping", 
            "Entertainment", "Bills & Utilities", "Healthcare", "Other"
    };

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Toast.makeText(this, "Notification permission granted", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Notification permission denied. Alerts will not show in notification bar.", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense);

        initViews();
        setupSpinners();
        setupRecyclerView();
        createNotificationChannel();
        initializeLimits();
        checkNotificationPermission();

        btnAddExpense.setOnClickListener(v -> addExpense());
        
        View headerLayout = findViewById(R.id.headerLayout);
        if (headerLayout != null) {
            headerLayout.setOnClickListener(v -> openHistory(v));
        }

        settingsBtn.setOnClickListener(v -> showProfileMenu(v));
    }

    private void showProfileMenu(View v) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        String[] options = {"Settings", "Logout"};
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                openSettings(v);
            } else if (which == 1) {
                logout();
            }
        });
        builder.show();
    }

    private void logout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    Intent intent = new Intent(ExpenseActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void initializeLimits() {
        DataManager dm = DataManager.getInstance();
        dm.setCategoryLimit(this, "Food & Dining", 1000.0);
        dm.setCategoryLimit(this, "Transportation", 500.0);
        dm.setCategoryLimit(this, "Shopping", 800.0);
        dm.setCategoryLimit(this, "Entertainment", 300.0);
        dm.setCategoryLimit(this, "Bills & Utilities", 1500.0);
        dm.setCategoryLimit(this, "Healthcare", 2000.0);
        dm.setCategoryLimit(this, "Other", 200.0);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Expense Alerts";
            String description = "Notifications for budget limit exceeds";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void showLimitDialog(String category) {
        new AlertDialog.Builder(this)
                .setTitle("⚠️ Budget Exceeded")
                .setMessage("You have exceeded your limit for " + category + "!")
                .setPositiveButton("OK", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void sendLimitNotification(String category) {
        Intent intent = new Intent(this, ExpenseActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_history) 
                .setContentTitle("Budget Alert")
                .setContentText("You've exceeded your limit for " + category + "!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(1, builder.build());
        }
    }

    private void initViews() {
        descInput = findViewById(R.id.descInput);
        amountInput = findViewById(R.id.amountInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        filterSpinner = findViewById(R.id.filterSpinner);
        btnAddExpense = findViewById(R.id.btnAddExpense);
        totalSpendingText = findViewById(R.id.totalSpendingText);
        expenseCountText = findViewById(R.id.expenseCountText);
        noExpensesText = findViewById(R.id.noExpensesText);
        expensesRecyclerView = findViewById(R.id.expensesRecyclerView);
        settingsBtn = findViewById(R.id.settings_btn);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    private void setupSpinners() {
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        categorySpinner.setAdapter(catAdapter);

        List<String> filterOptions = new ArrayList<>();
        filterOptions.add("All Categories");
        for (String cat : categories) filterOptions.add(cat);

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, filterOptions);
        filterSpinner.setAdapter(filterAdapter);

        filterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterExpenses(filterOptions.get(position));
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupRecyclerView() {
        adapter = new ExpenseAdapter(new ArrayList<>());
        expensesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        expensesRecyclerView.setAdapter(adapter);
    }

    private void addExpense() {
        String desc = descInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();

        if (desc.isEmpty() || amountStr.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            Expense expense = new Expense(desc, amount, category);
            DataManager.getInstance().addExpense(expense);

            // Check for category limit
            double limit = DataManager.getInstance().getCategoryLimit(this, category);
            double currentTotal = DataManager.getInstance().getTotalSpentInCategory(category);
            
            if (limit > 0 && currentTotal > limit) {
                showLimitDialog(category); 
                sendLimitNotification(category);
            }

            descInput.setText("");
            amountInput.setText("");
            
            updateUI();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUI() {
        filterExpenses(filterSpinner.getSelectedItem().toString());
        updateSummary();
    }

    private void filterExpenses(String category) {
        List<Expense> allExpenses = DataManager.getInstance().getAllExpenses();
        List<Expense> filteredList = new ArrayList<>();
        if (category.equals("All Categories")) {
            filteredList.addAll(allExpenses);
        } else {
            for (Expense e : allExpenses) {
                if (e.getCategory().equals(category)) {
                    filteredList.add(e);
                }
            }
        }

        adapter.updateData(filteredList);
        
        if (filteredList.isEmpty()) {
            expensesRecyclerView.setVisibility(View.GONE);
            noExpensesText.setVisibility(View.VISIBLE);
        } else {
            expensesRecyclerView.setVisibility(View.VISIBLE);
            noExpensesText.setVisibility(View.GONE);
        }
    }

    private void updateSummary() {
        List<Expense> allExpenses = DataManager.getInstance().getAllExpenses();
        double total = 0;
        for (Expense e : allExpenses) {
            total += e.getAmount();
        }
        totalSpendingText.setText(String.format(Locale.getDefault(), "$%.2f", total));
        expenseCountText.setText(allExpenses.size() + " expenses");
    }
    
    public void openHistory(View v) {
        startActivity(new Intent(this, HistoryActivity.class));
    }
    
    public void openSettings(View v) {
        startActivity(new Intent(this, SettingsActivity.class));
    }
}