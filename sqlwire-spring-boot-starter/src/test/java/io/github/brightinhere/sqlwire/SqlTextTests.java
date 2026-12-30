package io.github.brightinhere.sqlwire;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SqlTextTests {

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '~', textBlock = """
			SELECT 1 ; ;                      | SELECT 1
			SELECT 1; -- it's :done           | SELECT 1
			SELECT /* :a */ 1                 | SELECT   1
			SELECT '-- no', "/* no */", `-- c`| SELECT '-- no', "/* no */", `-- c`
			SELECT 'it''s -- text'            | SELECT 'it''s -- text'
			SELECT 'it\\'s -- text';          | SELECT 'it\\'s -- text'
			SELECT 5--1                       | SELECT 5--1
			SELECT /*+ NO_MERGE() */ 1        | SELECT /*+ NO_MERGE() */ 1
			SELECT /*!80000 1 */              | SELECT /*!80000 1 */
			SELECT ';'                        | SELECT ';'
			""")
	void cleans(String sql, String expected) {
		assertThat(SqlText.clean(sql)).isEqualTo(expected);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '~', textBlock = """
			a = :a AND b = ?1 AND c = ?       | a = ? AND b = ? AND c = ?
			a = :#{#order.id} AND b = :b      | a = ? AND b = ?
			a LIKE %:a% OR b like :b%         | a LIKE ? OR b like ?
			a IN :a OR b in (:b)              | a IN (?) OR b in (?)
			a = ':a' AND b = :b::int          | a = ':a' AND b = ?::int
			a = b \\:\\: int                  | a = b :: int
			@n := @n + 1                      | @n := @n + 1
			min = :min                        | min = ?
			""")
	void convertsParametersToJdbc(String sql, String expected) {
		assertThat(SqlText.toJdbc(sql)).isEqualTo(expected);
	}
}
