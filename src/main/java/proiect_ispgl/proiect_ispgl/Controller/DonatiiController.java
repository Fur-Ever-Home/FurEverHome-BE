package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.DonatieBani;
import proiect_ispgl.proiect_ispgl.Repository.DonatieBaniRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;

@RestController
@RequestMapping("/api/donatii")
public class DonatiiController {

    /*private final DonatieBaniRepository repository;

    public DonatiiController(DonatieBaniRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public DonatieBani salveazaDonatie(@RequestBody DonatieBani donatie) {
        // Generăm un ID simulat de tranzacție și setăm statusul ca finalizat (fără redirect la plată)
        donatie.setIdTranzactieStripe("SIM_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        donatie.setStatusPlata("FINALIZATA");
        return repository.save(donatie);
    }*/
    private final DonatieBaniRepository repository;
    private final NamedParameterJdbcTemplate jdbc;
    private final AccountSessionService sessionService;
    private final AnimalRepository animalRepository;
    private final CentruAnimaleRepository centruAnimaleRepository;

    public DonatiiController(
            DonatieBaniRepository repository,
            NamedParameterJdbcTemplate jdbc,
            AccountSessionService sessionService,
            AnimalRepository animalRepository,
            CentruAnimaleRepository centruAnimaleRepository
    ) {
        this.repository = repository;
        this.jdbc = jdbc;
        this.sessionService = sessionService;
        this.animalRepository = animalRepository;
        this.centruAnimaleRepository = centruAnimaleRepository;
    }

    /*@PostMapping
    public DonatieBani salveazaDonatie(
            @RequestBody DonatieBani donatie,
            HttpServletRequest request
    ) {
        Integer userId = tryResolveUserId(request);
        if (userId != null) {
            donatie.setIdUtilizator(userId);
        }
        if (donatie.getDataDonatie() == null) {
            donatie.setDataDonatie(LocalDateTime.now());
        }
        if (donatie.getEsteRecurenta() == null) {
            donatie.setEsteRecurenta(false);
        }
        donatie.setIdTranzactieStripe("SIM_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        donatie.setStatusPlata("FINALIZATA");
        return repository.save(donatie);
    }*/
    @PostMapping
    public DonatieBani salveazaDonatie(
            @RequestBody DonatieBani donatie,
            HttpServletRequest request
    ) {
        Integer userId = tryResolveUserId(request);

        if (userId != null) {
            donatie.setIdUtilizator(userId);
        }

        // Preluăm centrul din tabela animale
        if (donatie.getIdAnimal() != null) {
            Animal animal = animalRepository
                    .findById(donatie.getIdAnimal())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Animalul nu a fost găsit"
                    ));

