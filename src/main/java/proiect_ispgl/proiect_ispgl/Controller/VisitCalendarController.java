package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.VisitCalendarService;
import proiect_ispgl.proiect_ispgl.Service.VisitCalendarService.CalendarSettings;
import proiect_ispgl.proiect_ispgl.Service.VisitCalendarService.DayChange;
import proiect_ispgl.proiect_ispgl.Service.VisitCalendarService.MonthAvailability;
import proiect_ispgl.proiect_ispgl.Service.VisitCalendarService.WeeklyHours;

import java.time.LocalDate;
import java.time.YearMonth;

import static proiect_ispgl.proiect_ispgl.Service.AccountSessionService.VERIFIED_SESSION_ATTRIBUTE;

@RestController
public class VisitCalendarController {
    private static final String CENTER_CALENDAR = "/api/shelter/me/calendar";

    private final VisitCalendarService calendar;

    public VisitCalendarController(VisitCalendarService calendar) {
        this.calendar = calendar;
    }

    @GetMapping(CENTER_CALENDAR)
    public ResponseEntity<CalendarSettings> getSettings(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session) {
        return reply(calendar.getSettings(session.account().id()));
    }

    @PatchMapping(CENTER_CALENDAR)
    public ResponseEntity<CalendarSettings> saveWeekly(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                                        @Valid @RequestBody WeeklyHours settings) {
        return reply(calendar.saveWeekly(session.account().id(), settings));
    }

    @PatchMapping(CENTER_CALENDAR + "/{date}")
    public ResponseEntity<CalendarSettings> changeDay(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                                       @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                                       @Valid @RequestBody DayChange change) {
        return reply(calendar.changeDay(session.account().id(), date, change));
    }

    @GetMapping("/api/animals/{animalId}/availability")
    public ResponseEntity<MonthAvailability> getAvailability(@PathVariable long animalId,
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month) {
        return reply(calendar.getAvailability(animalId, month));
    }

    private static <T> ResponseEntity<T> reply(T result) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }
}
