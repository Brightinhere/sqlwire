package com.example.shop;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import io.github.brightinhere.sqlwire.JpqlFile;
import io.github.brightinhere.sqlwire.SqlFile;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

	/** SQL returning entities. */
	@SqlFile("/sql/orders/find-large.sql")
	List<Purchase> findLarge(@Param("minimum") int minimum);

	/** SQL returning a page of projections. Its count query is in {@code customer-totals.count.sql}. */
	@SqlFile("/sql/orders/customer-totals.sql")
	Page<CustomerTotal> findCustomerTotals(Pageable pageable);

	/** SQL that changes data, returning the number of updated rows. */
	@Transactional
	@Modifying(clearAutomatically = true)
	@SqlFile("/sql/orders/apply-discount.sql")
	int applyDiscount(@Param("minimum") int minimum, @Param("discount") int discount);

	/** JPQL returning entities. It queries the {@code Purchase} class, not the {@code purchase} table. */
	@JpqlFile("/jpql/orders/find-by-customer.jpql")
	List<Purchase> findByCustomerName(@Param("customer") String customer);

	/**
	 * JPQL with an optional filter: pass {@code null} to search all customers. Sorted and paged by the caller, with a
	 * derived count query.
	 */
	@JpqlFile("/jpql/orders/search.jpql")
	Page<Purchase> search(@Param("customer") String customer, @Param("minimum") int minimum, Pageable pageable);

	/** JPQL returning records. */
	@JpqlFile("/jpql/orders/customer-stats.jpql")
	List<CustomerStats> findCustomerStats();

	/** Queries derived from the method name keep working next to the files. */
	long countByCustomer(String customer);
}
