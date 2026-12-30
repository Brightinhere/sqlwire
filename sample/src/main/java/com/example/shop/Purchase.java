package com.example.shop;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Purchase {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String customer;
	private int total;

	protected Purchase() {
	}

	public Purchase(String customer, int total) {
		this.customer = customer;
		this.total = total;
	}

	public String getCustomer() {
		return customer;
	}

	public int getTotal() {
		return total;
	}

	@Override
	public String toString() {
		return customer + " " + total;
	}
}
