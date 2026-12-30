# SqlWire

Keep your Spring Data JPA queries in real `.sql` files instead of `@Query` strings.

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

Built for Spring Boot 4.1 and Java 17+. No configuration is needed.

```xml
<dependency>
  <groupId>io.github.brightinhere</groupId>
  <artifactId>sqlwire-spring-boot-starter</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Not on Maven Central yet. Run `mvn install` to use it locally.

## Behaviour

- Paths start at the resources root. Include the leading `/`: the query runs without it, but IntelliJ IDEA then looks in
  the repository's package and reports the file as missing.
- `@SqlFile` acts like `@Query(nativeQuery = true)`: parameters, projections, `Pageable` and `@Modifying` work as usual.
- **Count queries:** for a `Page`, `find-overdue.count.sql` next to `find-overdue.sql` is used if it exists.
  Otherwise Spring Data derives the count query.
  To share one, or keep it elsewhere, set `countFile`: `@SqlFile(value = "/sql/a.sql", countFile = "/sql/count.sql")`.
- **Missing files** stop the application at startup, naming the repository method and path.
- **Comments and closing semicolons** are removed before the query runs. Optimizer hints (`/*+ */`) and MySQL
  conditional comments (`/*! */`) are kept. If a file contains `\'` or `\"`, its comments are left in place.
- `@DataJpaTest` works without extra setup.

## Checking your SQL in tests

Add one test, and typos or renamed columns fail your build instead of production:

```java
@Test
void sqlFilesAreValid(@Autowired ApplicationContext context) {
    SqlFileVerifier.verify(context);
}
```

Every `@SqlFile` query is prepared by the database but not run. Use the database you deploy to, with your real schema.
Tested with MySQL and PostgreSQL. Count queries that Spring Data derives are not checked.

## Limitations

- Without that test, SQL mistakes surface when the query runs, not at startup.
- The starter sets `spring.aot.jpa.repositories.enabled=false` by default. Spring Data's build-time generator does not
  know about `@SqlFile` and could silently derive a query from the method name instead. Do not turn it back on.
- GraalVM native images are not supported yet.

## Development

`mvn verify` runs the tests against MySQL 8.4 in Docker. To try the small application in `sample/`, start its database with
`docker compose -f sample/compose.yaml up -d --wait`, then run `ShopApplication`.

## License

[Apache License 2.0](LICENSE)
