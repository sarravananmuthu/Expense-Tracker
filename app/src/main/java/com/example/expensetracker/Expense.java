package com.example.expensetracker;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Expense {
    private String id;
    private String description;
    private double amount;
    private String category;
    private long timestamp;

    public Expense(String description, double amount, String category) {
        this.id = java.util.UUID.randomUUID().toString();
        this.description = description;
        this.amount = amount;
        this.category = category;
        this.timestamp = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public long getTimestamp() { return timestamp; }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}