            if (animal.getCenterId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Animalul nu are un centru asociat"
                );
            }

            donatie.setIdCentru(animal.getCenterId());
        }

        if (donatie.getDataDonatie() == null) {
            donatie.setDataDonatie(LocalDateTime.now());
        }

        if (donatie.getEsteRecurenta() == null) {
            donatie.setEsteRecurenta(false);
        }

        donatie.setIdTranzactieStripe(
                "SIM_" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase()
        );

        donatie.setStatusPlata("FINALIZATA");

        return repository.save(donatie);
    }

    @GetMapping("/mele")
    public List<Map<String, Object>> donatiileMele(
            HttpServletRequest request
    ) {
        var session = sessionService.verify(request);

        if (session == null || session.account() == null
                || session.account().id() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilizatorul nu este autentificat"
            );
        }

        int userId = (int) session.account().id();

        var params = new MapSqlParameterSource(
                "userId", userId
        );

        return jdbc.query("""
        SELECT d.id_donatie,
               d.id_animal,
               d.id_centru,
               d.suma,
               d.data_donatie,
               d.este_recurenta,
               a.nume AS nume_animal
        FROM donatii_bani d
        LEFT JOIN animale a
               ON d.id_animal = a.id_animal
        WHERE d.id_utilizator = :userId
          AND d.status_plata = 'FINALIZATA'
          AND d.suma > 0
        ORDER BY d.data_donatie DESC,
                 d.id_donatie DESC
        """, params, (rs, rowNum) -> {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("id", String.valueOf(
                    rs.getInt("id_donatie")));

            item.put("animalId",
                    rs.getObject("id_animal"));

            item.put("centerId",
                    rs.getObject("id_centru"));

            item.put("animalName",
                    rs.getString("nume_animal") != null
                            ? rs.getString("nume_animal")
                            : "Donație generală");

            item.put("amount",
                    rs.getBigDecimal("suma"));

            item.put("date",
                    rs.getTimestamp("data_donatie") != null
                            ? rs.getTimestamp("data_donatie")
                            .toLocalDateTime().toString()
                            : null);

            item.put("frequency",
                    rs.getBoolean("este_recurenta")
                            ? "monthly"
                            : "once");

            return item;
        });
    }
    @GetMapping("/centru/{idCentru}/statistici")
    public Map<String, Object> statisticiCentru(
            @PathVariable Integer idCentru,
            HttpServletRequest request
    ) {
        verificaAccesCentru(idCentru, request);
        LocalDate now = LocalDate.now();
        LocalDateTime startLuna = now.withDayOfMonth(1).atStartOfDay();
        LocalDateTime startLunaUrmatoare = startLuna.plusMonths(1);

        var params = new MapSqlParameterSource("idCentru", idCentru)
                .addValue("startLuna", startLuna)
                .addValue("startLunaUrmatoare", startLunaUrmatoare);

        BigDecimal totalLunaCurenta = jdbc.queryForObject("""
                SELECT COALESCE(SUM(suma), 0)
                FROM donatii_bani
                WHERE id_centru = :idCentru
                  AND status_plata = 'FINALIZATA'
                  AND suma > 0
                  AND data_donatie >= :startLuna
                  AND data_donatie < :startLunaUrmatoare
                """, params, BigDecimal.class);

        BigDecimal totalRecurente = jdbc.queryForObject("""
                SELECT COALESCE(SUM(suma), 0)
                FROM donatii_bani
                WHERE id_centru = :idCentru
                  AND status_plata = 'FINALIZATA'
                  AND suma > 0
                  AND este_recurenta = true
                """, params, BigDecimal.class);

        BigDecimal totalGeneral = jdbc.queryForObject("""
                SELECT COALESCE(SUM(suma), 0)
                FROM donatii_bani
                WHERE id_centru = :idCentru
                  AND status_plata = 'FINALIZATA'
                  AND suma > 0
                """, params, BigDecimal.class);

        List<Map<String,Object>> animaleLaDistanta = jdbc.query("""
                SELECT a.id_animal,
                       a.nume,
                       a.necesar_donatii_lunar,
                       a.procent_sustinere_lunara,
                       COALESCE(SUM(d.suma), 0) AS strans_luna
                FROM animale a
                LEFT JOIN donatii_bani d
                       ON d.id_animal = a.id_animal
                      AND d.status_plata = 'FINALIZATA'
                      AND d.suma > 0
                      AND d.data_donatie >= :startLuna
                      AND d.data_donatie < :startLunaUrmatoare
                WHERE a.id_centru = :idCentru
                GROUP BY a.id_animal, a.nume, a.necesar_donatii_lunar, a.procent_sustinere_lunara
                ORDER BY a.id_animal
                """, params, (rs, rowNum) -> {
            BigDecimal strans = rs.getBigDecimal("strans_luna");
            BigDecimal necesar = rs.getBigDecimal("necesar_donatii_lunar");
            int procent;
            if (necesar != null && necesar.compareTo(BigDecimal.ZERO) > 0) {
                procent = strans.multiply(BigDecimal.valueOf(100))
                        .divide(necesar, 0, RoundingMode.HALF_UP)
                        .intValue();
            } else {
                procent = rs.getInt("procent_sustinere_lunara");
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("idAnimal", rs.getLong("id_animal"));
            item.put("nume", rs.getString("nume"));
            item.put("stransLuna", strans);
            item.put("necesarLunar", necesar);
            item.put("procentAcoperit", procent);
            return item;
        });

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalLunaCurenta", totalLunaCurenta);
        result.put("totalRecurente", totalRecurente);
        result.put("totalGeneral", totalGeneral);
        result.put("animale", animaleLaDistanta);
        return result;
    }

    private void verificaAccesCentru(
            Integer idCentru,
            HttpServletRequest request
    ) {
        var session = sessionService.verify(request);

        if (session == null || session.account() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilizatorul nu este autentificat"
            );
        }

        int userId = (int) session.account().id();

        var shelter = centruAnimaleRepository
                .findByIdUtilizator(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Utilizatorul nu are un centru asociat"
                ));

        if (!idCentru.equals(shelter.getIdCentru())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Nu ai acces la datele acestui centru"
            );
        }
    }

    private Integer tryResolveUserId(HttpServletRequest request) {
        try {
            AccountSessionService.AccountSession session = sessionService.verify(request);
            if (session != null && session.account() != null && session.account().id() > 0) {
                return (int) session.account().id();
            }
        } catch (Exception ignored) {
        }
        return null;
    }
    @GetMapping("/centru/{idCentru}/istoric")
    public List<Map<String, Object>> istoricDonatiiCentru(
            @PathVariable Integer idCentru,
            HttpServletRequest request
    ) {
        verificaAccesCentru(idCentru, request);
        var params = new MapSqlParameterSource(
                "idCentru", idCentru
        );

        return jdbc.query("""
            SELECT d.id_donatie,
                   d.id_animal,
                   d.nume_donator,
                   d.data_donatie,
                   d.suma,
                   d.este_recurenta,
                   a.nume AS nume_animal
            FROM donatii_bani d
            LEFT JOIN animale a
                   ON d.id_animal = a.id_animal
            WHERE d.id_centru = :idCentru
              AND d.status_plata = 'FINALIZATA'
              AND d.suma > 0
            ORDER BY d.data_donatie DESC
            """, params, (rs, rowNum) -> {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("id", String.valueOf(
                    rs.getInt("id_donatie")));

            item.put("animalId",
                    rs.getObject("id_animal") != null
                            ? "catalog-" + rs.getLong("id_animal")
                            : null);

            item.put("donor",
                    rs.getString("nume_donator") != null
                            ? rs.getString("nume_donator")
                            : "Donator anonim");

            item.put("date",
                    rs.getTimestamp("data_donatie")
                            .toLocalDateTime().toString());

            item.put("destination",
                    rs.getString("nume_animal") != null
                            ? rs.getString("nume_animal")
                            : "Donație generală");

            item.put("amount", rs.getBigDecimal("suma"));
            item.put("recurring", rs.getBoolean("este_recurenta"));

            return item;
        });
    }
}
