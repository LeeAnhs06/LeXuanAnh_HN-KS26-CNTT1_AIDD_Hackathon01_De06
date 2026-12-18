package com.cargo.controller;

import com.cargo.model.Car;
import com.cargo.service.BookingService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cars")
public class CarController {
  private final BookingService bookingService;

  public CarController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @GetMapping
  public Map<String, List<Car>> listCars() {
    return Map.of("cars", bookingService.listCars());
  }
}
