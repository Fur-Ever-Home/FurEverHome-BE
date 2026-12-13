package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereAdoptieRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import static proiect_ispgl.proiect_ispgl.Service.AccountSessionService.VERIFIED_SESSION_ATTRIBUTE;

@RestController
@RequestMapping("/api/shelter/me/reports")
public class ShelterReportsController {

    private static final Pattern DOG_PATTERN = Pattern.compile("c[aâ]ine|dog", Pattern.CASE_INSENSITIVE);
    private static final Pattern CAT_PATTERN = Pattern.compile("pisic|cat", Pattern.CASE_INSENSITIVE);

    private final CentruAnimaleRepository centruAnimaleRepository;
    private final AnimalRepository animalRepository;
    private final CerereAdoptieRepository cerereAdoptieRepository;
    private final NamedParameterJdbcTemplate jdbc;

    public ShelterReportsController(
            CentruAnimaleRepository centruAnimaleRepository,
            AnimalRepository animalRepository,
            CerereAdoptieRepository cerereAdoptieRepository,
            NamedParameterJdbcTemplate jdbc
    ) {
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.animalRepository = animalRepository;
        this.cerereAdoptieRepository = cerereAdoptieRepository;
        this.jdbc = jdbc;
    }

    public record AdoptionBucket(String key, Integer startDay, Integer endDay, Integer year, Integer month, int total) {}

    public record SpeciesStat(String key, int count, int percentage) {}

    public record ShelterReportResponse(
            String period,
            int completedAdoptions,
            Integer approvalRate,
            Integer averageDaysToAdoption,
            BigDecimal totalDonations,
            int totalAnimals,
            List<AdoptionBucket> buckets,
            List<SpeciesStat> speciesDistribution
    ) {}

    @GetMapping
    public ResponseEntity<ShelterReportResponse> getReport(
            @RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
            @RequestParam(defaultValue = "half") String period
    ) {
        String normalizedPeriod = switch (period == null ? "" : period.trim().toLowerCase()) {
            case "month", "year" -> period.trim().toLowerCase();
            default -> "half";
        };

        LocalDate today = LocalDate.now();
        int year = today.getYear();
        int month = today.getMonthValue();
        int daysInMonth = today.lengthOfMonth();

        LocalDate rangeStart = switch (normalizedPeriod) {
            case "month" -> LocalDate.of(year, month, 1);
            case "year" -> LocalDate.of(year, 1, 1);
            default -> LocalDate.of(year, month, 1).minusMonths(5);
        };
        LocalDate rangeEnd = switch (normalizedPeriod) {
            case "year" -> LocalDate.of(year, 12, 31);
            default -> LocalDate.of(year, month, daysInMonth);
        };

        var centerOpt = centruAnimaleRepository.findByIdUtilizator((int) session.account().id());
        if (centerOpt.isEmpty()) {
            var empty = new ShelterReportResponse(
                    normalizedPeriod,
                    0,
                    null,
                    null,
                    BigDecimal.ZERO,
                    0,
                    buildBuckets(normalizedPeriod, today, List.of()),
                    List.of()
            );
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(empty);
        }

        int centerId = centerOpt.get().getIdCentru();

        // 1. Animale: adopții finalizate, timp mediu până la adopție, distribuție pe specii
        List<Animal> animals = animalRepository.findByCenterId(centerId);
        List<Animal> adoptedInRange = animals.stream()
                .filter(a -> a.getAdoptedAt() != null && withinRange(a.getAdoptedAt().toLocalDate(), rangeStart, rangeEnd))
                .toList();

        List<Long> adoptionDays = adoptedInRange.stream()
                .filter(a -> a.getCreatedAt() != null)
                .map(a -> ChronoUnit.DAYS.between(a.getCreatedAt().toLocalDate(), a.getAdoptedAt().toLocalDate()))
                .filter(d -> d >= 0)
                .toList();

        Integer averageDays = adoptionDays.isEmpty()
                ? null
                : (int) Math.round(adoptionDays.stream().mapToLong(Long::longValue).average().orElse(0));

        // 2. Cereri de adopție: rata de aprobare în perioada selectată
        List<CerereAdoptie> requests = cerereAdoptieRepository.findForCenter(centerId);
        List<CerereAdoptie> reviewed = requests.stream()
                .filter(r -> {
                    String st = normalizeStatus(r.getStatus());
                    if ("in_review".equals(st) || "pending".equals(st)) return false;
                    LocalDate refDate = r.getUpdatedAt() != null
                            ? r.getUpdatedAt().toLocalDate()
                            : (r.getCreatedAt() != null ? r.getCreatedAt().toLocalDate() : null);
                    return refDate != null && withinRange(refDate, rangeStart, rangeEnd);
                })
                .toList();

        long approvedCount = reviewed.stream()
                .filter(r -> {
                    String st = normalizeStatus(r.getStatus());
                    return "approved".equals(st) || "completed".equals(st);
                })
                .count();

        Integer approvalRate = reviewed.isEmpty()
                ? null
                : (int) Math.round((approvedCount * 100.0) / reviewed.size());

        // 3. Donații: total donații confirmate/finalizate pe perioada selectată
        LocalDateTime fromDateTime = rangeStart.atStartOfDay();
        LocalDateTime untilDateTime = rangeEnd.plusDays(1).atStartOfDay();
        var params = new MapSqlParameterSource("idCentru", centerId)
                .addValue("from", fromDateTime)
                .addValue("until", untilDateTime);

        // language=TEXT
        String donationSql = """
                SELECT COALESCE(SUM(suma), 0)
                FROM donatii_bani
                WHERE id_centru = :idCentru
                  AND UPPER(status_plata) IN ('FINALIZATA', 'CONFIRMATA')
                  AND suma > 0
                  AND data_donatie >= :from AND data_donatie < :until
                """;
        BigDecimal totalDonations = jdbc.queryForObject(donationSql, params, BigDecimal.class);
        if (totalDonations == null) {
            totalDonations = BigDecimal.ZERO;
        }

        ShelterReportResponse report = new ShelterReportResponse(
                normalizedPeriod,
                adoptedInRange.size(),
                approvalRate,
                averageDays,
                totalDonations,
                animals.size(),
                buildBuckets(normalizedPeriod, today, adoptedInRange),
                buildSpeciesDistribution(animals)
        );

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(report);
    }

