package boot3;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebApplicationTests extends MySql {

	@Autowired
	ItemRepository items;

	@Test
	void readsFilesFromTheClasspath() {
		assertThat(items.expensive(1_000_000)).isEmpty();
	}
}
