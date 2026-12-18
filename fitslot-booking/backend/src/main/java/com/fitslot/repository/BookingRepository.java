package com.fitslot.repository;

import com.fitslot.model.Booking;
import com.fitslot.model.BookingStatus;
import com.fitslot.model.ClassCategory;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  @Query("""
      select b from Booking b join fetch b.trainer t
      where (:status is null or b.status = :status)
        and (:category is null or t.category = :category)
      order by b.sessionDate, b.startTime, b.id
      """)
  List<Booking> search(BookingStatus status, ClassCategory category);

  @Query("""
      select b from Booking b join fetch b.trainer
      where b.sessionDate between :first and :last and b.status <> com.fitslot.model.BookingStatus.BOOKED
      """)
  List<Booking> completedOrCancelled(LocalDate first, LocalDate last);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Booking b join fetch b.trainer where b.id = :id")
  Optional<Booking> findForUpdate(Long id);

  List<Booking> findByTrainerIdAndSessionDateAndStatusIn(Long trainerId, LocalDate sessionDate, List<BookingStatus> statuses);
}
