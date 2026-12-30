package io.github.brightinhere.sqlwire;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	String customer;
	int total;

	protected Order() {
	}

	Order(String customer, int total) {
		this.customer = customer;
		this.total = total;
	}
}
