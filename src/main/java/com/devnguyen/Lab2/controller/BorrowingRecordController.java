package com.devnguyen.Lab2.controller;

import com.devnguyen.Lab2.dto.BookStatisticsDTO;
import com.devnguyen.Lab2.dto.BorrowingHistoryDTO;
import com.devnguyen.Lab2.service.BorrowingRecordService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/borrowing-records")
public class BorrowingRecordController {

    private final BorrowingRecordService borrowingRecordService;

    public BorrowingRecordController(BorrowingRecordService borrowingRecordService) {
        this.borrowingRecordService = borrowingRecordService;
    }

    @PostMapping("/borrow")
    public ResponseEntity<String> borrowBook(@RequestParam Integer studentId, @RequestParam Integer bookId) {
        try {
            borrowingRecordService.borrowBook(studentId, bookId);
            return ResponseEntity.ok("Borrow book successfully!");
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body("Failed: " + e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/user/{userId}")
    public List<BorrowingHistoryDTO> getUserBorrowingHistory(@PathVariable Integer userId) {
        return borrowingRecordService.getBorrowingHistoryByUserId(userId);
    }

    @GetMapping("/statistics/frequent-books")
    public List<BookStatisticsDTO> getFrequentBooks(
            @RequestParam(defaultValue = "10") int limit) {
        return borrowingRecordService.getTopFrequentlyBorrowedBooks(limit);
    }

    // ================= PART 3 ENDPOINTS =================

    @PostMapping("/notify-sync")
    public String notifySync() {
        borrowingRecordService.sendNotificationSync(1);
        return "Notification sent synchronously";
    }

    @PostMapping("/notify-async")
    public String notifyAsync() {
        borrowingRecordService.sendNotificationAsync(1);
        return "Notification queued asynchronously";
    }

    @GetMapping("/report/single-thread")
    public Map<String, Object> getReportSingleThread() {
        return borrowingRecordService.generateReportSingleThread();
    }

    @GetMapping("/report/multi-thread")
    public Map<String, Object> getReportMultiThread() throws Exception {
        return borrowingRecordService.generateReportMultiThread();
    }
}