package com.devnguyen.Lab2.service;

import com.devnguyen.Lab2.dto.BookStatisticsDTO;
import com.devnguyen.Lab2.dto.BorrowingHistoryDTO;
import com.devnguyen.Lab2.entity.Book;
import com.devnguyen.Lab2.entity.BorrowingRecord;
import com.devnguyen.Lab2.entity.User;
import com.devnguyen.Lab2.repository.BookRepository;
import com.devnguyen.Lab2.repository.BorrowingRecordRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@Transactional(readOnly = true)
public class BorrowingRecordService {
    
    private final BorrowingRecordRepository recordRepository;
    private final BookRepository bookRepo;
    private final EntityManager entityManager;

    public BorrowingRecordService(BookRepository bookRepo, 
                                  BorrowingRecordRepository recordRepository, 
                                  EntityManager entityManager) {
        this.bookRepo = bookRepo;
        this.recordRepository = recordRepository;
        this.entityManager = entityManager;
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void borrowBook(Integer studentId, Integer bookId) {
        Book book = bookRepo.findByIdWithLock(bookId)
                .orElseThrow(() -> new RuntimeException("Book not found"));

        if (book.getAvailableQuantity() <= 0) {
            throw new IllegalStateException("Book is currently out of stock!");
        }

        book.setAvailableQuantity(book.getAvailableQuantity() - 1);
        bookRepo.save(book);

        User studentRef = entityManager.getReference(User.class, studentId);

        BorrowingRecord record = new BorrowingRecord();
        record.setUser(studentRef);
        record.setBook(book);
        record.setStatus("BORROWED");

        recordRepository.save(record);
    }

    public List<BorrowingHistoryDTO> getBorrowingHistoryByUserId(Integer userId) {
        return recordRepository.findHistoryByUserIdOptimized(userId);
    }

    public List<BookStatisticsDTO> getTopFrequentlyBorrowedBooks(int limit) {
        return recordRepository.findMostFrequentlyBorrowedBooks(PageRequest.of(0, limit));
    }

    // ================= PART 3 - QUESTION 5: SYNC VS ASYNC =================

    public void sendNotificationSync(Integer recordId) {
        try {
            Thread.sleep(100); // Simulate 100ms I/O latency (e.g., email/SMS API)
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Async("taskExecutor")
    public void sendNotificationAsync(Integer recordId) {
        try {
            Thread.sleep(100); // Simulate 100ms I/O latency in background thread
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ================= PART 3 - QUESTION 6: MULTITHREADING =================

    public Map<String, Object> generateReportSingleThread() {
        List<BorrowingRecord> records = recordRepository.findAll();
        long startTime = System.currentTimeMillis();

        long overdueCount = 0;
        double totalSimulatedFine = 0;
        for (BorrowingRecord r : records) {
            for (int i = 0; i < 5000; i++) {
                totalSimulatedFine += Math.sqrt(i);
            }
            if ("OVERDUE".equals(r.getStatus())) {
                overdueCount++;
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        Map<String, Object> result = new HashMap<>();
        result.put("mode", "Single-Thread");
        result.put("totalRecords", records.size());
        result.put("overdueCount", overdueCount);
        result.put("executionTimeMs", duration);
        return result;
    }

    public Map<String, Object> generateReportMultiThread() throws Exception {
        List<BorrowingRecord> records = recordRepository.findAll();
        long startTime = System.currentTimeMillis();

        int numThreads = 4;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        int chunkSize = (int) Math.ceil((double) records.size() / numThreads);

        List<CompletableFuture<Long>> futures = new ArrayList<>();

        for (int i = 0; i < records.size(); i += chunkSize) {
            List<BorrowingRecord> chunk = records.subList(i, Math.min(i + chunkSize, records.size()));
            
            CompletableFuture<Long> future = CompletableFuture.supplyAsync(() -> {
                long count = 0;
                double fine = 0;
                for (BorrowingRecord r : chunk) {
                    for (int j = 0; j < 5000; j++) {
                        fine += Math.sqrt(j);
                    }
                    if ("OVERDUE".equals(r.getStatus())) {
                        count++;
                    }
                }
                return count;
            }, executor);
            
            futures.add(future);
        }

        long totalOverdue = 0;
        for (CompletableFuture<Long> f : futures) {
            totalOverdue += f.get();
        }
        executor.shutdown();

        long duration = System.currentTimeMillis() - startTime;
        Map<String, Object> result = new HashMap<>();
        result.put("mode", "Multi-Thread (4 Threads)");
        result.put("totalRecords", records.size());
        result.put("overdueCount", totalOverdue);
        result.put("executionTimeMs", duration);
        return result;
    }
}