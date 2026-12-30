package boot3;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.PageRequest;

import io.github.brightinhere.sqlwire.SqlFileVerifier;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DataJpaTests extends MySql {

	@Autowired
	ItemRepository items;

	@BeforeEach
	void insertItems() {
		items.saveAllAndFlush(List.of(new Item(10), new Item(20), new Item(30)));
	}

	@Test
	void runsSqlFiles() {
		assertThat(items.expensive(20)).hasSize(2);
		assertThat(items.expensivePaged(20, PageRequest.of(0, 1)).getTotalElements()).isEqualTo(2);
		assertThat(items.raise(5)).isEqualTo(3);
	}

	@Test
	void runsJpqlFiles() {
		assertThat(items.expensiveJpql(20, PageRequest.of(0, 1)).getTotalElements()).isEqualTo(2);
	}

	@Test
	void leavesDerivedQueriesAlone() {
		assertThat(items.findByPrice(10)).hasSize(1);
	}

	@Test
	void verifiesFiles(@Autowired ApplicationContext context) {
		SqlFileVerifier.verify(context);
	}
}
