package io.github.brightinhere.sqlwire;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.intellij.lang.annotations.Language;
import org.springframework.core.annotation.AliasFor;
import org.springframework.data.jpa.repository.Query;

/**
 * Runs the JPQL query stored in a {@code .jpql} file on the classpath. The counterpart of {@link SqlFile} for queries
 * on entities instead of tables.
 *
 * <pre>{@code
 * @JpqlFile("/jpql/orders/find-overdue.jpql")
 * List<Order> findOverdue(@Param("date") LocalDate date);
 * }</pre>
 *
 * Behaves like {@code @Query}, so Spring Data validates the query at startup. Cannot be combined with {@code @Query} or
 * {@link SqlFile} on the same method.
 *
 * <p>For methods returning a {@code Page}, the count query is read from a sibling file named
 * {@code find-overdue.count.jpql} if there is one, or from {@link #countFile()}. Otherwise Spring Data derives it.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.ANNOTATION_TYPE })
@Query
public @interface JpqlFile {

	/**
	 * Path of the file from the resources root, such as {@code /jpql/orders/find-overdue.jpql}. Must end in
	 * {@code .jpql}.
	 */
	@Language("file-reference")
	@AliasFor(annotation = Query.class, attribute = "name")
	String value();

	/**
	 * Path of the count query for methods returning a {@code Page}. Only needed to share a count query, or to keep it
	 * somewhere other than next to the main file.
	 */
	@Language("file-reference")
	@AliasFor(annotation = Query.class, attribute = "countName")
	String countFile() default "";
}
