package com.fitslot.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "reschedule_history")
public class RescheduleEntry {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @JsonIgnore
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id")
  private Booking booking;

  @Column(nullable = false)
  private LocalDate oldDate;
  @Column(nullable = false)
  private LocalTime oldStartTime;
  @Column(nullable = false)
  private LocalDate newDate;
  @Column(nullable = false)
  private LocalTime newStartTime;
  @Column(nullable = false)
  private int fee;
  @Column(nullable = false)
  private LocalDate changedDate;

  protected RescheduleEntry() {}

  public RescheduleEntry(Booking booking, LocalDate date, LocalTime time, int fee, LocalDate today) {
    this.booking = booking;
    oldDate = booking.getSessionDate();
    oldStartTime = booking.getStartTime();
    newDate = date;
    newStartTime = time;
    this.fee = fee;
    changedDate = today;
  }

  public Long getId() { return id; }
  public LocalDate getOldDate() { return oldDate; }
  @JsonFormat(pattern = "HH:mm")
  public LocalTime getOldStartTime() { return oldStartTime; }
  public LocalDate getNewDate() { return newDate; }
  @JsonFormat(pattern = "HH:mm")
  public LocalTime getNewStartTime() { return newStartTime; }
  public int getFee() { return fee; }
  public LocalDate getChangedDate() { return changedDate; }
}
