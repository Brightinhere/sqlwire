package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import jakarta.persistence.EntityManager;

@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SqlFileMySqlTests {

	@Container
	@ServiceConnection
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

	@Autowired
	OrderRepository orders;

	@Autowired
	EntityManager entityManager;

	@Autowired
	Environment environment;

	@BeforeEach
	void insertOrders() {
		orders.save(new Order("ada", 10));
		orders.save(new Order("ada", 50));
		orders.save(new Order("bob", 30));
		orders.save(new Order("cy", 20));
		orders.flush();
	}

	@Test
	void bindsParametersAndMapsEntities() {
		assertThat(orders.findLarge(20)).extracting(o -> o.total).containsExactly(50, 30, 20);
	}

	@Test
	void pagesWithDerivedCountQuery() {
		var page = orders.findLargePaged(20, PageRequest.of(1, 2));
		assertThat(page.getContent()).extracting(o -> o.total).containsExactly(20);
		assertThat(page.getTotalElements()).isEqualTo(3);
	}

	@Test
	void pagesWithCountFileAndInterfaceProjection() {
		var page = orders.customerTotals(PageRequest.of(0, 2));
		assertThat(page.getContent()).extracting(t -> t.getCustomer() + "=" + t.getTotal())
				.containsExactly("ada=60", "bob=30");
		assertThat(page.getTotalElements()).isEqualTo(3);
	}

	@Test
	void readsTheCountQueryFromCountFile() {
		assertThat(orders.customerTotalsWithCountFile(PageRequest.of(0, 2)).getTotalElements()).isEqualTo(42);
	}

	@Test
	void supportsWildcardsAndLists() {
		assertThat(orders.search("d", List.of("ada", "bob"), 1)).hasSize(2);
	}

	@Test
	void verifiesFiles(@Autowired ApplicationContext context) {
		long before = orders.count();
		SqlFileVerifier.verify(context);
		assertThat(orders.count()).isEqualTo(before);
	}

	@Test
	void runsJpqlFiles() {
		assertThat(orders.jpql(20, Sort.by("total"))).extracting(o -> o.total).containsExactly(20, 30, 50);
	}

	@Test
	void pagesJpqlWithDerivedSiblingAndExplicitCountQueries() {
		var page = PageRequest.of(0, 1);
		assertThat(orders.jpqlPaged(20, page).getTotalElements()).isEqualTo(3);
		assertThat(orders.jpqlPagedWithSiblingCount(page).getTotalElements()).isEqualTo(104);
		assertThat(orders.jpqlPagedWithCountFile(20, page).getTotalElements()).isEqualTo(104);
	}

	@Test
	void mapsRecords() {
		assertThat(orders.customerTotalRecords()).extracting(t -> t.customer()).containsExactly("ada", "bob", "cy");
	}

	@Test
	void runsModifyingQueries() {
		assertThat(orders.raiseTotals(5)).isEqualTo(4);
		entityManager.clear();
		assertThat(orders.findLarge(0)).extracting(o -> o.total).containsExactly(55, 35, 25, 15);
	}

	@Test
	void leavesOtherQueryStylesAlone() {
		assertThat(orders.inlineQuery("ada")).hasSize(2);
		assertThat(orders.fromPropertiesFile("ada")).hasSize(2);
		assertThat(orders.findByCustomer("ada")).hasSize(2);
	}

	@Test
	void disablesBuildTimeRepositoriesThatWouldIgnoreSqlFiles() {
		assertThat(environment.getProperty(SqlFileEnvironmentPostProcessor.AOT_REPOSITORIES)).isEqualTo("false");
	}
}
