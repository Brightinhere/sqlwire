package io.github.brightinhere.sqlwire;

import java.util.regex.Pattern;

/**
 * Turns the content of a {@code .sql} file into a statement that is safe to hand to Spring Data and Hibernate.
 *
 * <p>Both scan the text for parameters and may append to it for paging, so a {@code :word} or apostrophe in a
 * comment, a comment on the last line, or a closing semicolon would otherwise break the query.
 */
final class SqlText {

	private static final Pattern LIKE = Pattern.compile("\\blike\\s+%?$", Pattern.CASE_INSENSITIVE);

	private static final Pattern IN = Pattern.compile("\\bin\\s+$", Pattern.CASE_INSENSITIVE);

	private SqlText() {
	}

	static String clean(String sql) {
		if (sql.startsWith("\uFEFF")) {
			sql = sql.substring(1);
		}
		sql = stripComments(sql).strip();
		while (sql.endsWith(";")) {
			sql = sql.substring(0, sql.length() - 1).stripTrailing();
		}
		return sql;
	}

	/**
	 * Replaces the parameter styles Spring Data and Hibernate accept with JDBC's {@code ?}. Only meant for checking a
	 * statement: the order and names of the parameters are lost.
	 */
	static String toJdbc(String sql) {
		StringBuilder out = new StringBuilder(sql.length());
		int i = 0;
		while (i < sql.length()) {
			char c = sql.charAt(i);
			int parameterEnd = parameterEnd(sql, i);
			if (c == '\'' || c == '"' || c == '`') {
				int end = endAfter(sql, String.valueOf(c), i + 1);
				out.append(sql, i, end);
				i = end;
			}
			else if (sql.startsWith("::", i)) {
				out.append("::");
				i += 2;
			}
			else if (c == '\\' && i + 1 < sql.length()) {
				// Hibernate's escape for a literal character, as in \:
				out.append(sql.charAt(i + 1));
				i += 2;
			}
			else if (parameterEnd > i) {
				i = parameterEnd;
				if (LIKE.matcher(out).find()) {
					// Spring Data moves the wildcards of LIKE %:name% into the value
					if (out.charAt(out.length() - 1) == '%') {
						out.setLength(out.length() - 1);
					}
					if (i < sql.length() && sql.charAt(i) == '%') {
						i++;
					}
				}
				out.append(IN.matcher(out).find() ? "(?)" : "?");
			}
			else {
				out.append(c);
				i++;
			}
		}
		return out.toString();
	}

	/** The end of the {@code :name}, {@code ?}, {@code ?1} or {@code :#{expression}} at i, or i if there is none. */
	private static int parameterEnd(String sql, int i) {
		char c = sql.charAt(i);
		if (c != ':' && c != '?') {
			return i;
		}
		if (sql.startsWith("#{", i + 1) || sql.startsWith("${", i + 1)) {
			return endAfter(sql, "}", i + 1);
		}
		int end = i + 1;
		while (end < sql.length() && (c == '?' ? Character.isDigit(sql.charAt(end))
				: Character.isJavaIdentifierPart(sql.charAt(end)))) {
			end++;
		}
		return c == ':' && end == i + 1 ? i : end;
	}

	private static String stripComments(String sql) {
		// Whether \' ends a string depends on the database, so don't guess where strings end.
		if (sql.contains("\\'") || sql.contains("\\\"")) {
			return sql;
		}
		StringBuilder out = new StringBuilder(sql.length());
		int i = 0;
		while (i < sql.length()) {
			char c = sql.charAt(i);
			int end;
			if (c == '\'' || c == '"' || c == '`') {
				end = endAfter(sql, String.valueOf(c), i + 1);
				out.append(sql, i, end);
			}
			else if (isLineComment(sql, i)) {
				int newline = sql.indexOf('\n', i);
				end = newline < 0 ? sql.length() : newline;
			}
			else if (isBlockComment(sql, i)) {
				end = endAfter(sql, "*/", i + 2);
				out.append(' ');
			}
			else {
				end = i + 1;
				out.append(c);
			}
			i = end;
		}
		return out.toString();
	}

	/** MySQL only treats {@code --} as a comment when whitespace follows; {@code 5--1} is arithmetic. */
	private static boolean isLineComment(String sql, int i) {
		return sql.startsWith("--", i) && (i + 2 == sql.length() || Character.isWhitespace(sql.charAt(i + 2)));
	}

	/** Optimizer hints and MySQL's conditional comments are executed by the database, so they stay. */
	private static boolean isBlockComment(String sql, int i) {
		return sql.startsWith("/*", i) && !sql.startsWith("/*+", i) && !sql.startsWith("/*!", i);
	}

	private static int endAfter(String sql, String terminator, int from) {
		int index = sql.indexOf(terminator, from);
		return index < 0 ? sql.length() : index + terminator.length();
	}
}
