package io.github.brightinhere.sqlwire;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.data.repository.core.NamedQueries;
import org.springframework.data.repository.core.support.PropertiesBasedNamedQueries;
import org.springframework.data.repository.core.support.RepositoryFactoryInformation;

/**
 * Checks every {@link SqlFile} query against the database, for use in a test:
 *
 * <pre>{@code
 * @Test
 * void sqlFilesAreValid(@Autowired ApplicationContext context) {
 *     SqlFileVerifier.verify(context);
 * }
 * }</pre>
 *
 * The database prepares each statement, which catches syntax errors and unknown tables or columns, but does not run it.
 */
public final class SqlFileVerifier {

	private SqlFileVerifier() {
	}

	/**
	 * @param context a context with JPA repositories and a single (or primary) {@link DataSource}
	 * @throws AssertionError listing every invalid file, or if no repository uses {@link SqlFile}
	 */
	public static void verify(ApplicationContext context) {
		NamedQueries files = new SqlFileNamedQueries(PropertiesBasedNamedQueries.EMPTY, context);
		List<String> failures = new ArrayList<>();
		int checked = 0;
		try (Connection connection = context.getBean(DataSource.class).getConnection()) {
			for (Method method : sqlFileMethods(context)) {
				for (String name : queryNames(method, files)) {
					checked++;
					try {
						prepare(connection, SqlText.toJdbc(files.getQuery(name)));
					}
					catch (SQLException ex) {
						failures.add("%s.%s (%s): %s".formatted(method.getDeclaringClass().getSimpleName(),
								method.getName(), name, ex.getMessage()));
					}
				}
			}
		}
		catch (SQLException ex) {
			throw new IllegalStateException("Could not connect to the database", ex);
		}
		if (checked == 0) {
			throw new AssertionError("No repository methods annotated with @SqlFile were found");
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Invalid SQL files:\n  " + String.join("\n  ", failures));
		}
	}

	private static Set<Method> sqlFileMethods(ApplicationContext context) {
		Set<Method> methods = new LinkedHashSet<>();
		for (RepositoryFactoryInformation<?, ?> repository : context.getBeansOfType(RepositoryFactoryInformation.class)
				.values()) {
			for (Method method : repository.getRepositoryInformation().getRepositoryInterface().getMethods()) {
				if (AnnotatedElementUtils.hasAnnotation(method, SqlFile.class)) {
					methods.add(method);
				}
			}
		}
		return methods;
	}

	private static List<String> queryNames(Method method, NamedQueries files) {
		SqlFile sqlFile = AnnotatedElementUtils.findMergedAnnotation(method, SqlFile.class);
		String count = sqlFile.countFile().isEmpty() ? sqlFile.value() + ".count" : sqlFile.countFile();
		return files.hasQuery(count) ? List.of(sqlFile.value(), count) : List.of(sqlFile.value());
	}

	private static void prepare(Connection connection, String sql) throws SQLException {
		String database = connection.getMetaData().getDatabaseProductName();
		if (database.equals("MySQL") || database.equals("MariaDB")) {
			// By default their drivers prepare statements locally, without asking the server.
			try (PreparedStatement text = connection.prepareStatement("SET @sql_file = ?");
					Statement statement = connection.createStatement()) {
				text.setString(1, sql);
				text.execute();
				statement.execute("PREPARE sql_file FROM @sql_file");
				statement.execute("DEALLOCATE PREPARE sql_file");
			}
			return;
		}
		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			// Some drivers, such as PostgreSQL's, only contact the server once metadata is needed.
			statement.getParameterMetaData();
		}
	}
}
