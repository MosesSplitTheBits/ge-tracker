package io.github.mosessplitthebits.ge_tracker;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Instant;

@SpringBootApplication
public class GeTrackerApplication {

	@Bean
    CommandLineRunner seed(PriceRepository repo) {
		return args -> {
			repo.save(new Price(4151, 1_500_000L, 1_450_000L, Instant.now()));
			System.out.println("Rows in prices: " + repo.count());
		};
	}

	public static void main(String[] args) {
		SpringApplication.run(GeTrackerApplication.class, args);
	}

}
