package io.github.brightinhere.sqlwire;

import java.lang.reflect.Method;

import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.core.io.ResourceLoader;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.core.NamedQueries;
import org.springframework.data.repository.core.support.RepositoryFactoryBeanSupport;

/**
 * Teaches Spring Data's {@link NamedQueries} to read query files, and checks the locations in each repository's
 * {@link SqlFile} and {@link JpqlFile} annotations at startup.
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
					validate(sqlFile.value(), sqlFile.countFile(), SqlFileNamedQueries.SQL, method, beanName);
				}
				JpqlFile jpqlFile = AnnotatedElementUtils.findMergedAnnotation(method, JpqlFile.class);
				if (jpqlFile != null) {
					validate(jpqlFile.value(), jpqlFile.countFile(), SqlFileNamedQueries.JPQL, method, beanName);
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

	private void validate(String file, String countFile, String suffix, Method method, String beanName) {
		if (MergedAnnotations.from(method).stream(Query.class).count() > 1) {
			throw invalid(file, method, beanName, "could be ignored because of the method's other query annotation");
		}
		validate(file, suffix, method, beanName);
		if (!countFile.isEmpty()) {
			validate(countFile, suffix, method, beanName);
		}
	}

	private void validate(String location, String suffix, Method method, String beanName) {
		if (!location.endsWith(suffix)) {
			throw invalid(location, method, beanName, "must end in '" + suffix + "'");
		}
		if (!SqlFileNamedQueries.classpathResource(location, resourceLoader).exists()) {
			throw invalid(location, method, beanName, "was not found on the classpath");
		}
	}

	private static BeanCreationException invalid(String location, Method method, String beanName, String problem) {
		return new BeanCreationException(beanName, "Query file '%s' used by %s.%s %s".formatted(location,
				method.getDeclaringClass().getSimpleName(), method.getName(), problem));
	}
}
