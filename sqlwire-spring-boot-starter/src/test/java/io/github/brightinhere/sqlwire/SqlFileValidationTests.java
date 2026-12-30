package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactoryBean;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.core.support.PropertiesBasedNamedQueries;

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

	interface SqlInJpqlFile extends Repository<Order, Long> {
		@JpqlFile("/sql/orders/find-large.sql")
		Order find();
	}

	interface MissingJpqlFile extends Repository<Order, Long> {
		@JpqlFile("/jpql/nope.jpql")
		Order find();
	}

	interface BothLanguages extends Repository<Order, Long> {
		@SqlFile("/sql/orders/find-large.sql")
		@JpqlFile("/jpql/orders/find-large.jpql")
		Order find();
	}

	interface TwoQueries extends Repository<Order, Long> {
		@SqlFile("/sql/orders/find-large.sql")
		@Query("select o from Order o")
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
	void rejectsASecondQueryAnnotation() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(TwoQueries.class), "two"))
				.hasMessageContaining("used by TwoQueries.find could be ignored");
	}

	@Test
	void validatesJpqlFiles() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(SqlInJpqlFile.class), "jpql")).hasMessageContaining("must end in '.jpql'");
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(MissingJpqlFile.class), "jpql"))
				.hasMessageContaining("'/jpql/nope.jpql' used by MissingJpqlFile.find was not found");
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(BothLanguages.class), "jpql")).hasMessageContaining("could be ignored");
	}

	@Test
	void namesFilesWithoutAQuery() {
		var files = new SqlFileNamedQueries(PropertiesBasedNamedQueries.EMPTY, new DefaultResourceLoader());
		assertThatThrownBy(() -> files.getQuery("/sql/broken/only-a-comment.sql"))
				.hasMessage("Query file '/sql/broken/only-a-comment.sql' does not contain a query");
	}

	@Test
	void rejectsOtherSuffixes() {
		assertThatThrownBy(() -> processor.postProcessBeforeInitialization(
				new JpaRepositoryFactoryBean<>(WrongSuffix.class), "wrong"))
				.hasMessageContaining("must end in '.sql'");
	}
}
