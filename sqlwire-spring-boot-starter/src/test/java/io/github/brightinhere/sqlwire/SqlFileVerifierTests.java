package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

class SqlFileVerifierTests {

	interface BrokenRepository extends Repository<Order, Long> {

		@SqlFile("/sql/broken/column.sql")
		Order unknownColumn(@Param("id") long id);

		@Modifying
		@SqlFile("/sql/broken/table.sql")
		int unknownTable(@Param("total") int total);

		@SqlFile("/sql/broken/fine.sql")
		Order fine(@Param("id") long id);
	}

	interface PlainRepository extends Repository<Order, Long> {
		Order findById(long id);
	}

	@Configuration
	@EntityScan(basePackageClasses = Order.class)
	@EnableJpaRepositories(considerNestedRepositories = true, includeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE,
			classes = BrokenRepository.class), excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE,
			classes = { OrderRepository.class, PlainRepository.class, SqlFileValidationTests.MissingFile.class,
					SqlFileValidationTests.MissingCountFile.class, SqlFileValidationTests.WrongSuffix.class }))
	static class BrokenConfiguration {
	}

	@Configuration
	@EntityScan(basePackageClasses = Order.class)
	@EnableJpaRepositories(considerNestedRepositories = true, excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE,
			classes = { OrderRepository.class, BrokenRepository.class, SqlFileValidationTests.MissingFile.class,
					SqlFileValidationTests.MissingCountFile.class, SqlFileValidationTests.WrongSuffix.class }))
	static class PlainConfiguration {
	}

	@ParameterizedTest
	@ValueSource(strings = { "mysql", "postgres" })
	void listsEveryBrokenFile(String database) {
		try (JdbcDatabaseContainer<?> container = start(database)) {
			runner(container).withUserConfiguration(BrokenConfiguration.class)
					.run(context -> assertThatThrownBy(() -> SqlFileVerifier.verify(context))
							.isInstanceOf(AssertionError.class)
							.hasMessageContaining("BrokenRepository.unknownColumn (/sql/broken/column.sql): ")
							.hasMessageContaining("custmer")
							.hasMessageContaining("BrokenRepository.unknownTable (/sql/broken/table.sql): ")
							.hasMessageContaining("ordrs")
							.hasMessageNotContaining("fine.sql"));
		}
	}

	@Test
	void failsWhenThereIsNothingToCheck() {
		try (JdbcDatabaseContainer<?> container = start("postgres")) {
			runner(container).withUserConfiguration(PlainConfiguration.class)
					.run(context -> assertThatThrownBy(() -> SqlFileVerifier.verify(context))
							.hasMessageContaining("No repository methods"));
		}
	}

	private static JdbcDatabaseContainer<?> start(String database) {
		JdbcDatabaseContainer<?> container = database.equals("mysql") ? new MySQLContainer("mysql:8.4")
				: new PostgreSQLContainer("postgres:17-alpine");
		container.start();
		return container;
	}

	private static ApplicationContextRunner runner(JdbcDatabaseContainer<?> container) {
		return new ApplicationContextRunner()
				.withConfiguration(AutoConfigurations.of(DataSourceAutoConfiguration.class,
						HibernateJpaAutoConfiguration.class, DataJpaRepositoriesAutoConfiguration.class,
						SqlFileAutoConfiguration.class))
				.withPropertyValues("spring.jpa.hibernate.ddl-auto=create",
						"spring.datasource.url=" + container.getJdbcUrl(),
						"spring.datasource.username=" + container.getUsername(),
						"spring.datasource.password=" + container.getPassword());
	}
}
