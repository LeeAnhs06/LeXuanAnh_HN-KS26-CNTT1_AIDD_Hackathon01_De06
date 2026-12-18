package com.cargo.controller;

import com.cargo.service.BookingService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final BookingService bookingService;

  public ReportController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping("/monthly")
  public Map<String, Object> monthlyReport(@RequestParam(required = false) String month) {
    return bookingService.monthlyReport(month);
  }
}
