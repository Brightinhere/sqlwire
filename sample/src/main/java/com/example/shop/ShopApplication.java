package com.example.shop;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@SpringBootApplication
public class ShopApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShopApplication.class, args);
	}

	@Bean
	CommandLineRunner demo(PurchaseRepository purchases) {
		return args -> {
			purchases.deleteAll();
			purchases.saveAll(List.of(new Purchase("ada", 60), new Purchase("ada", 15), new Purchase("bob", 5),
					new Purchase("cy", 20)));

			print("SQL: purchases of at least 20", purchases.findLarge(20));

			var totals = purchases.findCustomerTotals(PageRequest.of(0, 2));
			print("SQL: top 2 of " + totals.getTotalElements() + " customers", totals.map(
					t -> t.getCustomer() + " spent " + t.getSpent() + " (" + t.getPercentage() + "%)").getContent());

			print("JPQL: purchases by ada", purchases.findByCustomerName("ada"));

			var cheapestFirst = PageRequest.of(0, 2, Sort.by("total"));
			var found = purchases.search(null, 10, cheapestFirst);
			print("JPQL: cheapest 2 of " + found.getTotalElements() + " purchases of at least 10", found.getContent());

			print("JPQL: statistics per customer", purchases.findCustomerStats());

			print("SQL: discount", List.of(purchases.applyDiscount(20, 5) + " purchases changed"));
			print("SQL: purchases of at least 20, after the discount", purchases.findLarge(20));
		};
	}

	private static void print(String title, List<?> rows) {
		System.out.println("\n" + title);
		rows.forEach(row -> System.out.println("  " + row));
	}
}
