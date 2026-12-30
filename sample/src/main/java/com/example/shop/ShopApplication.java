package com.example.shop;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ShopApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShopApplication.class, args);
	}

	@Bean
	CommandLineRunner demo(PurchaseRepository purchases) {
		return args -> {
			purchases.deleteAll();
			purchases.save(new Purchase("ada", 60));
			purchases.save(new Purchase("bob", 5));
			purchases.findLarge(10).forEach(p -> System.out.println("LARGE " + p.getCustomer() + " " + p.getTotal()));
		};
	}
}
