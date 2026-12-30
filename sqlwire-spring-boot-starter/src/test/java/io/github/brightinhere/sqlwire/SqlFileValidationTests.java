package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactoryBean;
import org.springframework.data.repository.Repository;

class SqlFileValidationTests {

	private final SqlFileBeanPostProcessor processor = new SqlFileBeanPostProcessor(new DefaultResourceLoader());

	interface MissingFile extends Repository<Order, Long> {
		@SqlFile("sql/nope.sql")
		Order find();
	}

	interface MissingCountFile extends Repository<Order, Long> {
		@SqlFile(value = "/sql/orders/find-large.sql", countFile = "/sql/nope.sql")
		Order find();
	}

	interface WrongSuffix extends Repository<Order, Long> {
		@SqlFile("sql/orders/find-large")
		Order find();
	}

	@Test
	void acceptsExistingFiles() {
		var factory = new JpaRepositoryFactoryBean<>(OrderRepository.class);
		assertThat(processor.postProcessBeforeInitialization(factory, "orders")).isSameAs(factory);
	}

	@Test
	void namesTheMethodWhenAFileIsMissing() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(MissingFile.class), "missing"))
				.hasMessageContaining("'sql/nope.sql' used by MissingFile.find was not found on the classpath");
	}

	@Test
	void namesTheMethodWhenACountFileIsMissing() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(MissingCountFile.class), "missing"))
				.hasMessageContaining("'/sql/nope.sql' used by MissingCountFile.find was not found");
	}

	@Test
	void rejectsOtherSuffixes() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(WrongSuffix.class), "wrong"))
				.hasMessageContaining("must end in '.sql'");
	}
}
