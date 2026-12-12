package proiect_ispgl.proiect_ispgl.Controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import proiect_ispgl.proiect_ispgl.Repository.UserRegistrationRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:shelter-settings;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
class ShelterSettingsTest {
    private static final String ME = "/api/shelter/me";
    private static final String PUBLIC_SHELTERS = "/api/shelters";
    private static final String CSRF = AccountSessionService.CSRF_HEADER;
    private static final String PHOTO = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a0c0AAAAASUVORK5CYII=";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder passwords;
    @MockitoSpyBean private UserRegistrationRepository registration;

    @Test
    void loadsDatabaseSettingsAndPersistsCardsAndPublicPhotoIndependently() throws Exception {
        jdbc.update("""
                INSERT INTO utilizatori (email, parola_hash, nume_centru, cui_cif, tip_utilizator, status_cont)
                VALUES ('centru@example.test', ?, 'Centru inițial', '123456', 'Centru', 'ACTIV')
                """, passwords.encode("test-password"));
        // PostgreSQL advisory locks are unavailable in the embedded test database.
        doNothing().when(registration).lockCui("765432");

        var login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"role":"shelter","email":"centru@example.test","password":"test-password"}
                """)).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        String csrf = mvc.perform(get("/api/auth/session").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getHeader(CSRF);
        assertThat(csrf).isNotBlank();

        mvc.perform(get(ME).session(session)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.isNewShelter").value(true)).andExpect(jsonPath("$.cui").value("123456"));
        mvc.perform(patch(ME + "/photo").session(session).contentType(MediaType.APPLICATION_JSON).content("{\"logo\":\"\"}"))
                .andExpect(status().isForbidden());

        save("photo", session, csrf, "{\"logo\":\"" + PHOTO + "\"}")
                .andExpect(jsonPath("$.shelter.adresa").value(""))
                .andExpect(jsonPath("$.shelter.acceptaDonatii").value(false));

        save("identity", session, csrf, """
                {"name":"Centru actualizat","organization":"ngo","county":"Iași","city":"Iași",
                 "address":"Strada Test","cui":"RO0765432"}
                """).andExpect(jsonPath("$.cui").value("765432"));

        save("contact", session, csrf, """
                {"contact":"Ana","prefix":"+40","phone":"712345678","email":"contact@example.test",
                 "website":"https://example.test","description":"Descriere centru"}
                """).andExpect(jsonPath("$.shelter.numeCentru").value("Centru actualizat"));

        save("bank", session, csrf, """
                {"holder":"Asociația Test","bank":"Banca Test","iban":"RO49AAAA1B31007593840000",
                 "contribution":"15.50","acceptsDonations":true}
                """).andExpect(jsonPath("$.shelter.persoanaContact").value("Ana"));
        assertThat(jdbc.queryForObject("SELECT contributie_standard_ron FROM centre_animale",
                java.math.BigDecimal.class)).isEqualByComparingTo("15.50");

        save("photo", session, csrf, "{\"logo\":\"" + PHOTO + "\"}")
                .andExpect(jsonPath("$.shelter.urlPozaProfil").value(PHOTO));

        mvc.perform(get(ME).session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.shelter.tipOrganizatie").value("ngo"))
                .andExpect(jsonPath("$.shelter.email").value("contact@example.test"))
                .andExpect(jsonPath("$.shelter.iban").value("RO49AAAA1B31007593840000"))
                .andExpect(jsonPath("$.shelter.contributieStandard").value(15.50))
                .andExpect(jsonPath("$.shelter.acceptaDonatii").value(true))
                .andExpect(jsonPath("$.cui").value("765432"));

        mvc.perform(get(PUBLIC_SHELTERS)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].imageUrl").value(PHOTO))
                .andExpect(jsonPath("$[0].iban").doesNotHaveJsonPath())
                .andExpect(jsonPath("$[0].cui").doesNotHaveJsonPath());

        save("photo", session, csrf, "{\"logo\":\"\"}")
                .andExpect(jsonPath("$.shelter.urlPozaProfil").isEmpty());
        mvc.perform(get(PUBLIC_SHELTERS)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].imageUrl").isEmpty());
    }

    private ResultActions save(String section, MockHttpSession session, String csrf, String body) throws Exception {
        return mvc.perform(patch(ME + "/" + section).session(session).header(CSRF, csrf)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }
}
