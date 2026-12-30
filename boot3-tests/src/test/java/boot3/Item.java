package boot3;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class Item {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	int price;

	protected Item() {
	}

	Item(int price) {
		this.price = price;
	}
}
