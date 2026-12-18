package com.cargo.repository;

import com.cargo.model.Booking;
import com.cargo.model.BookingStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  List<Booking> findAllByOrderByIdAsc();

  List<Booking> findByCarIdAndStatusIn(Long carId, List<BookingStatus> statuses);
}
