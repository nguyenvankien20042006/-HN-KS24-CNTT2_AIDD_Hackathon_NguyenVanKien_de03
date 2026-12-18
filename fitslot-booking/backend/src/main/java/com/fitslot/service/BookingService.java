package com.fitslot.service;

import com.fitslot.dto.CreateBookingRequest;
import com.fitslot.exception.ApiException;
import com.fitslot.model.Booking;
import com.fitslot.model.BookingStatus;
import com.fitslot.model.Trainer;
import com.fitslot.model.ClassCategory;
import com.fitslot.model.CancelledBy;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import com.fitslot.model.RescheduleEntry;
import com.fitslot.repository.RescheduleRepository;
import org.springframework.transaction.annotation.Transactional;
import com.fitslot.repository.BookingRepository;
import com.fitslot.repository.TrainerRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class BookingService {
  public static final LocalTime OPENING_TIME = LocalTime.of(6, 0);
  public static final LocalTime CLOSING_TIME = LocalTime.of(22, 0);
  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.BOOKED, BookingStatus.CHECKED_IN);

  private final BookingRepository bookingRepository;
  private final TrainerRepository trainerRepository;
  private final RescheduleRepository reschedules;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      TrainerRepository trainerRepository,
      RescheduleRepository reschedules,
      @Value("${fitslot.today:2026-12-22}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.trainerRepository = trainerRepository;
    this.reschedules = reschedules;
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

  /** HH:mm, minutes 00 or 30, the session starts at 06:00 or later and ends at 22:00 or earlier. */
  public LocalTime parseStartTime(String rawTime, String fieldName, int sessionMinutes) {
    if (rawTime == null || !rawTime.matches("^\\d{2}:\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid HH:mm time");
    }
    LocalTime time;
    try {
      time = LocalTime.parse(rawTime);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid time");
    }
    if (time.getMinute() != 0 && time.getMinute() != 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must start on the hour or half hour");
    }
    if (time.isBefore(OPENING_TIME) || time.isAfter(CLOSING_TIME.minusMinutes(sessionMinutes))) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "The session must start at 06:00 or later and end by 22:00");
    }
    return time;
  }

  /** Each session runs from its start (included) to its end (excluded): 08:00-09:00 and 09:00-10:00 do not overlap. */
  public static boolean timesOverlap(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) {
    return startA.isBefore(endB) && startB.isBefore(endA);
  }

  public List<Trainer> listTrainers() {
    return trainerRepository.findAllByOrderByIdAsc();
  }

  /** Sessions are listed by session date, then start time (earliest first), then id. */
  public List<Booking> listBookings(String statusFilter, String categoryFilter) {
    BookingStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = BookingStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    try {
      ClassCategory category = categoryFilter == null ? null : ClassCategory.valueOf(categoryFilter);
      return bookingRepository.search(status, category);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid category filter");
    }
  }

  private Booking requireBooked(Long id) {
    Booking booking = bookingRepository.findForUpdate(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED sessions can be changed");
    }
    return booking;
  }

  @Transactional
  public Booking checkIn(Long id) {
    Booking booking = requireBooked(id);
    if (!booking.getSessionDate().equals(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in is only allowed on the session date");
    }
    booking.setStatus(BookingStatus.CHECKED_IN);
    return booking;
  }

  private boolean trainerIsBusy(Trainer trainer, LocalDate date, LocalTime start, Long excludedId) {
    LocalTime end = start.plusMinutes(trainer.getSessionMinutes());
    return bookingRepository.findByTrainerIdAndSessionDateAndStatusIn(trainer.getId(), date, ACTIVE_STATUSES).stream()
        .filter(other -> !other.getId().equals(excludedId))
        .anyMatch(other -> timesOverlap(start, end, other.getStartTime(), other.getEndTime()));
  }

  private static int roundedFee(int price, int percent) {
    // One unit is 1000 VND x 100 percent points. Add half a unit before integer division.
    return Math.toIntExact(((long) price * percent + 50_000) / 100_000 * 1_000);
  }

  public record RescheduleResult(Booking booking, int fee, List<RescheduleEntry> history) {}

  public List<RescheduleEntry> history(Long id) {
    if (!bookingRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Booking not found");
    }
    return reschedules.findByBookingIdOrderById(id);
  }

  @Transactional
  public RescheduleResult reschedule(Long id, String newDate, String newStartTime) {
    Booking booking = requireBooked(id);
    if (!booking.getSessionDate().isAfter(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Only future sessions can be rescheduled");
    }
    if (booking.getRescheduleCount() >= 2) {
      throw new ApiException(HttpStatus.CONFLICT, "Reschedule limit reached");
    }
    LocalDate date = parseStrictDate(newDate, "newDate");
    if (!date.isAfter(getToday()) || date.isAfter(booking.getSessionDate().plusDays(7))) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a future date within 7 days after the current session");
    }
    Trainer trainer = booking.getTrainer();
    LocalTime time = parseStartTime(newStartTime, "newStartTime", trainer.getSessionMinutes());
    if (date.equals(booking.getSessionDate()) && time.equals(booking.getStartTime())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a different date or time");
    }
    if (trainerIsBusy(trainer, date, time, id)) {
      throw new ApiException(HttpStatus.CONFLICT, "The trainer already has a session at this time");
    }

    int percent = time.getHour() < 12 ? 10 : time.getHour() < 17 ? 20 : 30;
    int fee = roundedFee(booking.getPrice(), percent);
    reschedules.save(new RescheduleEntry(booking, date, time, fee, getToday()));
    booking.setSessionDate(date);
    booking.setStartTime(time);
    booking.setRescheduleCount(booking.getRescheduleCount() + 1);
    booking.setRescheduleFee(booking.getRescheduleFee() + fee);
    return new RescheduleResult(booking, fee, reschedules.findByBookingIdOrderById(id));
  }

  @Transactional
  public Booking cancel(Long id, String cancelledBy) {
    Booking booking = requireBooked(id);
    if (!"MEMBER".equals(cancelledBy) && !"GYM".equals(cancelledBy)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "cancelledBy must be MEMBER or GYM");
    }
    long notice = ChronoUnit.DAYS.between(getToday(), booking.getSessionDate());
    if (notice < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Confirm a no-show for a past session");
    }
    CancelledBy party = CancelledBy.valueOf(cancelledBy);
    int percent = party == CancelledBy.GYM || notice >= 3 ? 0 : notice == 0 ? 50 : 30;
    return finishCancellation(booking, party, roundedFee(booking.getPrice(), percent));
  }

  @Transactional
  public Booking markAbsent(Long id) {
    Booking booking = requireBooked(id);
    if (!booking.getSessionDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Only past sessions can be marked absent");
    }
    return finishCancellation(booking, CancelledBy.MEMBER, booking.getPrice());
  }

  private Booking finishCancellation(Booking booking, CancelledBy party, int penalty) {
    int extraRefund = party == CancelledBy.GYM ? booking.getRescheduleFee() : 0;
    booking.setCancelFee(penalty);
    booking.setRefundAmount(booking.getPrice() - penalty + extraRefund);
    booking.setCancelledBy(party);
    booking.setCancelledDate(getToday());
    booking.setStatus(BookingStatus.CANCELLED);
    return booking;
  }

  public record CategoryReport(ClassCategory category, int checkedIn, int cancelled, long revenue) {
    CategoryReport include(Booking booking) {
      long amount = (long) booking.getPrice() + booking.getRescheduleFee() - booking.getRefundAmount();
      return new CategoryReport(category,
          checkedIn + (booking.getStatus() == BookingStatus.CHECKED_IN ? 1 : 0),
          cancelled + (booking.getStatus() == BookingStatus.CANCELLED ? 1 : 0),
          revenue + amount);
    }
  }

  public List<CategoryReport> report(String rawMonth) {
    if (rawMonth == null || !rawMonth.matches("[0-9]{4}-(0[1-9]|1[0-2])") || rawMonth.startsWith("0000")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "month must be a valid YYYY-MM");
    }
    YearMonth month = YearMonth.parse(rawMonth);
    EnumMap<ClassCategory, CategoryReport> totals = new EnumMap<>(ClassCategory.class);
    for (ClassCategory category : ClassCategory.values()) {
      totals.put(category, new CategoryReport(category, 0, 0, 0));
    }
    for (Booking booking : bookingRepository.completedOrCancelled(month.atDay(1), month.atEndOfMonth())) {
      ClassCategory category = booking.getTrainer().getCategory();
      totals.put(category, totals.get(category).include(booking));
    }
    return List.copyOf(totals.values());
  }

  @Transactional
  public Booking createBooking(CreateBookingRequest request) {
    if (request == null || request.getMemberName() == null || request.getMemberName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "memberName is required");
    }
    if (request.getTrainerId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "trainerId is required");
    }
    Trainer trainer = trainerRepository.findById(request.getTrainerId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Trainer not found"));
    LocalDate sessionDate = parseStrictDate(request.getSessionDate(), "sessionDate");
    if (sessionDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "sessionDate cannot be in the past");
    }
    LocalTime startTime = parseStartTime(request.getStartTime(), "startTime", trainer.getSessionMinutes());
    if (trainerIsBusy(trainer, sessionDate, startTime, null)) {
      throw new ApiException(HttpStatus.CONFLICT, "The trainer already has a session at this time");
    }

    Booking booking = new Booking();
    booking.setTrainer(trainer);
    booking.setMemberName(request.getMemberName().trim());
    booking.setSessionDate(sessionDate);
    booking.setStartTime(startTime);
    booking.setPrice(trainer.getSessionPrice());
    booking.setStatus(BookingStatus.BOOKED);
    return bookingRepository.save(booking);
  }
}
