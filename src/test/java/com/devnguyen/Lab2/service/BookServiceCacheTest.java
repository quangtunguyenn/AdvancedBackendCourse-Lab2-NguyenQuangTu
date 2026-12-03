package com.devnguyen.Lab2.service;

import com.devnguyen.Lab2.dto.BookSearchDTO;
import com.devnguyen.Lab2.repository.BookRepository;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(BookServiceCacheTest.TestConfig.class)
class BookServiceCacheTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @Test
    void repeatedTitleSearchUsesCachedResult() {
        Page<BookSearchDTO> expected = new PageImpl<>(
                List.of(new BookSearchDTO(1, "Clean Code", "Robert Martin")));
        when(bookRepository.findByTitleOptimized("Clean", PageRequest.of(0, 20)))
                .thenReturn(expected);

        Page<BookSearchDTO> first = bookService.findBooksByTitle("Clean", 0, 20);
        Page<BookSearchDTO> second = bookService.findBooksByTitle("Clean", 0, 20);

        assertEquals(first, second);
        verify(bookRepository, times(1)).findByTitleOptimized("Clean", PageRequest.of(0, 20));
    }

    @Configuration
    @EnableCaching
    static class TestConfig {

        @Bean
        EntityManagerFactory entityManagerFactory() {
            return mock(EntityManagerFactory.class);
        }

        @Bean
        BookRepository bookRepository() {
            return mock(BookRepository.class);
        }

        @Bean
        BookService bookService(BookRepository bookRepository) {
            return new BookService(bookRepository);
        }

        @Bean
        CacheManager cacheManager() {
            return new CaffeineCacheManager("booksByTitle", "booksByAuthor");
        }
    }
}
