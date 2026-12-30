package io.github.brightinhere.sqlwire;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ResourceLoader;
import org.springframework.data.jpa.repository.JpaRepository;

/** Enables {@link SqlFile} and {@link JpqlFile} on Spring Data JPA repositories. */
@AutoConfiguration
@ConditionalOnClass(JpaRepository.class)
public class SqlFileAutoConfiguration {

	@Bean
	static SqlFileBeanPostProcessor sqlFileBeanPostProcessor(ResourceLoader resourceLoader) {
		return new SqlFileBeanPostProcessor(resourceLoader);
	}
}
