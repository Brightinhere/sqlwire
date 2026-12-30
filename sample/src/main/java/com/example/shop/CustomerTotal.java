package com.example.shop;

/** Getters match the column names in {@code customer-totals.sql}. */
public interface CustomerTotal {

	String getCustomer();

	int getSpent();

	int getPercentage();
}
