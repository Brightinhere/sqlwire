package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/** Web applications resolve plain resource paths against the servlet context, not the classpath. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SqlFileWebApplicationTests {

	@Container
	@ServiceConnection
	static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

	@Autowired
	OrderRepository orders;

	@Test
	void readsFilesFromTheClasspath() {
		orders.save(new Order("ada", 50));
		assertThat(orders.findLarge(20)).hasSize(1);
		assertThat(orders.customerTotalRecords()).hasSize(1);
	}
}
