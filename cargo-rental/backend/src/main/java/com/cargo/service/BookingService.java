package com.cargo.service;

import com.cargo.dto.CreateBookingRequest;
import com.cargo.exception.ApiException;
import com.cargo.model.Booking;
import com.cargo.model.BookingExtension;
import com.cargo.model.BookingStatus;
import com.cargo.model.Car;
import com.cargo.model.CarType;
import com.cargo.repository.BookingExtensionRepository;
import com.cargo.repository.BookingRepository;
import com.cargo.repository.CarRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
  public static final int MAX_BOOKING_DAYS = 30;
  public static final long DEFAULT_PAGE_SIZE = 10;
  public static final long MAX_PAGE_SIZE = 50;
  public static final long MAX_PICKUP_DELAY_DAYS = 1;
  public static final int MAX_EXTENSION_COUNT = 3;
  public static final int MAX_ADDED_DAYS = 10;
  private static final List<BookingStatus> HOLDING_STATUSES = List.of(BookingStatus.BOOKED, BookingStatus.ON_TRIP);

  private final BookingRepository bookingRepository;
  private final CarRepository carRepository;
  private final BookingExtensionRepository bookingExtensionRepository;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      CarRepository carRepository,
      BookingExtensionRepository bookingExtensionRepository,
      @Value("${cargo.today:2026-12-18}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.carRepository = carRepository;
    this.bookingExtensionRepository = bookingExtensionRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  /**
   * Two bookings of the same car need at least one free day between them (cleaning day).
   * Both periods include their first and last day.
   */
  public static boolean tooClose(LocalDate startA, LocalDate endA, LocalDate startB, LocalDate endB) {
    return !startA.isAfter(endB.plusDays(1)) && !startB.isAfter(endA.plusDays(1));
  }

  public List<Car> listCars() {
    return carRepository.findAllByOrderByIdAsc();
  }

  /** Parse a whole number >= 1. Missing parameter uses the default; huge page numbers stay huge. */
  private long parseWholeNumber(String raw, long defaultValue, String fieldName) {
    if (raw == null) {
      return defaultValue;
    }
    if (!raw.matches("-?\\d+")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a whole number");
    }
    long value;
    try {
      value = Long.parseLong(raw);
    } catch (NumberFormatException ex) {
      value = raw.startsWith("-") ? -1 : Long.MAX_VALUE;
    }
    if (value < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be 1 or more");
    }
    return value;
  }

  /** extraDays must be a JSON whole number from 1 to MAX_ADDED_DAYS (2.5 or "3" are rejected). */
  private int parseExtraDays(JsonNode raw) {
    if (raw == null || raw.isNull()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays is required");
    }
    if (!raw.isIntegralNumber() || !raw.canConvertToInt()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be a whole number");
    }
    int value = raw.intValue();
    if (value < 1 || value > MAX_ADDED_DAYS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be between 1 and " + MAX_ADDED_DAYS);
    }
    return value;
  }

  private int parseKmDriven(JsonNode raw) {
    if (raw == null || raw.isNull()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kmDriven is required");
    }
    if (!raw.isIntegralNumber() || !raw.canConvertToInt()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kmDriven must be a whole number");
    }
    int value = raw.intValue();
    if (value < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kmDriven must be 0 or more");
    }
    return value;
  }

  private String parseReturnTime(JsonNode raw) {
    if (raw == null || raw.isNull() || !raw.isTextual()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "returnTime is required");
    }
    String value = raw.textValue();
    if (!value.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "returnTime must be HH:mm between 00:00 and 23:59");
    }
    return value;
  }

  /** Added days 1-2 cost 100% of the daily rate, from the 3rd added day 75% (per extension). */
  public static int calculateExtensionFee(int dailyRate, int addedDays) {
    long fullDays = Math.min(addedDays, 2);
    long discountedDays = Math.max(0, addedDays - 2);
    long fee = fullDays * dailyRate + discountedDays * dailyRate * 75 / 100;
    return (int) fee;
  }

  public Map<String, Object> listBookings(String statusFilter, String carTypeFilter, String rawPage, String rawSize) {
    BookingStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = BookingStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    CarType carType = null;
    if (carTypeFilter != null && !carTypeFilter.isEmpty()) {
      try {
        carType = CarType.valueOf(carTypeFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid carType filter");
      }
    }
    long page = parseWholeNumber(rawPage, 1, "page");
    long size = parseWholeNumber(rawSize, DEFAULT_PAGE_SIZE, "size");
    if (size > MAX_PAGE_SIZE) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "size must be between 1 and " + MAX_PAGE_SIZE);
    }

    List<Booking> bookings = bookingRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final BookingStatus targetStatus = status;
      bookings = bookings.stream().filter(b -> b.getStatus() == targetStatus).toList();
    }
    if (carType != null) {
      final CarType targetType = carType;
      bookings = bookings.stream().filter(b -> b.getCar().getCarType() == targetType).toList();
    }

    int totalItems = bookings.size();
    int totalPages = totalItems == 0 ? 0 : (int) ((totalItems + size - 1) / size);
    List<Booking> pageItems;
    if (totalItems == 0 || page > totalPages) {
      pageItems = List.of();
    } else {
      int fromIndex = (int) ((page - 1) * size);
      int toIndex = (int) Math.min(fromIndex + size, totalItems);
      pageItems = bookings.subList(fromIndex, toIndex);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("bookings", pageItems);
    result.put("page", page);
    result.put("size", size);
    result.put("totalItems", totalItems);
    result.put("totalPages", totalPages);
    return result;
  }

  private Booking findBooking(String rawId) {
    Long bookingId;
    try {
      bookingId = Long.valueOf(rawId);
    } catch (RuntimeException ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Booking not found");
    }
    return bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
  }

  public Booking pickUpCar(String rawId) {
    Booking booking = findBooking(rawId);
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED bookings can be picked up");
    }
    long daysSinceStart = ChronoUnit.DAYS.between(booking.getStartDate(), getToday());
    if (daysSinceStart < 0 || daysSinceStart > MAX_PICKUP_DELAY_DAYS) {
      throw new ApiException(HttpStatus.CONFLICT, "Pick-up is only allowed on the start date or the day after");
    }
    booking.setStatus(BookingStatus.ON_TRIP);
    return bookingRepository.save(booking);
  }

  public Map<String, Object> getBookingDetail(String rawId) {
    Booking booking = findBooking(rawId);
    List<BookingExtension> history =
        bookingExtensionRepository.findByBookingIdOrderByIdAsc(booking.getId());
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("booking", booking);
    result.put("history", history);
    return result;
  }

  @Transactional
  public Map<String, Object> extendBooking(String rawId, JsonNode rawExtraDays) {
    int addedDays = parseExtraDays(rawExtraDays);
    Booking booking = findBooking(rawId);
    if (booking.getStatus() != BookingStatus.BOOKED && booking.getStatus() != BookingStatus.ON_TRIP) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED or ON_TRIP bookings can be extended");
    }
    LocalDate today = getToday();
    LocalDate oldEndDate = booking.getEndDate();
    if (oldEndDate.isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Booking is overdue; return the car instead of extending");
    }
    if (booking.getExtensionCount() >= MAX_EXTENSION_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum extension limit (3) reached");
    }
    LocalDate newEndDate = oldEndDate.plusDays(addedDays);
    if (hasConflict(booking.getCar().getId(), booking.getId(), booking.getStartDate(), newEndDate)) {
      throw new ApiException(HttpStatus.CONFLICT, "Car is booked too close to the new end date (one cleaning day is needed)");
    }

    int fee = calculateExtensionFee(booking.getCar().getDailyRate(), addedDays);
    booking.setEndDate(newEndDate);
    booking.setExtensionCount(booking.getExtensionCount() + 1);
    booking.setExtensionFee(booking.getExtensionFee() + fee);
    Booking saved = bookingRepository.save(booking);

    BookingExtension extension = new BookingExtension();
    extension.setBookingId(booking.getId());
    extension.setOldEndDate(oldEndDate);
    extension.setNewEndDate(newEndDate);
    extension.setAddedDays(addedDays);
    extension.setFee(fee);
    extension.setCreatedAt(today);
    bookingExtensionRepository.save(extension);

    List<BookingExtension> history =
        bookingExtensionRepository.findByBookingIdOrderByIdAsc(booking.getId());
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("booking", saved);
    result.put("fee", fee);
    result.put("history", history);
    return result;
  }

  public Map<String, Object> returnCar(String rawId, JsonNode rawKmDriven, JsonNode rawReturnTime) {
    int kmDriven = parseKmDriven(rawKmDriven);
    String returnTime = parseReturnTime(rawReturnTime);
    Booking booking = findBooking(rawId);
    if (booking.getStatus() != BookingStatus.ON_TRIP) {
      throw new ApiException(HttpStatus.CONFLICT, "Only ON_TRIP bookings can be returned");
    }

    LocalDate today = getToday();
    LocalDate endDate = booking.getEndDate();
    long lateDays = Math.max(0, ChronoUnit.DAYS.between(endDate, today));
    // Self-decided rule (SPECIFICATION.md 3.2): returning on endDate after 18:00 counts one extra late day.
    if (today.equals(endDate) && returnTime.compareTo("18:00") > 0) {
      lateDays += 1;
    }

    long rentalDays = ChronoUnit.DAYS.between(booking.getStartDate(), endDate) + 1;
    long freeKm = rentalDays * 250;
    long extraKm = Math.max(0, kmDriven - freeKm);
    long dailyRate = booking.getCar().getDailyRate();
    long lateFee = lateDays * dailyRate * 3 / 2;
    long extraKmFee = extraKm * 4000;
    long subtotal = (long) booking.getRentalFee() + booking.getExtensionFee() + lateFee + extraKmFee;
    long serviceFee = subtotal * 4 / 100000 * 1000;
    long totalAmount = subtotal + serviceFee;

    booking.setLateFee((int) lateFee);
    booking.setKmDriven(kmDriven);
    booking.setExtraKmFee((int) extraKmFee);
    booking.setServiceFee((int) serviceFee);
    booking.setTotalAmount((int) totalAmount);
    booking.setReturnTime(returnTime);
    booking.setReturnedDate(today);
    booking.setStatus(BookingStatus.RETURNED);
    Booking saved = bookingRepository.save(booking);

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("booking", saved);
    result.put("subtotal", subtotal);
    result.put("lateDays", lateDays);
    return result;
  }

  public Map<String, Object> monthlyReport(String month) {
    if (month == null || !month.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "month must be YYYY-MM");
    }
    YearMonth target = YearMonth.parse(month);

    Map<String, Object> byCarType = new LinkedHashMap<>();
    Map<CarType, long[]> totalsByType = new LinkedHashMap<>();
    for (CarType type : List.of(CarType.SEDAN, CarType.SUV, CarType.MPV)) {
      totalsByType.put(type, new long[] {0, 0});
      Map<String, Object> entry = new LinkedHashMap<>();
      entry.put("returnedCount", 0L);
      entry.put("revenue", 0L);
      byCarType.put(type.name(), entry);
    }

    long totalReturnedCount = 0;
    long totalRevenue = 0;
    for (Booking booking : bookingRepository.findAllByOrderByIdAsc()) {
      if (booking.getStatus() != BookingStatus.RETURNED || booking.getReturnedDate() == null) {
        continue;
      }
      if (!YearMonth.from(booking.getReturnedDate()).equals(target)) {
        continue;
      }
      long[] totals = totalsByType.get(booking.getCar().getCarType());
      totals[0] += 1;
      totals[1] += booking.getTotalAmount();
      totalReturnedCount += 1;
      totalRevenue += booking.getTotalAmount();
    }
    for (Map.Entry<CarType, long[]> entry : totalsByType.entrySet()) {
      Map<String, Object> values = new LinkedHashMap<>();
      values.put("returnedCount", entry.getValue()[0]);
      values.put("revenue", entry.getValue()[1]);
      byCarType.put(entry.getKey().name(), values);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("month", target.toString());
    result.put("byCarType", byCarType);
    result.put("totalReturnedCount", totalReturnedCount);
    result.put("totalRevenue", totalRevenue);
    return result;
  }

  private boolean hasConflict(Long carId, Long ignoredBookingId, LocalDate start, LocalDate end) {
    return bookingRepository.findByCarIdAndStatusIn(carId, HOLDING_STATUSES).stream()
        .filter(other -> !other.getId().equals(ignoredBookingId))
        .anyMatch(other -> tooClose(start, end, other.getStartDate(), other.getEndDate()));
  }

  public Booking createBooking(CreateBookingRequest request) {
    if (request == null || request.getCustomerName() == null || request.getCustomerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "customerName is required");
    }
    if (request.getCarId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "carId is required");
    }
    Car car = carRepository.findById(request.getCarId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Car not found"));
    LocalDate startDate = parseStrictDate(request.getStartDate(), "startDate");
    LocalDate endDate = parseStrictDate(request.getEndDate(), "endDate");
    if (startDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startDate cannot be in the past");
    }
    if (endDate.isBefore(startDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "endDate cannot be before startDate");
    }
    long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
    if (days > MAX_BOOKING_DAYS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A booking lasts at most 30 days");
    }
    if (hasConflict(car.getId(), -1L, startDate, endDate)) {
      throw new ApiException(HttpStatus.CONFLICT, "Car is booked too close to this period (one cleaning day is needed)");
    }

    Booking booking = new Booking();
    booking.setCar(car);
    booking.setCustomerName(request.getCustomerName().trim());
    booking.setStartDate(startDate);
    booking.setEndDate(endDate);
    booking.setRentalFee((int) days * car.getDailyRate());
    booking.setStatus(BookingStatus.BOOKED);
    return bookingRepository.save(booking);
  }
}
