package com.cargo.controller;

import com.cargo.dto.CreateBookingRequest;
import com.cargo.dto.ExtendBookingRequest;
import com.cargo.dto.ReturnBookingRequest;
import com.cargo.model.Booking;
import com.cargo.service.BookingService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
  private final BookingService bookingService;

  public BookingController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping
  public Map<String, Object> listBookings(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String carType,
      @RequestParam(required = false) String page,
      @RequestParam(required = false) String size) {
    return bookingService.listBookings(status, carType, page, size);
  }

  @PostMapping
  public ResponseEntity<Map<String, Booking>> createBooking(@RequestBody CreateBookingRequest request) {
    Booking created = bookingService.createBooking(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("booking", created));
  }

  @PostMapping("/{id}/pickup")
  public Map<String, Booking> pickUpCar(@PathVariable String id) {
    return Map.of("booking", bookingService.pickUpCar(id));
  }

  @GetMapping("/{id}")
  public Map<String, Object> getBookingDetail(@PathVariable String id) {
    return bookingService.getBookingDetail(id);
  }

  @PostMapping("/{id}/extend")
  public Map<String, Object> extendBooking(
      @PathVariable String id,
      @RequestBody(required = false) ExtendBookingRequest request) {
    return bookingService.extendBooking(id, request != null ? request.getExtraDays() : null);
  }

  @PostMapping("/{id}/return")
  public Map<String, Object> returnCar(
      @PathVariable String id,
      @RequestBody(required = false) ReturnBookingRequest request) {
    return bookingService.returnCar(
        id,
        request != null ? request.getKmDriven() : null,
        request != null ? request.getReturnTime() : null);
  }
}
