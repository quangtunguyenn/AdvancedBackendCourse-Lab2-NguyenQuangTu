package com.devnguyen.Lab2.service;

import com.devnguyen.Lab2.dto.BookSearchDTO;
import com.devnguyen.Lab2.repository.BookRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class BookService {
    private final BookRepository bookRepository;
    
    @PersistenceContext
    private EntityManager entityManager;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Cacheable(value = "booksByTitle", key = "#title + '-' + #page + '-' + #size")
    public Page<BookSearchDTO> findBooksByTitle(String title, int page, int size) {
        return bookRepository.findByTitleOptimized(title, PageRequest.of(page, size));
    }

    @Cacheable(value = "booksByAuthor", key = "#author + '-' + #page + '-' + #size")
    public Page<BookSearchDTO> findBooksByAuthor(String author, int page, int size) {
        return bookRepository.findByAuthorOptimized(author, PageRequest.of(page, size));
    }
}