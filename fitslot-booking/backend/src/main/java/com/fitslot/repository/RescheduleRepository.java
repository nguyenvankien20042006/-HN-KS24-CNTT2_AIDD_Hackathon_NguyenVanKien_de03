package com.fitslot.repository;

import com.fitslot.model.RescheduleEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RescheduleRepository extends JpaRepository<RescheduleEntry, Long> {
  List<RescheduleEntry> findByBookingIdOrderById(Long bookingId);
}
