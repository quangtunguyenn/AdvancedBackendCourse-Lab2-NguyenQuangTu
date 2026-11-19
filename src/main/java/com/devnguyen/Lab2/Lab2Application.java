package com.devnguyen.Lab2;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executor;

@SpringBootApplication
@EnableCaching
@EnableAsync
public class Lab2Application {

    public static void main(String[] args) {
        SpringApplication.run(Lab2Application.class, args);
    }

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("booksByTitle", "booksByAuthor");
    }

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("AsyncLibrary-");
        executor.initialize();
        return executor;
    }

    @Bean
    CommandLineRunner initData(JdbcTemplate jdbcTemplate) {
        return args -> {
            Integer bookCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM Books", Integer.class);
            
            if (bookCount != null && bookCount > 10) {
                System.out.println("Database already contains " + bookCount + " books. Skipping insert step.");
                return;
            }

            System.out.println("Generating a large amount of fake data for performance testing...");

            Random random = new Random();

            String sqlBook = "INSERT INTO Books (title, author, total_quantity, available_quantity) VALUES (?, ?, ?, ?)";
            List<Object[]> bookBatch = new ArrayList<>();
            for (int i = 5; i <= 5000; i++) {
                int qty = random.nextInt(20) + 1;
                bookBatch.add(new Object[]{"Test Book Title " + i, "Fake Author " + (i % 100), qty, qty});
            }
            jdbcTemplate.batchUpdate(sqlBook, bookBatch);
            System.out.println("Successfully inserted 5000 books!");

            String sqlBorrow = "INSERT INTO borrowing_records (user_id, book_id, borrow_date, status) VALUES (?, ?, NOW(), ?)";
            List<Object[]> borrowBatch = new ArrayList<>();
            String[] statuses = {"BORROWED", "RETURNED", "OVERDUE"};
            
            for (int i = 1; i <= 10000; i++) {
                int randomUserId = random.nextBoolean() ? 1 : 2;
                int randomBookId = random.nextInt(4990) + 1;
                String randomStatus = statuses[random.nextInt(3)];
                
                borrowBatch.add(new Object[]{randomUserId, randomBookId, randomStatus});
            }
            jdbcTemplate.batchUpdate(sqlBorrow, borrowBatch);
            System.out.println("Successfully inserted 10,000 borrowing records!");
            System.out.println("READY TO RUN k6 LOAD TEST!");
        };
    }
}