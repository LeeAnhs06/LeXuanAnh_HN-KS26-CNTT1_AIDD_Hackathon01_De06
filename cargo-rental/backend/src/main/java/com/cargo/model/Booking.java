package com.cargo.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "car_id", nullable = false)
  private Car car;

  @Column(name = "customer_name", nullable = false, length = 100)
  private String customerName;

  @Column(name = "start_date", nullable = false)
  private LocalDate startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDate endDate;

  @Column(name = "rental_fee", nullable = false)
  private int rentalFee;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private BookingStatus status = BookingStatus.BOOKED;

  @Column(name = "extension_count", nullable = false)
  private int extensionCount = 0;

  @Column(name = "extension_fee", nullable = false)
  private int extensionFee = 0;

  @Column(name = "late_fee", nullable = false)
  private int lateFee = 0;

  @Column(name = "km_driven", nullable = false)
  private int kmDriven = 0;

  @Column(name = "extra_km_fee", nullable = false)
  private int extraKmFee = 0;

  @Column(name = "service_fee", nullable = false)
  private int serviceFee = 0;

  @Column(name = "total_amount", nullable = false)
  private int totalAmount = 0;

  @Column(name = "returned_date")
  private LocalDate returnedDate;

  @Column(name = "return_time", length = 5)
  private String returnTime;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Car getCar() { return car; }
  public void setCar(Car car) { this.car = car; }

  public String getCustomerName() { return customerName; }
  public void setCustomerName(String customerName) { this.customerName = customerName; }

  public LocalDate getStartDate() { return startDate; }
  public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

  public LocalDate getEndDate() { return endDate; }
  public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

  public int getRentalFee() { return rentalFee; }
  public void setRentalFee(int rentalFee) { this.rentalFee = rentalFee; }

  public BookingStatus getStatus() { return status; }
  public void setStatus(BookingStatus status) { this.status = status; }

  public int getExtensionCount() { return extensionCount; }
  public void setExtensionCount(int extensionCount) { this.extensionCount = extensionCount; }

  public int getExtensionFee() { return extensionFee; }
  public void setExtensionFee(int extensionFee) { this.extensionFee = extensionFee; }

  public int getLateFee() { return lateFee; }
  public void setLateFee(int lateFee) { this.lateFee = lateFee; }

  public int getKmDriven() { return kmDriven; }
  public void setKmDriven(int kmDriven) { this.kmDriven = kmDriven; }

  public int getExtraKmFee() { return extraKmFee; }
  public void setExtraKmFee(int extraKmFee) { this.extraKmFee = extraKmFee; }

  public int getServiceFee() { return serviceFee; }
  public void setServiceFee(int serviceFee) { this.serviceFee = serviceFee; }

  public int getTotalAmount() { return totalAmount; }
  public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }

  public LocalDate getReturnedDate() { return returnedDate; }
  public void setReturnedDate(LocalDate returnedDate) { this.returnedDate = returnedDate; }

  public String getReturnTime() { return returnTime; }
  public void setReturnTime(String returnTime) { this.returnTime = returnTime; }
}
