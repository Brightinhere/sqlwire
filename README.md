# SqlWire

[![Maven Central](https://img.shields.io/maven-central/v/io.github.brightinhere/sqlwire-spring-boot-starter)](https://central.sonatype.com/artifact/io.github.brightinhere/sqlwire-spring-boot-starter)
[![Tests](https://github.com/Brightinhere/sqlwire/actions/workflows/tests.yml/badge.svg)](https://github.com/Brightinhere/sqlwire/actions/workflows/tests.yml)

Keep your Spring Data JPA queries in real `.sql` and `.jpql` files instead of `@Query` strings.

```java
public interface OrderRepository extends JpaRepository<Order, Long> {

    @SqlFile("/sql/orders/find-overdue.sql")
    List<OverdueOrder> findOverdue(@Param("days") int days);
}
```

```sql
-- src/main/resources/sql/orders/find-overdue.sql
SELECT o.id, o.total, c.name
FROM orders o
JOIN customers c ON c.id = o.customer_id
WHERE o.due_date < CURRENT_DATE - INTERVAL :days DAY;
```

You get SQL highlighting, formatting and completion from your editor, and your repository stays a normal Spring Data
repository.

## Getting started

### 1. Add the dependency

Your application needs `spring-boot-starter-data-jpa` as well. SqlWire uses whichever version you have.

**Maven**

```xml
<dependency>
  <groupId>io.github.brightinhere</groupId>
  <artifactId>sqlwire-spring-boot-starter</artifactId>
  <version>0.1.0</version>
</dependency>
```

**Gradle (Kotlin)**

```kotlin
implementation("io.github.brightinhere:sqlwire-spring-boot-starter:0.1.0")
```

### 2. Write a query

Create `src/main/resources/sql/orders/find-large.sql`:

```sql
-- Orders of at least :minimum, biggest first
SELECT *
FROM orders
WHERE total >= :minimum
ORDER BY total DESC;
```

### 3. Use it

```java
import io.github.brightinhere.sqlwire.SqlFile;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @SqlFile("/sql/orders/find-large.sql")
    List<Order> findLarge(@Param("minimum") int minimum);
}
```

Call `orderRepository.findLarge(100)` as usual. There is nothing to configure. If you like, add
[one test](#optional-check-all-your-sql-with-one-test) that checks all your SQL files.

More examples: [PurchaseRepository](sample/src/main/java/com/example/shop/PurchaseRepository.java) and its
[query files](sample/src/main/resources).

## JPQL

*New in 0.2.0, which is not released yet.*

Use `@JpqlFile` for queries on your entities instead of your tables:

```java
@JpqlFile("/jpql/orders/find-large.jpql")
List<Order> findLarge(@Param("minimum") int minimum, Sort sort);
```

`src/main/resources/jpql/orders/find-large.jpql`:

```sql
SELECT o
FROM Order o
WHERE o.total >= :minimum
```

It works like `@SqlFile`, including `find-large.count.jpql` and `countFile`. Spring Data checks JPQL when the application
starts, so `SqlFileVerifier` skips these files.

## Supported versions

| Spring Boot | Java 17 | Java 25 | Tested with |
|---|---|---|---|
| 4.2 | yes | yes | Full test suite on 4.2.1 |
| 4.1 | yes | yes | Full test suite on 4.1.4, also on Java 21 |
| 4.0 | yes | yes | Full test suite on 4.0.11 |
| 3.5 | yes | not tested | Smaller test suite on 3.5.16 |
| 3.3 | yes | not tested | Smaller test suite on 3.3.3 |

On Spring Boot 3:

- `@DataJpaTest` works from 0.2.0. With 0.1.0, add `@ImportAutoConfiguration(SqlFileAutoConfiguration.class)` to the test.
- Paged queries that select `p.*` need a count file. Spring Data derives `count(p.*)`, which MySQL rejects. The same
  happens with `@Query`.

Other tools:

- **Build tools:** Maven 3.9 and Gradle 9.9.
- **Databases:** queries are tested on MySQL 8.4, and the SQL check on MySQL 8.4 and PostgreSQL 17. Nothing in
  `@SqlFile` itself is specific to a database.

## Behaviour

- Paths start at the resources root. Include the leading `/`: the query runs without it, but IntelliJ IDEA then looks in
  the repository's package and reports the file as missing.
- `@SqlFile` acts like `@Query(nativeQuery = true)`: parameters, projections, `Pageable` and `@Modifying` work as usual.
- **Count queries:** for a `Page`, `find-overdue.count.sql` next to `find-overdue.sql` is used if it exists.
  Otherwise Spring Data derives the count query.
  To share one, or keep it elsewhere, set `countFile`: `@SqlFile(value = "/sql/a.sql", countFile = "/sql/count.sql")`.
- **Missing files** stop the application at startup, naming the repository method and path.
- **Comments and closing semicolons** are removed before the query runs. Optimizer hints (`/*+ */`) and MySQL
  conditional comments (`/*! */`) are kept.
- `@DataJpaTest` works without extra setup.

## Optional: check all your SQL with one test

Native queries are normally only checked when they run, whether they are in `@Query` or in a file. With SqlWire, you can
check all of them with a single test. You write it once, and it picks up new `@SqlFile` queries automatically:

```java
import io.github.brightinhere.sqlwire.SqlFileVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.ApplicationContext;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // use the configured database
class SqlFilesTest {

    @Test
    void sqlFilesAreValid(@Autowired ApplicationContext context) {
        SqlFileVerifier.verify(context);
    }
}
```

A typo or renamed column then fails the test, which lists every broken file:

```
Invalid SQL files:
  OrderRepository.findLarge (/sql/orders/find-large.sql): Unknown column 'o.totl' in 'where clause'
```

- The database only prepares each query and never runs it, so this is safe for updates and deletes too.
- Use the same type of database as in production, with the same tables. Tested with MySQL and PostgreSQL.
- Count queries are checked if they are in a file, not if Spring Data derives them.
- The imports are for Spring Boot 4, where `@DataJpaTest` comes from `spring-boot-starter-data-jpa-test`. On Spring Boot 3
  both annotations are in `org.springframework.boot.test.autoconfigure`.

## Limitations

- The starter sets `spring.aot.jpa.repositories.enabled=false` by default. Spring Data's build-time generator does not
  know about SqlWire and could silently derive a query from the method name instead. Do not turn it back on.
- GraalVM native images are not supported yet.
- **Paged queries that start with `WITH`** need a count file. Spring Data cannot derive a correct count query for them.
- **Comments:** use `--` followed by a space, or `/* */`. MySQL's `#` comments are not removed.
  JPQL itself has no comments: SqlWire removes them from `.jpql` files too, but your editor may report them as errors.
- **Quotes inside strings:** write `''`, not `\'`. Hibernate does not understand the backslash form.
- `SqlFileVerifier` reports files that use `{h-schema}` or `#{#entityName}` as invalid, even though they run.
- `@SqlFile`, `@JpqlFile` and `@Query` cannot be combined on one method. The application refuses to start.

## Development

`mvn verify` runs all tests. It needs Docker, because they use real MySQL and PostgreSQL databases. To test another
Spring Boot 4 version, add `-Dspring-boot.version=4.2.1`.

Spring Boot 3 has its own small test project, which uses the installed starter:

```shell
mvn install -DskipTests
mvn -f boot3-tests/pom.xml test -Dspring-boot.version=3.3.3
```

To try the small application in `sample/`, start its database with
`docker compose -f sample/compose.yaml up -d --wait`, then run `ShopApplication`. It shows SQL and
JPQL files with projections, records, paging, an optional filter and an update.

### Releasing

1. Run the **Release** workflow by hand on GitHub. This is a dry run: it tests, signs and checks the Maven Central login
   without uploading anything.
2. Create a GitHub release with a tag such as `v0.2.0`. The workflow uploads that version to Maven Central.
3. Check it at <https://central.sonatype.com/publishing/deployments> and press **Publish**. This cannot be undone.
4. Update the version in this README, and move `main` to the next `-SNAPSHOT` version,
   including `sqlwire.version` in `boot3-tests/pom.xml`.

## License

[Apache License 2.0](LICENSE)
