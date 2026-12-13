package proiect_ispgl.proiect_ispgl.Service;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;
import proiect_ispgl.proiect_ispgl.Model.SpecialVisitDay;
import proiect_ispgl.proiect_ispgl.Model.VisitBooking;
import proiect_ispgl.proiect_ispgl.Model.VisitSchedule;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereAdoptieRepository;
import proiect_ispgl.proiect_ispgl.Repository.SpecialVisitDayRepository;
import proiect_ispgl.proiect_ispgl.Repository.VisitBookingRepository;
import proiect_ispgl.proiect_ispgl.Repository.VisitScheduleRepository;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class VisitCalendarService {
    static final ZoneId VISIT_ZONE = ZoneId.of("Europe/Bucharest");
    private static final DateTimeFormatter SLOT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final String VISIT_ACTION = "vizita";
    private static final String CONFIRMED = "confirmata";
    private static final String CANCELLED = "anulata";
    private static final String COMPLETED = "finalizata";
    private static final Set<String> VISIT_ACTIONS = Set.of(VISIT_ACTION, "vizita_adoptie", "vizita_pre_adoptie",
            "vizita_preadoptie", "pre_adoptie", "preadoptie", "adoptie", "visit", "adoption", "adoption_visit", "pre_adoption_visit");
    private static final Set<String> RELEASED_STATUSES = Set.of("cancelled", "canceled", "anulat", "anulata", "rejected",
            "respins", "respinsa", "refuzat", "refuzata", "declined");

    public record Hours(
            @NotNull @JsonFormat(pattern = "HH:mm") LocalTime start,
            @NotNull @JsonFormat(pattern = "HH:mm") LocalTime end,
            @NotNull @Min(5) @Max(240) Integer duration,
            @NotNull @Min(1) @Max(100) Integer limit
    ) {}

    public record WeeklyHours(@NotNull @Valid Hours hours,
                              @NotEmpty @Size(max = 7) List<@NotNull @Min(0) @Max(6) Integer> weekdays) {}

    public record DayChange(@NotNull DayAction action, @Valid Hours hours) {}
    public enum DayAction { BLOCK, REOPEN, SPECIAL, REGULAR }

    public record CalendarSettings(WeeklyHours schedule, List<LocalDate> blockedDays, Map<LocalDate, Hours> dayHours) {}
    public record Slot(String time, boolean available) {}
    public record DayAvailability(LocalDate dateStr, int dayNumber, String status, List<Slot> slots) {}
    public record MonthAvailability(Map<LocalDate, DayAvailability> days) {}

    private record BookingKey(Integer userId, Integer animalId, LocalDate date, LocalTime time) {}
    private record Visit(LocalTime time, Integer duration) {}
    private record VisitTime(LocalDate date, LocalTime time) {}

    private final CentruAnimaleRepository centers;
    private final ShelterAccountService accounts;
    private final AnimalRepository animals;
    private final VisitScheduleRepository schedules;
    private final SpecialVisitDayRepository specialDays;
    private final VisitBookingRepository bookings;
    private final CerereAdoptieRepository requests;

    public VisitCalendarService(CentruAnimaleRepository centers, ShelterAccountService accounts, AnimalRepository animals,
                                VisitScheduleRepository schedules, SpecialVisitDayRepository specialDays,
                                VisitBookingRepository bookings, CerereAdoptieRepository requests) {
        this.centers = centers;
        this.accounts = accounts;
        this.animals = animals;
        this.schedules = schedules;
        this.specialDays = specialDays;
        this.bookings = bookings;
        this.requests = requests;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CalendarSettings getSettings(long userId) {
        return centers.findByIdUtilizator((int) userId).map(center -> readSettings(center.getIdCentru()))
                .orElseGet(() -> new CalendarSettings(null, List.of(), Map.of()));
    }

    @Transactional
    public CalendarSettings saveWeekly(long userId, WeeklyHours settings) {
        Hours hours = requireValidHours(settings.hours());
        int centerId = lockAccountCenter(userId);
        var schedule = schedules.findByCenterId(centerId).orElseGet(VisitSchedule::new);
        schedule.setCenterId(centerId);
        schedule.setOpens(hours.start());
        schedule.setCloses(hours.end());
        schedule.setDuration(hours.duration());
        schedule.setLimit(hours.limit());
        schedule.setWeekdays(settings.weekdays().stream().distinct().sorted().toList());
        schedules.save(schedule);
        return readSettings(centerId);
    }

    @Transactional
    public CalendarSettings changeDay(long userId, LocalDate date, DayChange change) {
        Hours specialHours = change.action() == DayAction.SPECIAL ? requireValidHours(change.hours()) : null;
        int centerId = lockAccountCenter(userId);
        var existing = specialDays.findByCenterIdAndDate(centerId, date);
        switch (change.action()) {
            case REGULAR -> existing.ifPresent(specialDays::delete);
            case REOPEN -> existing.ifPresent(day -> {
                if (hasSpecialHours(day)) day.setBlocked(false);
                else specialDays.delete(day);
            });
            case BLOCK, SPECIAL -> {
                SpecialVisitDay day = existing.orElseGet(SpecialVisitDay::new);
                day.setCenterId(centerId);
                day.setDate(date);
                day.setBlocked(change.action() == DayAction.BLOCK);
                if (specialHours != null) {
                    day.setOpens(specialHours.start());
                    day.setCloses(specialHours.end());
                    day.setDuration(specialHours.duration());
                    day.setLimit(specialHours.limit());
                }
                specialDays.save(day);
            }
        }
        return readSettings(centerId);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public MonthAvailability getAvailability(long animalId, YearMonth month) {
        var animal = animals.findById(animalId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Integer centerId = isAdopted(animal.getStatus()) ? null : animal.getCenterId();
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        WeeklyHours schedule = centerId == null ? null : readWeekly(centerId);
        Map<LocalDate, SpecialVisitDay> exceptions = centerId == null ? Map.of() :
                specialDays.findByCenterIdAndDateBetween(centerId, start, end).stream()
                        .collect(Collectors.toMap(SpecialVisitDay::getDate, Function.identity()));
        Map<LocalDate, List<Visit>> occupied = centerId == null ? Map.of() : readVisits(centerId, start, end, null, null);
        LocalDateTime now = LocalDateTime.now(VISIT_ZONE);

        Map<LocalDate, DayAvailability> days = new LinkedHashMap<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            days.put(date, availabilityForDay(date, schedule, exceptions.get(date),
                    occupied.getOrDefault(date, List.of()), now, now.plusMinutes(30)));
        }
        return new MonthAvailability(days);
    }

    @Transactional
    public Integer reserve(int userId, int animalId, String dateText, String timeText) {
        VisitTime visit = parseVisitTime(dateText, timeText);
        Integer centerId = findAnimalCenter(animalId);
        if (centerId == null) throw slotUnavailable();
        lockCenter(centerId);
        if (isAdopted(animals.findCurrentStatus((long) animalId))) throw slotUnavailable();
        int duration = requireAvailableVisit(centerId, visit, 30, null, null);
        return bookings.save(newBooking(userId, animalId, centerId, visit, duration, "in_asteptare")).getId();
    }

    void confirmVisit(CerereAdoptie request, int centerId) {
        VisitTime visit = parseVisitTime(request.getDataVizita(), request.getOraVizita());
        VisitBooking booking = findRequestBooking(request, centerId);
        if (booking == null && request.getProgramareId() != null) throw slotUnavailable();
        if (booking != null && !isOpenVisit(booking)) throw slotUnavailable();
        int duration = requireAvailableVisit(centerId, visit, 0, booking == null ? null : booking.getId(), request.getId());
        if (booking == null) {
            booking = newBooking(request.getUtilizatorId(), request.getAnimalId(), centerId, visit, duration, CONFIRMED);
        } else {
            booking.setCenterId(centerId);
            booking.setStatus(CONFIRMED);
            booking.setDuration(duration);
        }
        request.setProgramareId(bookings.save(booking).getId());
    }

    void cancelVisit(CerereAdoptie request, Integer centerId) {
        VisitBooking booking = findRequestBooking(request, centerId);
        if (booking != null && isOpenVisit(booking)) {
            booking.setStatus(CANCELLED);
            request.setProgramareId(booking.getId());
        }
    }

    void completeVisit(CerereAdoptie request, int centerId) {
        VisitBooking booking = findRequestBooking(request, centerId);
        if (booking == null || !isConfirmedVisit(booking)) throw slotUnavailable();
        booking.setStatus(COMPLETED);
        request.setProgramareId(booking.getId());
        for (VisitBooking other : bookings.findByAnimalId(request.getAnimalId())) {
            if (!other.getId().equals(booking.getId()) && matchesCenter(other, centerId) && isOpenVisit(other)) {
                other.setStatus(CANCELLED);
            }
        }
    }

    private VisitBooking findRequestBooking(CerereAdoptie request, Integer centerId) {
        if (request.getProgramareId() != null) {
            return bookings.findById(request.getProgramareId()).filter(booking -> matchesRequest(booking, request, centerId)).orElse(null);
        }
        return bookings.findByAnimalId(request.getAnimalId()).stream()
                .filter(booking -> matchesRequest(booking, request, centerId) && isOpenVisit(booking))
                .findFirst().orElse(null);
    }

    private static boolean matchesRequest(VisitBooking booking, CerereAdoptie request, Integer centerId) {
        if (!matchesCenter(booking, centerId) || !request.getUtilizatorId().equals(booking.getUserId())
                || !request.getAnimalId().equals(booking.getAnimalId())) return false;
        return isVisit(booking) && booking.getDate().toString().equals(request.getDataVizita())
                && request.getOraVizita() != null && booking.getTime().format(SLOT_TIME).equals(normalizeStoredTime(request.getOraVizita()));
    }

    boolean hasConfirmedVisit(int animalId, int centerId) {
        return bookings.findByAnimalId(animalId).stream().anyMatch(booking -> matchesCenter(booking, centerId)
                && isConfirmedVisit(booking));
    }

    private static String normalizeStoredTime(String time) {
        try {
            return LocalTime.parse(time.strip()).format(SLOT_TIME);
        } catch (DateTimeParseException invalid) {
            return "";
        }
    }

    private static boolean matchesCenter(VisitBooking booking, Integer centerId) {
        return booking.getCenterId() == null || booking.getCenterId().equals(centerId);
    }

    private int requireAvailableVisit(int centerId, VisitTime visit, int leadMinutes, Integer bookingId, Integer requestId) {
        WeeklyHours schedule = readWeekly(centerId);
        SpecialVisitDay exception = specialDays.findByCenterIdAndDate(centerId, visit.date()).orElse(null);
        List<Visit> occupied = readVisits(centerId, visit.date(), visit.date(), bookingId, requestId)
                .getOrDefault(visit.date(), List.of());
        LocalDateTime now = LocalDateTime.now(VISIT_ZONE);
        var day = availabilityForDay(visit.date(), schedule, exception, occupied, now, now.plusMinutes(leadMinutes));
        String requestedTime = visit.time().format(SLOT_TIME);
        if (day.slots().stream().noneMatch(slot -> slot.available() && slot.time().equals(requestedTime))) throw slotUnavailable();
        return effectiveHours(schedule, exception, visit.date()).duration();
    }

    private static VisitTime parseVisitTime(String dateText, String timeText) {
        if (dateText == null || timeText == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Visit date and time are required");
        try {
            LocalTime time = LocalTime.parse(timeText.strip());
            if (time.getSecond() != 0 || time.getNano() != 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Visit time must be in HH:mm format");
            }
            return new VisitTime(LocalDate.parse(dateText.strip()), time);
        } catch (DateTimeParseException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid visit date or time");
        }
    }

    private static VisitBooking newBooking(int userId, int animalId, int centerId, VisitTime visit, int duration, String status) {
        var booking = new VisitBooking();
        booking.setUserId(userId);
        booking.setAnimalId(animalId);
        booking.setCenterId(centerId);
        booking.setDate(visit.date());
        booking.setTime(visit.time());
        booking.setAction(VISIT_ACTION);
        booking.setStatus(status);
        booking.setDuration(duration);
        return booking;
    }

    private CalendarSettings readSettings(int centerId) {
        WeeklyHours weekly = readWeekly(centerId);
        var blocked = new ArrayList<LocalDate>();
        Map<LocalDate, Hours> dayHours = new LinkedHashMap<>();
        for (SpecialVisitDay day : specialDays.findByCenterIdOrderByDate(centerId)) {
            if (day.isBlocked()) blocked.add(day.getDate());
            if (hasSpecialHours(day)) {
                Hours hours = specialHours(weekly, day);
                if (usable(hours)) dayHours.put(day.getDate(), hours);
            }
        }
        return new CalendarSettings(weekly, blocked, dayHours);
    }

    private static final Pattern TIME_TOKEN = Pattern.compile("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b");

    private WeeklyHours readWeekly(int centerId) {
        return schedules.findByCenterId(centerId)
                .map(schedule -> new WeeklyHours(
                        new Hours(schedule.getOpens(), schedule.getCloses(), schedule.getDuration(), schedule.getLimit()),
                        schedule.getWeekdays().stream().map(day -> day % 7).distinct().toList()))
                .orElseGet(() -> centers.findById(centerId)
                        .map(center -> parseStandardSchedule(center.getProgramLucru()))
                        .orElse(null));
    }

    private static WeeklyHours parseStandardSchedule(String raw) {
        if (raw == null || raw.isBlank()) return null;

        List<LocalTime> times = new ArrayList<>();
        Matcher matcher = TIME_TOKEN.matcher(raw);
        while (matcher.find() && times.size() < 2) {
            times.add(LocalTime.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))));
        }
        LocalTime start = (times.size() == 2 && times.get(0).isBefore(times.get(1))) ? times.get(0) : LocalTime.of(9, 0);
        LocalTime end = (times.size() == 2 && times.get(0).isBefore(times.get(1))) ? times.get(1) : LocalTime.of(17, 0);

        String norm = Normalizer.normalize(raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        List<Integer> weekdays = parseWeekdays(norm);
        int stepMinutes = 60; // sau 90 pentru o oră și jumătate
        int maxVisits = (int) java.time.Duration.between(start, end).toMinutes() / stepMinutes;
        return new WeeklyHours(new Hours(start, end, stepMinutes, Math.max(1, maxVisits)), weekdays);
    }

    private static final Pattern DAY_RANGE = Pattern.compile(
            "(luni|marti|miercuri|joi|vineri|sambata|duminica)\\s*[-]\\s*(luni|marti|miercuri|joi|vineri|sambata|duminica)"
    );

    private static List<Integer> parseWeekdays(String norm) {
        String clean = norm.replaceAll("[\\u2010-\\u2015\\u2212]", "-").replaceAll("\\s+", " ");

        if (clean.contains("zilnic") || clean.matches(".*\\bl\\s*-\\s*d\\b.*")) {
            return List.of(1, 2, 3, 4, 5, 6, 0);
        }
        if (clean.matches(".*\\bl\\s*-\\s*s\\b.*")) {
            return List.of(1, 2, 3, 4, 5, 6);
        }
        if (clean.matches(".*\\bl\\s*-\\s*v\\b.*")) {
            return List.of(1, 2, 3, 4, 5);
        }

        List<String> order = List.of("luni", "marti", "miercuri", "joi", "vineri", "sambata", "duminica");
        List<Integer> codes = List.of(1, 2, 3, 4, 5, 6, 0);

        Matcher range = DAY_RANGE.matcher(clean);
        if (range.find()) {
            int startIdx = order.indexOf(range.group(1));
            int endIdx = order.indexOf(range.group(2));
            if (startIdx >= 0 && endIdx >= 0) {
                List<Integer> days = new ArrayList<>();
                int i = startIdx;
                while (true) {
                    days.add(codes.get(i));
                    if (i == endIdx) break;
                    i = (i + 1) % 7;
                }
                return days;
            }
        }

        List<Integer> found = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            if (clean.contains(order.get(i))) found.add(codes.get(i));
        }
        return found.isEmpty() ? List.of(1, 2, 3, 4, 5) : found;
    }

    private Map<LocalDate, List<Visit>> readVisits(int centerId, LocalDate start, LocalDate end,
                                                   Integer ignoredBooking, Integer ignoredRequest) {
        Map<LocalDate, List<Visit>> visits = new LinkedHashMap<>();
        Set<BookingKey> appointments = new HashSet<>();
        for (VisitBooking booking : bookings.findForCenterBetween(centerId, start, end)) {
            if (booking.getId().equals(ignoredBooking) || !isVisit(booking) || !occupiesSlot(booking.getStatus())) continue;
            appointments.add(new BookingKey(booking.getUserId(), booking.getAnimalId(), booking.getDate(), booking.getTime()));
            visits.computeIfAbsent(booking.getDate(), ignored -> new ArrayList<>())
                    .add(new Visit(booking.getTime(), booking.getDuration()));
        }

        // Requests created before programari was linked can still hold a time slot.
        for (var request : requests.findUnlinkedVisits(centerId, start.toString(), end.toString())) {
            if (request.getId().equals(ignoredRequest) || !occupiesSlot(request.getStatus())) continue;
            try {
                LocalDate date = LocalDate.parse(request.getDataVizita().strip());
                LocalTime time = LocalTime.parse(request.getOraVizita().strip());
                var appointment = new BookingKey(request.getUtilizatorId(), request.getAnimalId(), date, time);
                if (!appointments.contains(appointment)) {
                    visits.computeIfAbsent(date, ignored -> new ArrayList<>()).add(new Visit(time, null));
                }
            } catch (DateTimeParseException invalidLegacyVisit) {
                // This older request has no usable calendar interval.
            }
        }
        return visits;
    }

    private static DayAvailability availabilityForDay(LocalDate date, WeeklyHours schedule, SpecialVisitDay exception,
                                                       List<Visit> occupied, LocalDateTime now, LocalDateTime cutoff) {
        if (date.isBefore(now.toLocalDate())) return new DayAvailability(date, date.getDayOfMonth(), "closed", List.of());
        if (exception != null && exception.isBlocked()) return new DayAvailability(date, date.getDayOfMonth(), "full", List.of());
        Hours hours = effectiveHours(schedule, exception, date);
        if (!usable(hours)) return new DayAvailability(date, date.getDayOfMonth(), "closed", List.of());

        int durationSeconds = hours.duration() * 60;
        int opens = hours.start().toSecondOfDay();
        int closes = hours.end().toSecondOfDay();
        var slots = new ArrayList<Slot>();
        for (int start = opens; start + durationSeconds <= closes; start += durationSeconds) {
            LocalTime time = LocalTime.ofSecondOfDay(start);
            boolean available = occupied.size() < hours.limit() && date.atTime(time).isAfter(cutoff)
                    && !overlaps(start, durationSeconds, hours.duration(), occupied);
            slots.add(new Slot(time.format(SLOT_TIME), available));
        }
        String status = slots.stream().anyMatch(Slot::available) ? "available" : "full";
        return new DayAvailability(date, date.getDayOfMonth(), status, slots);
    }

    private static boolean overlaps(int start, int durationSeconds, int defaultDuration, List<Visit> visits) {
        return visits.stream().anyMatch(visit -> {
            int otherStart = visit.time().toSecondOfDay();
            int otherDuration = visit.duration() != null && visit.duration() > 0 ? visit.duration() : defaultDuration;
            return start < otherStart + Math.min(otherDuration, 1440) * 60 && otherStart < start + durationSeconds;
        });
    }

    private static Hours effectiveHours(WeeklyHours weekly, SpecialVisitDay exception, LocalDate date) {
        if (exception != null && hasSpecialHours(exception)) return specialHours(weekly, exception);
        return weekly != null && weekly.weekdays().contains(date.getDayOfWeek().getValue() % 7) ? weekly.hours() : null;
    }

    private static boolean hasSpecialHours(SpecialVisitDay day) {
        return day.getOpens() != null || day.getCloses() != null || day.getDuration() != null || day.getLimit() != null;
    }

    private static Hours specialHours(WeeklyHours weekly, SpecialVisitDay day) {
        if (weekly == null) return new Hours(day.getOpens(), day.getCloses(), day.getDuration(), day.getLimit());
        Hours regular = weekly.hours();
        return new Hours(day.getOpens() == null ? regular.start() : day.getOpens(),
                day.getCloses() == null ? regular.end() : day.getCloses(),
                day.getDuration() == null ? regular.duration() : day.getDuration(),
                day.getLimit() == null ? regular.limit() : day.getLimit());
    }

    private static boolean usable(Hours hours) {
        return hours != null && hours.start() != null && hours.end() != null && hours.duration() != null
                && hours.duration() >= 5 && hours.duration() <= 1440 && hours.limit() != null && hours.limit() > 0
                && hours.end().toSecondOfDay() - hours.start().toSecondOfDay() >= hours.duration() * 60;
    }

    private static Hours requireValidHours(Hours hours) {
        if (!usable(hours) || hours.start().getSecond() != 0 || hours.end().getSecond() != 0
                || hours.end().toSecondOfDay() - hours.start().toSecondOfDay() < hours.limit() * hours.duration() * 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid visiting hours");
        }
        return hours;
    }

    private Integer findAnimalCenter(long animalId) {
        var animal = animals.findById(animalId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return animal.getCenterId();
    }

    private int lockAccountCenter(long userId) {
        var center = accounts.findOrInitializeCenter(accounts.lockUser(userId));
        if (center.getIdCentru() == null) return centers.save(center).getIdCentru();
        lockCenter(center.getIdCentru());
        return center.getIdCentru();
    }

    private void lockCenter(int centerId) {
        centers.findForUpdateByIdCentru(centerId).orElseThrow(VisitCalendarService::slotUnavailable);
    }

    private static ResponseStatusException slotUnavailable() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Visit slot unavailable");
    }

    private static boolean occupiesSlot(String status) {
        return !RELEASED_STATUSES.contains(normalize(status));
    }

    static boolean isAdopted(String status) {
        String normalized = normalize(status);
        return "adoptat".equals(normalized) || "adopted".equals(normalized);
    }

    private static boolean isVisit(VisitBooking booking) {
        return isVisitAction(booking.getAction());
    }

    private static boolean isVisitAction(String rawAction) {
        String action = normalize(rawAction);
        return VISIT_ACTIONS.contains(action) || action.startsWith("vizita_");
    }

    static boolean isOpenVisit(VisitBooking booking) {
        return isOpenVisit(booking.getAction(), booking.getStatus());
    }

    static boolean isOpenVisit(String action, String status) {
        return isVisitAction(action) && occupiesSlot(status)
                && !Set.of(COMPLETED, "completed", "finalizat").contains(normalize(status));
    }

    private static boolean isConfirmedVisit(VisitBooking booking) {
        return isVisit(booking) && Set.of(CONFIRMED, "confirmat", "confirmed").contains(normalize(booking.getStatus()));
    }

    private static String normalize(String value) {
        return value == null ? "" : Normalizer.normalize(value.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[\\s-]+", "_");
    }
}
