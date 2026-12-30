package io.github.brightinhere.sqlwire;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.data.repository.core.NamedQueries;

/**
 * Resolves query names ending in {@code .sql} or {@code .jpql} to the content of that file, and leaves all other names to the
 * {@link NamedQueries} it wraps.
 */
class SqlFileNamedQueries implements NamedQueries {

	static final String SQL = ".sql";

	static final String JPQL = ".jpql";

	/** Spring Data appends this to a query's name to look up its count query. */
	private static final String COUNT = ".count";

	private final NamedQueries delegate;
	private final ResourceLoader resourceLoader;

	SqlFileNamedQueries(NamedQueries delegate, ResourceLoader resourceLoader) {
		this.delegate = delegate;
		this.resourceLoader = resourceLoader;
	}

	@Override
	public boolean hasQuery(String name) {
		return delegate.hasQuery(name) || (isFile(name) && resource(name).exists());
	}

	@Override
	public String getQuery(String name) {
		if (delegate.hasQuery(name) || !isFile(name)) {
			return delegate.getQuery(name);
		}
		try {
			String sql = SqlText.clean(resource(name).getContentAsString(StandardCharsets.UTF_8));
			if (sql.isEmpty()) {
				throw new IllegalStateException("Query file '" + name + "' does not contain a query");
			}
			return sql;
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not read query file '" + name + "'", ex);
		}
	}

	private static boolean isFile(String name) {
		String file = withoutCount(name);
		return file.endsWith(SQL) || file.endsWith(JPQL);
	}

	private static String withoutCount(String name) {
		return name.endsWith(COUNT) ? name.substring(0, name.length() - COUNT.length()) : name;
	}

	private Resource resource(String name) {
		String path = withoutCount(name);
		if (!path.equals(name)) {
			// find-large.sql.count is kept in find-large.count.sql
			path = new StringBuilder(path).insert(path.lastIndexOf('.'), COUNT).toString();
		}
		return classpathResource(path, resourceLoader);
	}

	/** Not {@code getResource(path)}: web applications resolve that against the servlet context. */
	static Resource classpathResource(String path, ResourceLoader resourceLoader) {
		return new ClassPathResource(path, resourceLoader.getClassLoader());
	}
}
