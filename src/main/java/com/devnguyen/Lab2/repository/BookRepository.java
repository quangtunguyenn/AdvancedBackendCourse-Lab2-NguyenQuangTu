package com.devnguyen.Lab2.repository;

import com.devnguyen.Lab2.dto.BookSearchDTO;
import com.devnguyen.Lab2.entity.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookRepository extends JpaRepository<Book, Integer> {

    // Kích hoạt Pessimistic Lock (tạo lệnh SELECT ... FOR UPDATE)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.bookId = :id")
    Optional<Book> findByIdWithLock(@Param("id") Integer id);

    // Tối ưu: Thêm Pageable + Bỏ LOWER() để tận dụng Index idx_title
    @Query("SELECT new com.devnguyen.Lab2.dto.BookSearchDTO(b.bookId, b.title, b.author) " +
           "FROM Book b WHERE b.title LIKE CONCAT('%', :title, '%')")
    Page<BookSearchDTO> findByTitleOptimized(@Param("title") String title, Pageable pageable);

    // Tối ưu: Thêm Pageable + Bỏ LOWER() để tận dụng Index idx_author
    @Query("SELECT new com.devnguyen.Lab2.dto.BookSearchDTO(b.bookId, b.title, b.author) " +
           "FROM Book b WHERE b.author LIKE CONCAT('%', :author, '%')")
    Page<BookSearchDTO> findByAuthorOptimized(@Param("author") String author, Pageable pageable);
}