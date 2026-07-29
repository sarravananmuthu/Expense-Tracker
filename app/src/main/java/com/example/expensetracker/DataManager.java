package com.example.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataManager {
    private static DataManager instance;
    private List<Expense> allExpenses = new ArrayList<>();
    private Map<String, Double> categoryLimits = new HashMap<>();
    private static final String PREFS_NAME = "ExpensePrefs";

    private DataManager() {}

    public static synchronized DataManager getInstance() {
        if (instance == null) {
            instance = new DataManager();
        }
        return instance;
    }

    public List<Expense> getAllExpenses() {
        return allExpenses;
    }

    public void addExpense(Expense expense) {
        allExpenses.add(0, expense);
    }

    public void updateExpense(Expense updatedExpense) {
        for (int i = 0; i < allExpenses.size(); i++) {
            if (allExpenses.get(i).getId().equals(updatedExpense.getId())) {
                allExpenses.set(i, updatedExpense);
                break;
            }
        }
    }

    public void deleteExpense(String expenseId) {
        for (int i = 0; i < allExpenses.size(); i++) {
            if (allExpenses.get(i).getId().equals(expenseId)) {
                allExpenses.remove(i);
                break;
            }
        }
    }

    public void setCategoryLimit(Context context, String category, double limit) {
        categoryLimits.put(category, limit);
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit();
        editor.putFloat("limit_" + category, (float) limit);
        editor.apply();
    }

    public double getCategoryLimit(Context context, String category) {
        if (categoryLimits.containsKey(category)) return categoryLimits.get(category);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        float limit = prefs.getFloat("limit_" + category, 0.0f);
        categoryLimits.put(category, (double) limit);
        return limit;
    }

    public double getTotalSpentInCategory(String category) {
        double total = 0;
        for (Expense e : allExpenses) {
            if (e.getCategory().equals(category)) {
                total += e.getAmount();
            }
        }
        return total;
    }
}