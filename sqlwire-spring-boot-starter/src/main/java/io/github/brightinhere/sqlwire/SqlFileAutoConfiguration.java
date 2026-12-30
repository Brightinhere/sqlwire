package io.github.brightinhere.sqlwire;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ResourceLoader;

/** Enables {@link SqlFile} on Spring Data JPA repositories. */
@AutoConfiguration
public class SqlFileAutoConfiguration {

	@Bean
	static SqlFileBeanPostProcessor sqlFileBeanPostProcessor(ResourceLoader resourceLoader) {
		return new SqlFileBeanPostProcessor(resourceLoader);
	}
}
