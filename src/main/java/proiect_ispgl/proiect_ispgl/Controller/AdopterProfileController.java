
package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Repository.AdopterProfileRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.dto.AdopterProfileData;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping(AdopterProfileController.PATH)
public class AdopterProfileController {
    public static final String PATH = "/api/adopter/profile";

    private final AdopterProfileRepository profiles;
    private final ObjectMapper json;

    public AdopterProfileController(AdopterProfileRepository profiles, ObjectMapper json) {
        this.profiles = profiles;
        this.json = json;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getProfile(
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session) {
        return profiles.findByAdopterId(session.account().id())
                .map(profile -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(profile))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .cacheControl(CacheControl.noStore()).build());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> saveProfile(
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
            @Valid @RequestBody AdopterProfileData profile) {
        if (!profiles.save(session.account().id(), json.writeValueAsString(profile))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).build();
        }
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
