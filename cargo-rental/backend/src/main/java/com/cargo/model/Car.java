package com.cargo.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cars")
public class Car {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "car_type", nullable = false, length = 10)
  private CarType carType;

  @Column(name = "daily_rate", nullable = false)
  private int dailyRate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public CarType getCarType() { return carType; }
  public void setCarType(CarType carType) { this.carType = carType; }

  public int getDailyRate() { return dailyRate; }
  public void setDailyRate(int dailyRate) { this.dailyRate = dailyRate; }
}
