package io.github.mosessplitthebits.ge_tracker;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Instant;

@SpringBootApplication
public class GeTrackerApplication {

    @Bean
    CommandLineRunner seed(PriceFetcher fetcher) {
        return args -> {
            fetcher.fetchAndSave();
        };
    }

    public static void main(String[] args) {
        SpringApplication.run(GeTrackerApplication.class, args);
    }

}
