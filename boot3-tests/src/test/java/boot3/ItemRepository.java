package boot3;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import io.github.brightinhere.sqlwire.JpqlFile;
import io.github.brightinhere.sqlwire.SqlFile;

interface ItemRepository extends JpaRepository<Item, Long> {

	@SqlFile("/sql/expensive.sql")
	List<Item> expensive(@Param("minimum") int minimum);

	@SqlFile("/sql/expensive.sql")
	Page<Item> expensivePaged(@Param("minimum") int minimum, Pageable pageable);

	@Modifying
	@SqlFile("/sql/raise.sql")
	int raise(@Param("amount") int amount);

	@JpqlFile("/jpql/expensive.jpql")
	Page<Item> expensiveJpql(@Param("minimum") int minimum, Pageable pageable);

	List<Item> findByPrice(int price);
}
