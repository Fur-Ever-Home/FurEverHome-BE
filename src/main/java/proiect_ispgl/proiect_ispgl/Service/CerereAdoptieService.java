package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereAdoptieRepository;
import proiect_ispgl.proiect_ispgl.dto.AdoptionRequestDTO;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CerereAdoptieService {
    private static final DateTimeFormatter RO_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ro-RO"));

    private final CerereAdoptieRepository cerereAdoptieRepository;
    private final VisitCalendarService visitCalendar;
    private final CenterAdoptionService centerAdoption;
    private final AnimalRepository animalRepository;
    private final CentruAnimaleRepository centruAnimaleRepository;
    private final FavoritNotificareService favoritNotificareService;

    public CerereAdoptieService(
            CerereAdoptieRepository cerereAdoptieRepository,
            VisitCalendarService visitCalendar,
            CenterAdoptionService centerAdoption,
            AnimalRepository animalRepository,
            CentruAnimaleRepository centruAnimaleRepository,
            FavoritNotificareService favoritNotificareService
    ) {
        this.cerereAdoptieRepository = cerereAdoptieRepository;
        this.visitCalendar = visitCalendar;
        this.centerAdoption = centerAdoption;
        this.animalRepository = animalRepository;
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.favoritNotificareService = favoritNotificareService;
    }

    @Transactional(readOnly = true)
    public List<AdoptionRequestDTO> getRequestsForUser(Integer userId) {
        return cerereAdoptieRepository.findByUtilizatorIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AdoptionRequestDTO createRequest(Integer userId, AdoptionRequestDTO dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Datele cererii lipsesc");
        }

        Integer parsedAnimalId = parseAnimalId(dto.animalId());
        if (parsedAnimalId == null || parsedAnimalId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID animal invalid");
        }

        List<CerereAdoptie> userRequests = cerereAdoptieRepository.findByUtilizatorIdOrderByCreatedAtDesc(userId);

        boolean duplicateForSameAnimal = userRequests.stream().anyMatch(existing -> {
            if (!parsedAnimalId.equals(existing.getAnimalId())) return false;
            String st = CenterAdoptionService.canonicalStatus(existing.getStatus());
            return "in_review".equals(st) || "approved".equals(st) || "completed".equals(st);
        });
        if (duplicateForSameAnimal) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ai deja o cerere activă sau finalizată pentru acest animal."
            );
        }

        int currentYear = LocalDate.now(VisitCalendarService.VISIT_ZONE).getYear();
        long countThisYear = userRequests.stream().filter(existing -> {
            String st = CenterAdoptionService.canonicalStatus(existing.getStatus());
            boolean counts = "in_review".equals(st) || "approved".equals(st) || "completed".equals(st);
            if (!counts) return false;
            int yr = existing.getCreatedAt() != null ? existing.getCreatedAt().getYear() : currentYear;
            return yr == currentYear;
        }).count();

        if (countThisYear >= 2) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ai atins limita maximă de 2 cereri/adopții pe an pentru acest cont."
            );
        }

        CerereAdoptie entity = new CerereAdoptie();
        entity.setUtilizatorId(userId);
        entity.setAnimalId(parsedAnimalId);
        entity.setAnimalNume(nonBlank(dto.animalName(), "Animăluț ales"));
        entity.setAnimalImagine(trimToNull(dto.animalImage()));
        entity.setAdapostNume(nonBlank(dto.shelterName(), "Adăpost FurEverHome"));
        entity.setLocatieAdapost(trimToNull(dto.shelterLocation()));

        entity.setStatus("in_review");
        entity.setEtapa(2);

        entity.setDataTrimitere(LocalDate.now(VisitCalendarService.VISIT_ZONE).format(RO_DATE_FORMAT));

        String visitDate = trimToNull(dto.visitDate());
        String visitTime = trimToNull(dto.visitTime());
        if ((visitDate == null || visitTime == null) && dto.proposedVisit() != null) {
            String[] split = dto.proposedVisit().split(",", 2);
            if (visitDate == null && !split[0].isBlank()) {
                visitDate = truncate(split[0].trim(), 20);
            }
            if (visitTime == null && split.length > 1 && !split[1].isBlank()) {
                visitTime = truncate(split[1].trim(), 20);
            }
        }
        if (visitDate == null || visitTime == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data și ora vizitei sunt obligatorii");
        }
        entity.setProgramareId(visitCalendar.reserve(userId, parsedAnimalId, visitDate, visitTime));
        entity.setDataVizita(truncate(visitDate, 20));
        entity.setOraVizita(truncate(visitTime, 20));
        entity.setIntervalPreferat(truncate(trimToNull(dto.preferredSlot()), 150));

        entity.setMesajAdapost(trimToNull(firstNonBlank(dto.applicantNotes(), dto.reviewNote())));
        entity.setDetaliiAplicant(trimToNull(dto.applicantDetails()));
        entity.setNumeSemnatura(truncate(trimToNull(dto.signatureName()), 200));
        entity.setSemnaturaImagine(trimToNull(dto.signatureImage()));

        Map<String, Object> conditions = dto.acceptedConditions() != null
                ? new LinkedHashMap<>(dto.acceptedConditions())
                : new LinkedHashMap<>();
        entity.setConditiiAcceptate(conditions);

        CerereAdoptie saved = cerereAdoptieRepository.save(entity);

        animalRepository.findById(parsedAnimalId.longValue())
                .map(Animal::getCenterId)
                .flatMap(centruAnimaleRepository::findById)
                .map(CentruAnimale::getIdUtilizator)
                .ifPresent(shelterUserId -> favoritNotificareService.createUserNotification(
                        shelterUserId,
                        "Cerere nouă de adopție",
                        "Ai primit o cerere nouă de adopție pentru " + saved.getAnimalNume()
                                + " (vizită propusă: " + saved.getDataVizita() + ", " + saved.getOraVizita() + ")."
                ));

        return toDto(saved);
    }

    @Transactional
    public void cancelRequest(Integer userId, String rawRequestId) {
        Integer id = parseIntegerId(rawRequestId);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cererea nu a fost găsită");
        }
        centerAdoption.cancelAsAdopter(userId, id);
    }

    private AdoptionRequestDTO toDto(CerereAdoptie e) {
        String status = CenterAdoptionService.canonicalStatus(e.getStatus());
        int etapa = e.getEtapa() != null ? e.getEtapa() : 1;
        String stage = etapa >= 3 || "approved".equals(status) || "completed".equals(status)
                ? "approved"
                : (etapa == 2 ? "review" : "submitted");

        String statusBadge = switch (status) {
            case "approved" -> "Aprobat";
            case "completed" -> (e.getObservatiiStatus() != null && e.getObservatiiStatus().toLowerCase().contains("neadoptat"))
                    ? "Finalizată - Neadoptat"
                    : "Finalizată - Adoptat";
            case "cancelled" -> "Anulată";
            case "rejected" -> "Respinsă";
            default -> "În analiză";
        };

        String proposedVisit = null;
        if (e.getDataVizita() != null && e.getOraVizita() != null) {
            proposedVisit = e.getDataVizita() + ", " + e.getOraVizita();
        } else if (e.getDataVizita() != null) {
            proposedVisit = e.getDataVizita();
        } else if (e.getIntervalPreferat() != null) {
            proposedVisit = e.getIntervalPreferat();
        }

        return new AdoptionRequestDTO(
                String.valueOf(e.getId()),
                e.getAnimalId(),
                nonBlank(e.getAnimalNume(), "Animăluț ales"),
                e.getAnimalImagine(),
                nonBlank(e.getAdapostNume(), "Adăpost FurEverHome"),
                null,
                e.getLocatieAdapost(),
                nonBlank(e.getDataTrimitere(), ""),
                e.getDataFinalizare(),
                proposedVisit,
                e.getDataVizita(),
                e.getOraVizita(),
                e.getIntervalPreferat(),
                status,
                statusBadge,
                stage,
                e.getObservatiiStatus(),
                null,
                e.getMesajAdapost(),
                e.getDetaliiAplicant(),
                e.getNumeSemnatura(),
                e.getSemnaturaImagine(),
                e.getConditiiAcceptate()
        );
    }

    private Integer parseAnimalId(Object raw) {
        if (raw instanceof Number n) return n.intValue();
        if (raw == null) return null;
        String digits = String.valueOf(raw).replaceAll("\\D+", "");
        if (digits.isEmpty()) return null;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseIntegerId(String raw) {
        if (raw == null) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String nonBlank(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    private String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) return val;
        return val.substring(0, maxLen);
    }
}