    private static boolean withinRange(LocalDate date, LocalDate start, LocalDate end) {
        return !date.isBefore(start) && !date.isAfter(end);
    }

    private static String normalizeStatus(String status) {
        return status == null ? "" : status.trim().toLowerCase();
    }

    private static List<AdoptionBucket> buildBuckets(String period, LocalDate today, List<Animal> adoptedInRange) {
        List<AdoptionBucket> buckets = new ArrayList<>();
        int year = today.getYear();
        int month = today.getMonthValue();

        if ("month".equals(period)) {
            int daysInMonth = today.lengthOfMonth();
            int weeks = (int) Math.ceil(daysInMonth / 7.0);
            for (int i = 0; i < weeks; i++) {
                int firstDay = i * 7 + 1;
                int lastDay = Math.min(daysInMonth, firstDay + 6);
                int count = (int) adoptedInRange.stream()
                        .filter(a -> {
                            int d = a.getAdoptedAt().getDayOfMonth();
                            return d >= firstDay && d <= lastDay;
                        })
                        .count();
                buckets.add(new AdoptionBucket("w-" + firstDay, firstDay, lastDay, year, month, count));
            }
            return buckets;
        }

        if ("half".equals(period)) {
            YearMonth current = YearMonth.of(year, month);
            for (int i = 5; i >= 0; i--) {
                YearMonth ym = current.minusMonths(i);
                int count = (int) adoptedInRange.stream()
                        .filter(a -> YearMonth.from(a.getAdoptedAt()).equals(ym))
                        .count();
                buckets.add(new AdoptionBucket(ym.toString(), null, null, ym.getYear(), ym.getMonthValue(), count));
            }
            return buckets;
        }

        for (int m = 1; m <= 12; m++) {
            YearMonth ym = YearMonth.of(year, m);
            int count = (int) adoptedInRange.stream()
                    .filter(a -> YearMonth.from(a.getAdoptedAt()).equals(ym))
                    .count();
            buckets.add(new AdoptionBucket(ym.toString(), null, null, year, m, count));
        }
        return buckets;
    }

    private static List<SpeciesStat> buildSpeciesDistribution(List<Animal> animals) {
        int total = animals.size();
        if (total == 0) return List.of();

        int dogs = 0;
        int cats = 0;
        for (Animal a : animals) {
            String sp = a.getSpecies() == null ? "" : a.getSpecies();
            if (DOG_PATTERN.matcher(sp).find()) dogs++;
            else if (CAT_PATTERN.matcher(sp).find()) cats++;
        }
        int others = total - dogs - cats;

        record Group(String key, int count) {}
        List<Group> groups = new ArrayList<>();
        if (dogs > 0) groups.add(new Group("dogs", dogs));
        if (cats > 0) groups.add(new Group("cats", cats));
        if (others > 0) groups.add(new Group("others", others));

        double[] raw = new double[groups.size()];
        int[] floored = new int[groups.size()];
        int sumFloored = 0;
        for (int i = 0; i < groups.size(); i++) {
            raw[i] = (groups.get(i).count() * 100.0) / total;
            floored[i] = (int) Math.floor(raw[i]);
            sumFloored += floored[i];
        }

        int remainder = 100 - sumFloored;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) order.add(i);
        order.sort(Comparator.comparingDouble((Integer idx) -> raw[idx] - floored[idx]).reversed());
        for (int i = 0; i < remainder; i++) {
            floored[order.get(i % order.size())]++;
        }

        List<SpeciesStat> result = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            result.add(new SpeciesStat(groups.get(i).key(), groups.get(i).count(), floored[i]));
        }
        return result;
    }
}