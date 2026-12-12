package proiect_ispgl.proiect_ispgl.Controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:visit-calendar;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
@Sql(statements = {"DELETE FROM jurnal_adoptii", "DELETE FROM cereri_adoptie", "DELETE FROM programari",
        "DELETE FROM program_vizite_centru", "DELETE FROM zile_speciale_centru", "DELETE FROM imagini_animale",
        "DELETE FROM fisa_medicala", "DELETE FROM animale",
        "DELETE FROM profil_adoptator", "DELETE FROM centre_animale", "DELETE FROM utilizatori"},
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class VisitCalendarTest {
    private static final String CALENDAR = "/api/shelter/me/calendar";
    private static final String REQUESTS = "/api/adoption-requests";
    private static final String CENTER_REQUESTS = "/api/shelter/me/adoption-requests";
    private static final String CATALOG = "/api/shelter/me/animals";
    private static final String PNG = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a0c0AAAAASUVORK5CYII=";
    private static final String CSRF = AccountSessionService.CSRF_HEADER;

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder passwords;

    @Test
    void acceptsLegacyEmptyAgreementArrayWhenAnAdopterOpensTheProfile() throws Exception {
        var adopter = login("adopter", "Adoptator", "legacy@example.test");
        jdbc.update("""
                INSERT INTO profil_adoptator (utilizator_id, auto_completare, acord_monitorizare)
                SELECT id_utilizator, 'no', '[]' FORMAT JSON FROM utilizatori WHERE email = 'legacy@example.test'
                """);
        mvc.perform(get("/api/adopter/profile").session(adopter.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.autofill").value("no"));
    }

    @Test
    void rejectsRequestsWithoutACompleteVisitAndLeavesNoOrphans() throws Exception {
        var adopter = login("adopter", "Adoptator", "incomplete@example.test");
        for (String request : List.of("{\"animalId\":5}", "{\"animalId\":5,\"visitDate\":\"2030-01-01\"}",
                "{\"animalId\":5,\"visitTime\":\"09:00\"}")) {
            mvc.perform(post(REQUESTS).session(adopter.session()).header(CSRF, adopter.csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cereri_adoptie", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM programari", Integer.class)).isZero();
    }

    @Test
    void persistsCalendarRulesAndChecksSharedAvailabilityWhenBookingOrCancelling() throws Exception {
        var shelter = login("shelter", "Centru", "centru@example.test");
        var adopter = login("adopter", "Adoptator", "adoptator@example.test");
        LocalDate monday = LocalDate.now(ZoneId.of("Europe/Bucharest")).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate tuesday = monday.plusDays(1);

        mvc.perform(get(CALENDAR).session(shelter.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.schedule").isEmpty());
        mvc.perform(get(CALENDAR).session(adopter.session())).andExpect(status().isForbidden());

        change(shelter, CALENDAR, """
                {"hours":{"start":"09:00","end":"11:00","duration":30,"limit":2},"weekdays":[1]}
                """).andExpect(jsonPath("$.schedule.hours.start").value("09:00"));
        int centerId = jdbc.queryForObject("SELECT id_centru FROM centre_animale", Integer.class);

        jdbc.update("INSERT INTO animale (nume, id_centru) VALUES ('Rex', ?), ('Mia', ?)", centerId, centerId);
        int firstAnimal = jdbc.queryForObject("SELECT id_animal FROM animale WHERE nume = 'Rex'", Integer.class);
        int secondAnimal = jdbc.queryForObject("SELECT id_animal FROM animale WHERE nume = 'Mia'", Integer.class);

        jdbc.update("""
                INSERT INTO programari (id_centru, id_animal, tip_actiune, data_programare, ora_programare, status, durata_vizita_min)
                VALUES (?, ?, 'Vizită pre-adopție', ?, ?, 'confirmata', 30),
                       (?, ?, 'vizita', ?, ?, 'anulata', 30)
                """, centerId, secondAnimal, monday, LocalTime.of(9, 15), centerId, firstAnimal, monday, LocalTime.of(10, 30));
        String mondayPath = "$.days['" + monday + "']";
        String tuesdayPath = "$.days['" + tuesday + "']";
        availability(firstAnimal, monday).andExpect(jsonPath(mondayPath + ".status").value("available"))
                .andExpect(jsonPath(mondayPath + ".slots[0].available").value(false))
                .andExpect(jsonPath(mondayPath + ".slots[1].available").value(false))
                .andExpect(jsonPath(mondayPath + ".slots[2].time").value("10:00"))
                .andExpect(jsonPath(mondayPath + ".slots[2].available").value(true))
                .andExpect(jsonPath(mondayPath + ".slots[3].available").value(true));
        availability(firstAnimal, tuesday).andExpect(jsonPath(tuesdayPath + ".status").value("closed"));

        String override = CALENDAR + "/" + tuesday;
        change(shelter, override, """
                {"action":"SPECIAL","hours":{"start":"12:00","end":"14:00","duration":45,"limit":2}}
                """).andExpect(jsonPath("$.dayHours['" + tuesday + "'].start").value("12:00"));
        availability(firstAnimal, tuesday).andExpect(jsonPath(tuesdayPath + ".slots[1].time").value("12:45"));
        change(shelter, override, "{\"action\":\"BLOCK\"}").andExpect(jsonPath("$.blockedDays[0]").value(tuesday.toString()));
        availability(firstAnimal, tuesday).andExpect(jsonPath(tuesdayPath + ".status").value("full"));
        change(shelter, override, "{\"action\":\"REOPEN\"}").andExpect(jsonPath("$.blockedDays").isEmpty());
        availability(firstAnimal, tuesday).andExpect(jsonPath(tuesdayPath + ".slots[0].time").value("12:00"));
        change(shelter, override, "{\"action\":\"REGULAR\"}").andExpect(jsonPath("$.dayHours").isEmpty());
        availability(firstAnimal, tuesday).andExpect(jsonPath(tuesdayPath + ".status").value("closed"));

        try (var concurrentRequests = Executors.newFixedThreadPool(2)) {
            var ready = new CountDownLatch(2);
            var first = concurrentRequests.submit(() -> tryToBook(adopter, firstAnimal, monday, ready));
            var second = concurrentRequests.submit(() -> tryToBook(adopter, secondAnimal, monday, ready));
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
        int requestId = jdbc.queryForObject("SELECT id FROM cereri_adoptie WHERE id_programare IS NOT NULL", Integer.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM programari WHERE id_centru = ?", Integer.class, centerId)).isEqualTo(3);
        mvc.perform(request(adopter, secondAnimal, monday, "10:30")).andExpect(status().isConflict());
        availability(secondAnimal, monday).andExpect(jsonPath(mondayPath + ".status").value("full"));

        mvc.perform(delete(REQUESTS + "/{id}", requestId).session(adopter.session()).header(CSRF, adopter.csrf()))
                .andExpect(status().isNoContent());
        availability(secondAnimal, monday).andExpect(jsonPath(mondayPath + ".slots[2].available").value(true));

        jdbc.update("""
                INSERT INTO cereri_adoptie (utilizator_id, animal_id, data_vizita, ora_vizita, status)
                VALUES ((SELECT id_utilizator FROM utilizatori WHERE email = 'adoptator@example.test'), ?, ?, '10:00', 'in_review')
                """, secondAnimal, monday.toString());
        availability(firstAnimal, monday).andExpect(jsonPath(mondayPath + ".status").value("full"));
    }

    @Test
    void persistsAdopterProfileAndRunsAdoptionWorkflowInBothPortals() throws Exception {
        var shelter = login("shelter", "Centru", "workflow-center@example.test");
        var outsider = login("shelter", "Centru", "other-center@example.test");
        var adopter = login("adopter", "Adoptator", "workflow-adopter@example.test");
        var otherAdopter = login("adopter", "Adoptator", "other-adopter@example.test");
        LocalDate monday = LocalDate.now(ZoneId.of("Europe/Bucharest")).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        String profile = "/api/adopter/profile";

        mvc.perform(post(profile).session(adopter.session()).header(CSRF, adopter.csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Ana","lastName":"Ionescu","phone":"712345678","autofill":"no",
                         "daysAlone":"3","placeWhenAlone":"Hol","placeToSleep":"Patut","outdoorAccess":"yes",
                         "otherPets":"yes","firstOfSpecies":"no","petsSterilized":"not_applicable",
                         "currentPets":[{"species":"Pisica"}],"hasElevator":"yes","childrenVisit":"yes"}
                        """)).andExpect(status().isOk()).andExpect(jsonPath("$.autofill").value("no"));
        mvc.perform(get(profile).session(adopter.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.autofill").value("no"))
                .andExpect(jsonPath("$.daysAlone").value("3"))
                .andExpect(jsonPath("$.placeWhenAlone").value("Hol"))
                .andExpect(jsonPath("$.petsSterilized").value("not_applicable"))
                .andExpect(jsonPath("$.currentPets[0].species").value("Pisica"))
                .andExpect(jsonPath("$.hasElevator").value("yes"));

        String weekly = """
                {"hours":{"start":"09:00","end":"13:00","duration":30,"limit":8},"weekdays":[1]}
                """;
        change(shelter, CALENDAR, weekly);
        change(outsider, CALENDAR, weekly);
        int centerId = jdbc.queryForObject("""
                SELECT c.id_centru FROM centre_animale c JOIN utilizatori u ON u.id_utilizator = c.id_utilizator
                WHERE u.email = 'workflow-center@example.test'
                """, Integer.class);
        jdbc.update("INSERT INTO animale (nume, id_centru, status) VALUES ('Rex', ?, 'Disponibil')", centerId);
        int animal = jdbc.queryForObject("SELECT id_animal FROM animale WHERE nume = 'Rex'", Integer.class);

        int first = submitRequest(adopter, animal, monday, "09:00");
        int second = submitRequest(otherAdopter, animal, monday, "09:30");
        int rejected = submitRequest(otherAdopter, animal, monday, "10:00");
        mvc.perform(get(CENTER_REQUESTS).session(shelter.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$[2].id").value(first))
                .andExpect(jsonPath("$[2].applicant").value("Ana Ionescu"));
        mvc.perform(get(CENTER_REQUESTS).session(outsider.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mvc.perform(adoptionAction(outsider, first, "APPROVE")).andExpect(status().isNotFound());
        mvc.perform(adoptionAction(adopter, first, "APPROVE")).andExpect(status().isForbidden());
        mvc.perform(adoptionAction(shelter, rejected, "REJECT")).andExpect(status().isOk());
        assertThat(requestStatus(rejected)).isEqualTo("rejected");
        assertThat(bookingStatus(rejected)).isEqualTo("anulata");

        mvc.perform(adoptionAction(shelter, first, "APPROVE")).andExpect(status().isOk());
        mvc.perform(adoptionAction(shelter, second, "APPROVE")).andExpect(status().isOk());
        assertThat(requestStatus(first)).isEqualTo("approved");
        assertThat(bookingStatus(first)).isEqualTo("confirmata");
        assertThat(animalStatus(animal)).isEqualTo("Rezervat");

        mvc.perform(adoptionAction(shelter, second, "CANCEL")).andExpect(status().isOk());
        assertThat(animalStatus(animal)).isEqualTo("Rezervat");
        mvc.perform(adoptionAction(shelter, first, "CANCEL")).andExpect(status().isOk());
        assertThat(bookingStatus(first)).isEqualTo("anulata");
        assertThat(animalStatus(animal)).isEqualTo("Disponibil");

        int winner = submitRequest(adopter, animal, monday, "09:00");
        int other = submitRequest(otherAdopter, animal, monday, "09:30");
        mvc.perform(adoptionAction(shelter, winner, "APPROVE")).andExpect(status().isOk());
        mvc.perform(adoptionAction(shelter, other, "APPROVE")).andExpect(status().isOk());
        jdbc.update("""
                INSERT INTO cereri_adoptie (utilizator_id, animal_id, data_vizita, ora_vizita, status)
                VALUES ((SELECT id_utilizator FROM utilizatori WHERE email = 'other-adopter@example.test'), ?, ?, '09:00', 'in_review')
                """, animal, monday.toString());
        int overlapping = jdbc.queryForObject("SELECT MAX(id) FROM cereri_adoptie", Integer.class);
        mvc.perform(adoptionAction(shelter, overlapping, "APPROVE")).andExpect(status().isConflict());

        mvc.perform(adoptionAction(shelter, winner, "COMPLETE")).andExpect(status().isOk());
        mvc.perform(adoptionAction(shelter, winner, "COMPLETE")).andExpect(status().isOk());
        assertThat(requestStatus(winner)).isEqualTo("completed");
        assertThat(bookingStatus(winner)).isEqualTo("finalizata");
        assertThat(requestStatus(other)).isEqualTo("cancelled");
        assertThat(bookingStatus(other)).isEqualTo("anulata");
        assertThat(requestStatus(overlapping)).isEqualTo("cancelled");
        assertThat(animalStatus(animal)).isEqualTo("Adoptat");
        assertThat(jdbc.queryForObject("SELECT data_adoptie FROM animale WHERE id_animal = ?", java.time.LocalDateTime.class, animal)).isNotNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM jurnal_adoptii WHERE id_animal = ? AND id_centru = ?", Integer.class, animal, centerId)).isEqualTo(1);
        availability(animal, monday).andExpect(jsonPath("$.days['" + monday + "'].status").value("closed"));
        mvc.perform(get(REQUESTS).session(otherAdopter.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", hasItems("rejected", "cancelled")));
    }

    @Test
    void managesOwnedCatalogMedicalFilesAndOrderedPhotosAndGuardsActiveVisits() throws Exception {
        jdbc.execute("CREATE TABLE IF NOT EXISTS tratamente (id_tratament INTEGER PRIMARY KEY, nume_tratament VARCHAR, categorie VARCHAR, descriere VARCHAR)");
        jdbc.execute("CREATE TABLE IF NOT EXISTS inregistrari_medicale (nr_fisa BIGINT, id_tratament INTEGER, data_inregistrarii DATE)");
        var shelter = login("shelter", "Centru", "catalog-center@example.test");
        var outsider = login("shelter", "Centru", "outsider-catalog@example.test");

        mvc.perform(post(CATALOG).session(shelter.session()).header(CSRF, shelter.csrf())
                .contentType(MediaType.APPLICATION_JSON).content(animalForm("Rex", "available", true, "\"" + PNG + "\",\"" + PNG + "\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.animal.id").isNumber())
                .andExpect(jsonPath("$.animal.adoptionType").value("distanta"))
                .andExpect(jsonPath("$.animal.descriptionEn").value("A friendly dog"))
                .andExpect(jsonPath("$.animal.monthlyDonationTarget").value(95.50))
                .andExpect(jsonPath("$.medical.isVaccinated").value(true))
                .andExpect(jsonPath("$.medical.allergiesAndConditions").value("Alergie test"));

        int animal = jdbc.queryForObject("SELECT id_animal FROM animale WHERE nume = 'Rex'", Integer.class);
        List<String> urls = jdbc.queryForList("SELECT url_imagine FROM imagini_animale WHERE id_animal = ? ORDER BY ordine", String.class, animal);
        assertThat(urls).hasSize(2).doesNotHaveDuplicates();
        String first = urls.get(0);
        String second = urls.get(1);
        assertThat(first).startsWith("/api/animals/photos/");
        mvc.perform(get(first)).andExpect(status().isOk()).andExpect(header().string("Content-Type", "image/png"));
        mvc.perform(get("/api/shelter/me").session(shelter.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.animals[0].animal.id").value(animal))
                .andExpect(jsonPath("$.animals[0].images[0]").value(first))
                .andExpect(jsonPath("$.animals[0].medical.microchipped").value(true));

        String reverse = "\"" + second + "\",\"" + first + "\"";
        change(shelter, CATALOG + "/" + animal + "/photos", "{\"photos\":[" + reverse + "]}")
                .andExpect(jsonPath("$.imageUrl").value(second));
        mvc.perform(get("/api/animals/{id}", animal)).andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(second))
                .andExpect(jsonPath("$.images[1]").value(first));

        change(shelter, CATALOG + "/" + animal, animalForm("Rex editat", "available", false, reverse))
                .andExpect(jsonPath("$.animal.name").value("Rex editat"))
                .andExpect(jsonPath("$.animal.adoptionType").value("fizica"))
                .andExpect(jsonPath("$.animal.monthlyDonationTarget").isEmpty());

        String statusPath = CATALOG + "/" + animal + "/status";
        change(shelter, statusPath, "{\"status\":\"reserved\"}").andExpect(jsonPath("$.animal.status").value("Rezervat"));
        mvc.perform(patch(statusPath).session(outsider.session()).header(CSRF, outsider.csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"available\"}"))
                .andExpect(status().isNotFound());
        int centerId = jdbc.queryForObject("SELECT id_centru FROM animale WHERE id_animal = ?", Integer.class, animal);
        jdbc.update("""
                INSERT INTO programari (id_centru, id_animal, tip_actiune, data_programare, ora_programare, status)
                VALUES (?, ?, 'vizita', ?, ?, 'in_asteptare')
                """, centerId, animal, LocalDate.now().plusDays(1), LocalTime.of(10, 0));
        mvc.perform(patch(statusPath).session(shelter.session()).header(CSRF, shelter.csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"adopted\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/animals/{id}/status", animal).param("status", "adopted"))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/animals/{id}/status", animal).param("status", "adopted")
                .session(shelter.session()).header(CSRF, shelter.csrf())).andExpect(status().isConflict());
        change(shelter, CATALOG + "/" + animal, animalForm("Rex cu vizită", "reserved", false, reverse))
                .andExpect(jsonPath("$.statusLocked").value(true));

        mvc.perform(patch(CATALOG + "/" + animal).session(shelter.session()).header(CSRF, shelter.csrf())
                .contentType(MediaType.APPLICATION_JSON).content(animalForm("Modificare respinsă", "reserved", false, "\"invalid\"")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/animals/{id}", animal)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rex cu vizită"))
                .andExpect(jsonPath("$.images[0]").value(second));
    }

    private String animalForm(String name, String status, boolean distance, String photos) {
        return """
                {"name":"%s","species":"Câine","age":"3 ani","gender":"male","size":"medium",
                 "housing":"center","status":"%s","distance":%s,"monthlyGoal":95.50,"vaccinated":true,
                 "dewormed":true,"microchipped":true,"allergiesAndConditions":"Alergie test",
                 "description":"Un câine prietenos","descriptionEn":"A friendly dog","photos":[%s]}
                """.formatted(name, status, distance, photos);
    }

    private int submitRequest(TestSession user, int animal, LocalDate date, String time) throws Exception {
        mvc.perform(request(user, animal, date, time)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("in_review"));
        return jdbc.queryForObject("SELECT MAX(id) FROM cereri_adoptie", Integer.class);
    }

    private RequestBuilder adoptionAction(TestSession user, int requestId, String action) {
        return patch(CENTER_REQUESTS + "/{id}", requestId).session(user.session()).header(CSRF, user.csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"" + action + "\"}");
    }

    private String requestStatus(int id) {
        return jdbc.queryForObject("SELECT status FROM cereri_adoptie WHERE id = ?", String.class, id);
    }

    private String bookingStatus(int requestId) {
        return jdbc.queryForObject("SELECT b.status FROM programari b JOIN cereri_adoptie r ON b.id_programare = r.id_programare WHERE r.id = ?",
                String.class, requestId);
    }

    private String animalStatus(int id) {
        return jdbc.queryForObject("SELECT status FROM animale WHERE id_animal = ?", String.class, id);
    }

    private TestSession login(String role, String accountType, String email) throws Exception {
        jdbc.update("""
                INSERT INTO utilizatori (email, parola_hash, nume_centru, tip_utilizator, status_cont)
                VALUES (?, ?, 'Centru calendar', ?, 'ACTIV')
                """, email, passwords.encode("test-password"), accountType);
        var login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"role":"%s","email":"%s","password":"test-password"}
                """.formatted(role, email))).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        String csrf = mvc.perform(get("/api/auth/session").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getHeader(CSRF);
        return new TestSession(session, csrf);
    }

    private ResultActions availability(int animal, LocalDate date) throws Exception {
        return mvc.perform(get("/api/animals/{id}/availability", animal).param("month", YearMonth.from(date).toString()))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
    }

    private ResultActions change(TestSession user, String url, String body) throws Exception {
        return mvc.perform(patch(url).session(user.session()).header(CSRF, user.csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    private RequestBuilder request(TestSession user, int animal, LocalDate date, String time) {
        return post(REQUESTS).session(user.session()).header(CSRF, user.csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"animalId":%d,"animalName":"Animal test","visitDate":"%s","visitTime":"%s"}
                        """.formatted(animal, date, time));
    }

    private int tryToBook(TestSession user, int animal, LocalDate date, CountDownLatch ready) throws Exception {
        ready.countDown();
        if (!ready.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Concurrent requests did not start");
        return mvc.perform(request(user, animal, date, "10:00")).andReturn().getResponse().getStatus();
    }

    private record TestSession(MockHttpSession session, String csrf) {}
}
