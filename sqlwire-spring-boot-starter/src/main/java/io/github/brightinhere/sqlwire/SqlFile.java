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
 * Runs the native SQL query stored in a {@code .sql} file on the classpath.
 *
 * <pre>{@code
 * @SqlFile("/sql/orders/find-overdue.sql")
 * List<OverdueOrder> findOverdue(@Param("days") int days);
 * }</pre>
 *
 * Behaves like {@code @Query(nativeQuery = true)}, so parameters, projections, {@code Pageable} and
 * {@code @Modifying} work as usual. Cannot be combined with {@code @Query} on the same method.
 *
 * <p>For methods returning a {@code Page}, the count query is read from a sibling file named
 * {@code find-overdue.count.sql} if there is one, or from {@link #countFile()}. Otherwise Spring Data derives it.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.ANNOTATION_TYPE })
@Query(nativeQuery = true)
public @interface SqlFile {

	/**
	 * Path of the file from the resources root, such as {@code /sql/orders/find-overdue.sql}. Must end in {@code .sql}.
	 * The leading slash is optional at runtime, but IntelliJ IDEA looks in the repository's package without it.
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
