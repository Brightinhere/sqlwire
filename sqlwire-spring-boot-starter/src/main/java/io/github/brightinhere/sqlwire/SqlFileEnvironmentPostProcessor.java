package io.github.brightinhere.sqlwire;

import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Turns off Spring Data JPA's build-time repository generation unless the application sets the property itself.
 *
 * <p>The generator does not know about {@link SqlFile} and {@link JpqlFile}. It would derive a query from the method name instead, so a
 * method such as {@code findByCustomer} would silently ignore its file.
 */
class SqlFileEnvironmentPostProcessor implements EnvironmentPostProcessor {

	static final String AOT_REPOSITORIES = "spring.aot.jpa.repositories.enabled";

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		environment.getPropertySources()
				.addLast(new MapPropertySource("sqlFileDefaults", Map.of(AOT_REPOSITORIES, "false")));
	}
}
