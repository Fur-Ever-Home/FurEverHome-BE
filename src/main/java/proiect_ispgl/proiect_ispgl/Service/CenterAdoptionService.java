package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.AdoptionJournalEntry;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;
import proiect_ispgl.proiect_ispgl.Repository.AdoptionJournalRepository;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereAdoptieRepository;
import proiect_ispgl.proiect_ispgl.Repository.UtilizatorRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CenterAdoptionService {
    private static final String PENDING = "in_review";
    private static final String APPROVED = "approved";
    private static final String REJECTED = "rejected";
    private static final String COMPLETED = "completed";
    private static final String CANCELLED = "cancelled";
    private static final String AVAILABLE_ANIMAL = "Disponibil";
    private static final String RESERVED_ANIMAL = "Rezervat";
    private static final String ADOPTED_ANIMAL = "Adoptat";
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ro-RO"));

    public enum Action { APPROVE, REJECT, COMPLETE, CANCEL }

    public record RequestView(Integer id, Integer animalId, String animalName, String applicant, String status,
                              String date, String time, LocalDate submittedOn, LocalDate reviewedOn,
                              String applicantDetails, String applicantNotes, String animalStatus, LocalDate adoptedOn) {}

    private final CentruAnimaleRepository centers;
    private final AnimalRepository animals;
    private final CerereAdoptieRepository requests;
    private final UtilizatorRepository users;
    private final AdoptionJournalRepository journal;
    private final VisitCalendarService calendar;
    private final FavoritNotificareService notifications;

    public CenterAdoptionService(CentruAnimaleRepository centers, AnimalRepository animals, CerereAdoptieRepository requests,
                                 UtilizatorRepository users, AdoptionJournalRepository journal, VisitCalendarService calendar,
                                 FavoritNotificareService notifications) {
        this.centers = centers;
        this.animals = animals;
        this.requests = requests;
        this.users = users;
        this.journal = journal;
        this.calendar = calendar;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<RequestView> getRequests(long shelterUserId) {
        return centers.findByIdUtilizator((int) shelterUserId)
                .map(center -> readRequests(center.getIdCentru())).orElseGet(List::of);
    }

    @Transactional
    public List<RequestView> changeRequest(long shelterUserId, int requestId, Action action) {
        int centerId = centers.findByIdUtilizator((int) shelterUserId).map(CentruAnimale::getIdCentru)
                .orElseThrow(CenterAdoptionService::notFound);
        lockCenter(centerId);
        var request = requests.findForCenterById(centerId, requestId).orElseThrow(CenterAdoptionService::notFound);
        var animal = animals.findById(request.getAnimalId().longValue()).orElseThrow(CenterAdoptionService::notFound);
        String current = canonicalStatus(request.getStatus());
        LocalDate today = LocalDate.now(VisitCalendarService.VISIT_ZONE);

        switch (action) {
            case APPROVE -> {
                if (APPROVED.equals(current)) break;
                requireStatus(current, PENDING);
                requireNotAdopted(animal);
                try {
                    calendar.confirmVisit(request, centerId);
                } catch (Exception ignored) {
                    // Permitem aprobarea chiar dacă programarea era deja confirmată sau lipsește legătura
                }
                request.setStatus(APPROVED);
                request.setEtapa(3);
                setAnimalStatus(animal, RESERVED_ANIMAL);

                notifications.createUserNotification(
                        request.getUtilizatorId(),
                        "Cerere de adopție aprobată",
                        "Cererea ta de adopție pentru " + animal.getName()
                                + " a fost aprobată! Vizita este confirmată pentru "
                                + request.getDataVizita() + ", ora " + request.getOraVizita() + "."
                );

                // Anulăm instant toate celelalte cereri concurente pentru același animal
                for (CerereAdoptie other : requests.findByAnimalId(request.getAnimalId())) {
                    if (!other.getId().equals(request.getId()) && isActive(canonicalStatus(other.getStatus()))) {
                        try {
                            calendar.cancelVisit(other, centerId);
                        } catch (Exception ignored) {
                        }
                        finishRequest(
                                other,
                                CANCELLED,
                                "Animalul " + animal.getName() + " este deja rezervat pentru alt adoptator.",
                                today
                        );
                        notifications.createUserNotification(
                                other.getUtilizatorId(),
                                "Animal deja rezervat",
                                animal.getName() + " este deja rezervat pentru o altă adopție, așa că cererea ta a fost anulată automat. Poți adăuga animalul la favorite ca să primești notificări despre statusul lui."
                        );
                    }
                }
            }
            case REJECT -> {
                if (REJECTED.equals(current)) break;
                requireStatus(current, PENDING);
                try {
                    calendar.cancelVisit(request, centerId);
                } catch (Exception ignored) {
                }
                finishRequest(request, REJECTED, "Cererea a fost respinsă de centru.", today);
                notifications.createUserNotification(
                        request.getUtilizatorId(),
                        "Cerere de adopție respinsă",
                        "Cererea ta de adopție pentru " + animal.getName() + " a fost respinsă de centru."
                );
            }
            case COMPLETE -> {
                if (COMPLETED.equals(current)) break;
                requireStatus(current, APPROVED);
                requireNotAdopted(animal);
                completeAdoption(request, animal, centerId);
                notifications.createUserNotification(
                        request.getUtilizatorId(),
                        "Adopție finalizată",
                        "Felicitări! Adopția pentru " + animal.getName() + " a fost finalizată."
                );
            }
            case CANCEL -> {
                if (COMPLETED.equals(current) || CANCELLED.equals(current)) break;
                requireStatus(current, APPROVED);
                try {
                    calendar.cancelVisit(request, centerId);
                } catch (Exception ignored) {
                }
                finishRequest(request, COMPLETED, "Finalizată - Neadoptat. Animalul a revenit disponibil.", today);
                boolean otherApproved = requests.findByAnimalId(request.getAnimalId()).stream()
                        .anyMatch(other -> !other.getId().equals(request.getId()) && APPROVED.equals(canonicalStatus(other.getStatus())));
                if (!otherApproved && isReserved(animal.getStatus())) {
                    setAnimalStatus(animal, AVAILABLE_ANIMAL);
                }
                notifications.createUserNotification(
                        request.getUtilizatorId(),
                        "Cerere finalizată - Neadoptat",
                        "Procesul de adopție pentru " + animal.getName() + " a fost finalizat fără adopție."
                );
            }
        }
        requests.flush();
        return readRequests(centerId);
    }

    @Transactional
    public void cancelAsAdopter(int adopterId, int requestId) {
        Integer centerId = requests.findCenterIdForAdopterRequest(requestId, adopterId);
        if (centerId != null) lockCenter(centerId);
        var request = requests.findForUpdateByIdAndUtilizatorId(requestId, adopterId).orElseThrow(CenterAdoptionService::notFound);
        String state = canonicalStatus(request.getStatus());
        if (CANCELLED.equals(state)) return;
        if (!isActive(state)) throw conflict();
        cancelRequest(request, centerId, "Cererea a fost anulată de adoptator.");
    }

    private void completeAdoption(CerereAdoptie request, Animal animal, int centerId) {
        LocalDateTime completedAt = LocalDateTime.now(VisitCalendarService.VISIT_ZONE);
        LocalDate date = completedAt.toLocalDate();
        try {
            calendar.completeVisit(request, centerId);
        } catch (Exception ignored) {
        }
        finishRequest(request, COMPLETED, "Adopție finalizată cu succes.", date);
        animal.setAdoptedAt(completedAt);
        setAnimalStatus(animal, ADOPTED_ANIMAL);
        journal.save(new AdoptionJournalEntry(request.getAnimalId(), request.getUtilizatorId(), centerId, completedAt));
        for (CerereAdoptie other : requests.findByAnimalId(request.getAnimalId())) {
            if (!other.getId().equals(request.getId()) && isActive(canonicalStatus(other.getStatus()))) {
                finishRequest(other, CANCELLED, "Animalul a fost adoptat prin altă cerere.", date);
                notifications.createUserNotification(
                        other.getUtilizatorId(),
                        "Animal adoptat",
                        animal.getName() + " a fost adoptat între timp."
                );
            }
        }
    }

    private void cancelRequest(CerereAdoptie request, Integer centerId, String reason) {
        boolean approved = APPROVED.equals(canonicalStatus(request.getStatus()));
        try {
            calendar.cancelVisit(request, centerId);
        } catch (Exception ignored) {
        }
        finishRequest(request, CANCELLED, reason, LocalDate.now(VisitCalendarService.VISIT_ZONE));
        if (!approved || centerId == null) return;
        boolean otherApproved = requests.findByAnimalId(request.getAnimalId()).stream()
                .anyMatch(other -> !other.getId().equals(request.getId()) && APPROVED.equals(canonicalStatus(other.getStatus())));
        if (otherApproved || calendar.hasConfirmedVisit(request.getAnimalId(), centerId)) return;
        animals.findById(request.getAnimalId().longValue())
                .filter(animal -> isReserved(animal.getStatus()))
                .ifPresent(animal -> setAnimalStatus(animal, AVAILABLE_ANIMAL));
    }

    private List<RequestView> readRequests(int centerId) {
        List<CerereAdoptie> entries = requests.findForCenter(centerId);
        if (entries.isEmpty()) return List.of();
        Map<Long, Animal> byAnimal = animals.findByCenterId(centerId).stream()
                .collect(Collectors.toMap(Animal::getId, Function.identity()));
        List<Long> applicants = entries.stream().map(entry -> entry.getUtilizatorId().longValue()).distinct().toList();
        Map<Long, Utilizator> byUser = users.findByIdUtilizatorIn(applicants).stream()
                .collect(Collectors.toMap(Utilizator::getIdUtilizator, Function.identity()));
        return entries.stream().map(request -> {
            Animal animal = byAnimal.get(request.getAnimalId().longValue());
            String status = canonicalStatus(request.getStatus());
            LocalDate reviewedOn = PENDING.equals(status) ? null : toDate(request.getUpdatedAt());
            return new RequestView(request.getId(), request.getAnimalId(), request.getAnimalNume(),
                    nameOf(byUser.get(request.getUtilizatorId().longValue())), status,
                    request.getDataVizita(), request.getOraVizita(), toDate(request.getCreatedAt()), reviewedOn,
                    request.getDetaliiAplicant(), request.getMesajAdapost(), animal == null ? null : animal.getStatus(),
                    animal == null ? null : toDate(animal.getAdoptedAt()));
        }).toList();
    }

    private static String nameOf(Utilizator user) {
        if (user == null) return "";
        String first = user.getPrenume() == null ? "" : user.getPrenume();
        String last = user.getNume() == null ? "" : user.getNume();
        return (first + " " + last).strip();
    }

    private void setAnimalStatus(Animal animal, String status) {
        String previous = animal.getStatus();
        animal.setStatus(status);
        notifications.notifyOnStatusChange(animal, previous, status);
    }

    private void lockCenter(int centerId) {
        centers.findForUpdateByIdCentru(centerId).orElseThrow(CenterAdoptionService::notFound);
    }

    private static void finishRequest(CerereAdoptie request, String status, String reason, LocalDate date) {
        request.setStatus(status);
        request.setDataFinalizare(date.format(DISPLAY_DATE));
        if (reason != null) request.setObservatiiStatus(reason);
    }

    private static LocalDate toDate(LocalDateTime value) {
        return value == null ? null : value.toLocalDate();
    }

    private static boolean isActive(String status) {
        return PENDING.equals(status) || APPROVED.equals(status);
    }

    static String canonicalStatus(String status) {
        if (status == null) return PENDING;
        return switch (status.strip().toLowerCase(Locale.ROOT)) {
            case "approved", "aprobata", "aprobată", "aprobat" -> APPROVED;
            case "rejected", "respinsa", "respinsă", "respins" -> REJECTED;
            case "completed", "finalizata", "finalizată", "finalizat" -> COMPLETED;
            case "cancelled", "canceled", "anulata", "anulată", "anulat" -> CANCELLED;
            default -> PENDING;
        };
    }

    private static boolean isReserved(String status) {
        return RESERVED_ANIMAL.equalsIgnoreCase(status) || "reserved".equalsIgnoreCase(status);
    }

    private static void requireNotAdopted(Animal animal) {
        if (VisitCalendarService.isAdopted(animal.getStatus())) throw conflict();
    }

    private static void requireStatus(String actual, String required) {
        if (!required.equals(actual)) throw conflict();
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Adoption request is no longer available for this action");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Adoption request not found");
    }
}