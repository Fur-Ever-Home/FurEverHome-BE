
package proiect_ispgl.proiect_ispgl.Controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import proiect_ispgl.proiect_ispgl.Config.ApiAccessFilter;
import proiect_ispgl.proiect_ispgl.Repository.AdopterProfileRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountLoginService.AuthenticatedAccount;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdopterProfileControllerTest {
    private static final String PATH = AdopterProfileController.PATH;
    private static final String CSRF = "test-csrf-token";
    private static final long ACCOUNT_ID = 42L;

    private final JsonMapper json = JsonMapper.builder().build();
    private final AccountSessionService sessions = mock(AccountSessionService.class);
    private final AdopterProfileRepository profiles = mock(AdopterProfileRepository.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new AdopterProfileController(profiles, json))
                .addFilters(new ApiAccessFilter(sessions)).build();
    }

    @Test
    void profileReadRequiresAdopterSession() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        authenticate("shelter");
        mvc.perform(get(PATH)).andExpect(status().isForbidden());

        verifyNoInteractions(profiles);
    }

    @Test
    void profileReadUsesAccountFromSessionAndIsNotCached() throws Exception {
        authenticate("adopter");
        when(profiles.findByAdopterId(ACCOUNT_ID)).thenReturn(Optional.of("""
                {"firstName":"Ana","phonePrefix":"+40","phone":"712345678"}
                """));

        mvc.perform(get(PATH).queryParam("id", "58"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.firstName").value("Ana"));

        verify(profiles).findByAdopterId(ACCOUNT_ID);
    }

    @Test
    void writesRequireCsrfAndValidateProfileFields() throws Exception {
        authenticate("adopter");
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post(PATH).header(AccountSessionService.CSRF_HEADER, CSRF)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hoursAlone\":\"25\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(profiles);
    }

    @Test
    void saveUsesSessionIdAndPersistsOnlyRecognizedFields() throws Exception {
        authenticate("adopter");
        when(profiles.save(eq(ACCOUNT_ID), anyString())).thenReturn(true);

        mvc.perform(post(PATH).header(AccountSessionService.CSRF_HEADER, CSRF)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ana","id":58,"email":"other@example.test",
                                 "tenure":"rent","speciesInterest":["dog","cat"],
                                 "currentPets":[{"species":"Pisică","sterilized":"yes"}],
                                 "autofill":"no"}
                                """))
                .andExpect(status().isNoContent());

        var stored = ArgumentCaptor.forClass(String.class);
        verify(profiles).save(eq(ACCOUNT_ID), stored.capture());
        var data = json.readTree(stored.getValue());
        assertEquals("Ana", data.path("firstName").asText());
        assertEquals("rent", data.path("tenure").asText());
        assertEquals("cat", data.path("speciesInterest").get(1).asText());
        assertEquals("Pisică", data.path("currentPets").get(0).path("species").asText());
        assertEquals("no", data.path("autofill").asText());
        assertFalse(data.has("id"));
        assertFalse(data.has("email"));
    }

    private void authenticate(String role) {
        var account = new AuthenticatedAccount(ACCOUNT_ID, role, role, "ana@example.test",
                "Ana", null, null, "test-fingerprint");
        when(sessions.verify(any())).thenReturn(new AccountSession(account, CSRF));
    }
}
