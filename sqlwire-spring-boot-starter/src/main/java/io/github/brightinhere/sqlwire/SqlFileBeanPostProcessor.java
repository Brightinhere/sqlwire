package io.github.brightinhere.sqlwire;

import java.lang.reflect.Method;

import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.io.ResourceLoader;
import org.springframework.data.repository.core.NamedQueries;
import org.springframework.data.repository.core.support.RepositoryFactoryBeanSupport;

/**
 * Teaches Spring Data's {@link NamedQueries} to read {@code .sql} files, and checks each repository's
 * {@link SqlFile} locations at startup.
 */
class SqlFileBeanPostProcessor implements BeanPostProcessor {

	private final ResourceLoader resourceLoader;

	SqlFileBeanPostProcessor(ResourceLoader resourceLoader) {
		this.resourceLoader = resourceLoader;
	}

	@Override
	public Object postProcessBeforeInitialization(Object bean, String beanName) {
		if (bean instanceof RepositoryFactoryBeanSupport<?, ?, ?> factory) {
			for (Method method : factory.getObjectType().getMethods()) {
				SqlFile sqlFile = AnnotatedElementUtils.findMergedAnnotation(method, SqlFile.class);
				if (sqlFile != null) {
					validate(sqlFile.value(), method, beanName);
					if (!sqlFile.countFile().isEmpty()) {
						validate(sqlFile.countFile(), method, beanName);
					}
				}
			}
		}
		return bean;
	}

	@Override
	public Object postProcessAfterInitialization(Object bean, String beanName) {
		if (bean instanceof NamedQueries namedQueries && !(bean instanceof SqlFileNamedQueries)) {
			return new SqlFileNamedQueries(namedQueries, resourceLoader);
		}
		return bean;
	}

	private void validate(String location, Method method, String beanName) {
		String problem = null;
		if (!location.endsWith(SqlFileNamedQueries.SUFFIX)) {
			problem = "must end in '.sql'";
		}
		else if (!SqlFileNamedQueries.classpathResource(location, resourceLoader).exists()) {
			problem = "was not found on the classpath";
		}
		if (problem != null) {
			throw new BeanCreationException(beanName, "SQL file '%s' used by %s.%s %s".formatted(location,
					method.getDeclaringClass().getSimpleName(), method.getName(), problem));
		}
	}
}
