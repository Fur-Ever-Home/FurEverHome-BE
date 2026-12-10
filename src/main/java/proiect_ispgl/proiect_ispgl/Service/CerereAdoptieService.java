package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;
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

    public CerereAdoptieService(CerereAdoptieRepository cerereAdoptieRepository) {
        this.cerereAdoptieRepository = cerereAdoptieRepository;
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

        CerereAdoptie entity = new CerereAdoptie();
        entity.setUtilizatorId(userId);
        entity.setAnimalId(parsedAnimalId);
        entity.setAnimalNume(nonBlank(dto.animalName(), "Animăluț ales"));
        entity.setAnimalImagine(trimToNull(dto.animalImage()));
        entity.setAdapostNume(nonBlank(dto.shelterName(), "Adăpost FurEverHome"));
        entity.setLocatieAdapost(trimToNull(dto.shelterLocation()));

        String status = nonBlank(dto.status(), "in_review");
        entity.setStatus(status);
        entity.setEtapa(resolveStageNumber(dto.stage(), status));

        String todayRo = LocalDate.now().format(RO_DATE_FORMAT);
        entity.setDataTrimitere(nonBlank(dto.submittedDate(), todayRo));
        entity.setDataFinalizare(trimToNull(dto.completedDate()));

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
        entity.setDataVizita(truncate(visitDate, 20));
        entity.setOraVizita(truncate(visitTime, 20));
        entity.setIntervalPreferat(truncate(trimToNull(dto.preferredSlot()), 150));

        entity.setMesajAdapost(trimToNull(firstNonBlank(dto.applicantNotes(), dto.reviewNote())));
        entity.setObservatiiStatus(trimToNull(firstNonBlank(dto.reviewNote(), dto.approvedNote())));
        entity.setDetaliiAplicant(trimToNull(dto.applicantDetails()));
        entity.setNumeSemnatura(truncate(trimToNull(dto.signatureName()), 200));
        entity.setSemnaturaImagine(trimToNull(dto.signatureImage()));

        Map<String, Object> conditions = dto.acceptedConditions() != null
                ? new LinkedHashMap<>(dto.acceptedConditions())
                : new LinkedHashMap<>();
        entity.setConditiiAcceptate(conditions);

        CerereAdoptie saved = cerereAdoptieRepository.save(entity);
        return toDto(saved);
    }

    @Transactional
    public void cancelRequest(Integer userId, String rawRequestId) {
        Integer id = parseIntegerId(rawRequestId);
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cererea nu a fost găsită");
        }
        CerereAdoptie entity = cerereAdoptieRepository.findByIdAndUtilizatorId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cererea nu există"));
        cerereAdoptieRepository.delete(entity);
    }

    private AdoptionRequestDTO toDto(CerereAdoptie e) {
        String status = nonBlank(e.getStatus(), "in_review");
        int etapa = e.getEtapa() != null ? e.getEtapa() : 1;
        String stage = etapa >= 3 || "approved".equals(status) || "completed".equals(status)
                ? "approved"
                : (etapa == 2 ? "review" : "submitted");

        String statusBadge = switch (status) {
            case "approved" -> "Aprobat";
            case "completed" -> "Finalizată";
            case "cancelled" -> "Anulată";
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

    private int resolveStageNumber(String stage, String status) {
        if ("approved".equals(stage) || "completed".equals(stage) || "approved".equals(status) || "completed".equals(status)) {
            return 3;
        }
        if ("review".equals(stage) || "in_review".equals(status)) {
            return 2;
        }
        return 1;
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
