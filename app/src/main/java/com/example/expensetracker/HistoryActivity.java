package com.example.expensetracker;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HistoryActivity extends AppCompatActivity {

    private TextView totalSpentText, transactionsText, avgAmountText;
    private LinearLayout categoryStatsContainer;
    private EditText searchInput;
    private Spinner categorySpinner, sortSpinner;
    private RecyclerView recyclerView;
    private ExpenseAdapter adapter;
    private List<Expense> allExpenses;
    private List<Expense> currentFilteredExpenses = new ArrayList<>();
    private MaterialButtonToggleGroup timeRangeToggleGroup;

    private final String[] categories = {
            "All Categories", "Food & Dining", "Transportation", "Shopping",
            "Entertainment", "Bills & Utilities", "Healthcare", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        refreshData();
        currentFilteredExpenses = new ArrayList<>(allExpenses);

        initViews();
        setupSummary();
        setupCategoryStats();
        setupFilters();
        setupRecyclerView();
        setupTimeRangeFilter();

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
    }

    private void refreshData() {
        allExpenses = DataManager.getInstance().getAllExpenses();
        if (allExpenses == null) allExpenses = new ArrayList<>();
    }

    private void updateAllUI() {
        refreshData();
        applyFilters(); 
    }

    private void initViews() {
        totalSpentText = findViewById(R.id.historyTotalSpent);
        transactionsText = findViewById(R.id.historyTransactions);
        avgAmountText = findViewById(R.id.historyAvgAmount);
        categoryStatsContainer = findViewById(R.id.categoryStatsContainer);
        searchInput = findViewById(R.id.historySearch);
        categorySpinner = findViewById(R.id.historyCategorySpinner);
        sortSpinner = findViewById(R.id.historySortSpinner);
        recyclerView = findViewById(R.id.historyRecyclerView);
        timeRangeToggleGroup = findViewById(R.id.timeRangeToggleGroup);
    }

    private void setupSummary() {
        if (currentFilteredExpenses == null) return;
        
        double total = 0;
        for (Expense e : currentFilteredExpenses) total += e.getAmount();
        
        totalSpentText.setText(String.format(Locale.getDefault(), "$%.2f", total));
        transactionsText.setText(String.valueOf(currentFilteredExpenses.size()));
        
        double avg = currentFilteredExpenses.isEmpty() ? 0 : total / currentFilteredExpenses.size();
        avgAmountText.setText(String.format(Locale.getDefault(), "$%.2f", avg));
    }

    private void setupCategoryStats() {
        if (currentFilteredExpenses == null) return;
        
        categoryStatsContainer.removeAllViews();
        Map<String, Double> categoryTotals = new HashMap<>();
        Map<String, Integer> categoryCounts = new HashMap<>();
        double totalSpent = 0;

        for (Expense e : currentFilteredExpenses) {
            categoryTotals.put(e.getCategory(), categoryTotals.getOrDefault(e.getCategory(), 0.0) + e.getAmount());
            categoryCounts.put(e.getCategory(), categoryCounts.getOrDefault(e.getCategory(), 0) + 1);
            totalSpent += e.getAmount();
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String cat : categoryTotals.keySet()) {
            View statView = inflater.inflate(R.layout.item_category_stat, categoryStatsContainer, false);
            TextView name = statView.findViewById(R.id.statCategoryName);
            TextView amount = statView.findViewById(R.id.statAmount);
            TextView count = statView.findViewById(R.id.statTransactionCount);
            TextView percentText = statView.findViewById(R.id.statPercentage);
            LinearProgressIndicator progress = statView.findViewById(R.id.statProgress);

            double catTotal = categoryTotals.get(cat);
            int catCount = categoryCounts.get(cat);
            double percentage = (totalSpent > 0) ? (catTotal / totalSpent) * 100 : 0;

            name.setText(cat);
            amount.setText(String.format(Locale.getDefault(), "$%.2f", catTotal));
            count.setText(catCount + (catCount == 1 ? " transaction" : " transactions"));
            percentText.setText(String.format(Locale.getDefault(), "%.1f%%", percentage));
            progress.setProgress((int) percentage);

            categoryStatsContainer.addView(statView);
        }
    }

    private void setupFilters() {
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        categorySpinner.setAdapter(catAdapter);

        String[] sortOptions = {"Date [Newest First]", "Date [Oldest First]", "Amount [High to Low]", "Amount [Low to High]"};
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sortOptions);
        sortSpinner.setAdapter(sortAdapter);

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { applyFilters(); }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        categorySpinner.setOnItemSelectedListener(listener);
        sortSpinner.setOnItemSelectedListener(listener);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupTimeRangeFilter() {
        timeRangeToggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                applyFilters();
            }
        });
    }

    private void applyFilters() {
        String query = searchInput.getText().toString().toLowerCase();
        String selectedCat = categorySpinner.getSelectedItem().toString();
        int sortPos = sortSpinner.getSelectedItemPosition();
        int checkedId = timeRangeToggleGroup.getCheckedButtonId();

        List<Expense> filtered = new ArrayList<>();
        
        long now = System.currentTimeMillis();
        Calendar cal = Calendar.getInstance();
        
        for (Expense e : allExpenses) {
            boolean matchesSearch = e.getDescription().toLowerCase().contains(query);
            boolean matchesCat = selectedCat.equals("All Categories") || e.getCategory().equals(selectedCat);
            
            boolean matchesTime = true;
            if (checkedId == R.id.btnWeekly) {
                cal.setTimeInMillis(now);
                cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                matchesTime = e.getTimestamp() >= cal.getTimeInMillis();
            } else if (checkedId == R.id.btnMonthly) {
                cal.setTimeInMillis(now);
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                matchesTime = e.getTimestamp() >= cal.getTimeInMillis();
            }

            if (matchesSearch && matchesCat && matchesTime) filtered.add(e);
        }

        filtered.sort((e1, e2) -> {
            switch (sortPos) {
                case 1: return Long.compare(e1.getTimestamp(), e2.getTimestamp()); // Oldest
                case 2: return Double.compare(e2.getAmount(), e1.getAmount()); // High to Low
                case 3: return Double.compare(e1.getAmount(), e2.getAmount()); // Low to High
                default: return Long.compare(e2.getTimestamp(), e1.getTimestamp()); // Newest
            }
        });

        currentFilteredExpenses = filtered;
        if (adapter != null) {
            adapter.updateData(filtered);
        }
        setupSummary();
        setupCategoryStats();
    }

    private void setupRecyclerView() {
        adapter = new ExpenseAdapter(new ArrayList<>(currentFilteredExpenses));
        adapter.setOnExpenseActionListener(new ExpenseAdapter.OnExpenseActionListener() {
            @Override
            public void onEdit(Expense expense) {
                showEditDialog(expense);
            }

            @Override
            public void onDelete(Expense expense) {
                showDeleteConfirmation(expense);
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void showEditDialog(Expense expense) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_expense, null);
        builder.setView(dialogView);

        EditText editDesc = dialogView.findViewById(R.id.editDescInput);
        EditText editAmount = dialogView.findViewById(R.id.editAmountInput);
        Spinner editCategory = dialogView.findViewById(R.id.editCategorySpinner);

        editDesc.setText(expense.getDescription());
        editAmount.setText(String.valueOf(expense.getAmount()));

        String[] categoryOptions = {
                "Food & Dining", "Transportation", "Shopping", 
                "Entertainment", "Bills & Utilities", "Healthcare", "Other"
        };
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categoryOptions);
        editCategory.setAdapter(catAdapter);
        
        for (int i = 0; i < categoryOptions.length; i++) {
            if (categoryOptions[i].equals(expense.getCategory())) {
                editCategory.setSelection(i);
                break;
            }
        }

        builder.setTitle("Edit Expense")
                .setPositiveButton("Update", (dialog, which) -> {
                    String desc = editDesc.getText().toString().trim();
                    String amountStr = editAmount.getText().toString().trim();
                    String category = editCategory.getSelectedItem().toString();

                    if (!desc.isEmpty() && !amountStr.isEmpty()) {
                        try {
                            double amount = Double.parseDouble(amountStr);
                            expense.setDescription(desc);
                            expense.setAmount(amount);
                            expense.setCategory(category);
                            DataManager.getInstance().updateExpense(expense);
                            updateAllUI();
                            Toast.makeText(HistoryActivity.this, "Expense updated", Toast.LENGTH_SHORT).show();
                        } catch (NumberFormatException e) {
                            Toast.makeText(HistoryActivity.this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteConfirmation(Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Expense")
                .setMessage("Are you sure you want to delete this expense?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    DataManager.getInstance().deleteExpense(expense.getId());
                    updateAllUI();
                    Toast.makeText(HistoryActivity.this, "Expense deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }
}