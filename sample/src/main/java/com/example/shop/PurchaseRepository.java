package com.example.shop;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import io.github.brightinhere.sqlwire.SqlFile;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

	@SqlFile("/sql/orders/find-large.sql")
	List<Purchase> findLarge(@Param("minimum") int minimum);
}
