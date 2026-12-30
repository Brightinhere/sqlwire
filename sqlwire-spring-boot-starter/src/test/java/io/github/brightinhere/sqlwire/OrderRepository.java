package io.github.brightinhere.sqlwire;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OrderRepository extends JpaRepository<Order, Long> {

	@SqlFile("sql/orders/find-large.sql")
	List<Order> findLarge(@Param("minimum") int minimum);

	@SqlFile("sql/orders/find-large.sql")
	Page<Order> findLargePaged(@Param("minimum") int minimum, Pageable pageable);

	@SqlFile("/sql/orders/customer-totals.sql")
	Page<CustomerTotal> customerTotals(Pageable pageable);

	@SqlFile("/sql/orders/customer-totals.sql")
	List<CustomerTotalRecord> customerTotalRecords();

	@SqlFile(value = "/sql/orders/customer-totals.sql", countFile = "/sql/orders/count-fixed.sql")
	Page<CustomerTotal> customerTotalsWithCountFile(Pageable pageable);

	@SqlFile("/sql/orders/search.sql")
	List<Order> search(@Param("text") String text, @Param("customers") List<String> customers,
			@Param("days") int days);

	@JpqlFile("/jpql/orders/find-large.jpql")
	List<Order> jpql(@Param("minimum") int minimum, Sort sort);

	@JpqlFile("/jpql/orders/find-large.jpql")
	Page<Order> jpqlPaged(@Param("minimum") int minimum, Pageable pageable);

	@JpqlFile("/jpql/orders/find-all.jpql")
	Page<Order> jpqlPagedWithSiblingCount(Pageable pageable);

	@JpqlFile(value = "/jpql/orders/find-large.jpql", countFile = "/jpql/orders/find-all.count.jpql")
	Page<Order> jpqlPagedWithCountFile(@Param("minimum") int minimum, Pageable pageable);

	@Modifying
	@SqlFile("sql/orders/raise-totals.sql")
	int raiseTotals(@Param("amount") int amount);

	@Query("select o from Order o where o.customer = ?1")
	List<Order> inlineQuery(String customer);

	List<Order> fromPropertiesFile(String customer);

	List<Order> findByCustomer(String customer);

	interface CustomerTotal {
		String getCustomer();

		long getTotal();
	}

	record CustomerTotalRecord(String customer, java.math.BigDecimal total) {
	}
}
