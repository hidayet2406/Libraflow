package com.libraflow.bookservice;

import java.time.Clock;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BookServiceApplication {
    @Bean
    public Clock clock() { return Clock.systemUTC(); }

    public static void main(String[] args) {
        SpringApplication.run(BookServiceApplication.class, args);
    }
}
