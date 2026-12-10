package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.AdopterProfileService;
import proiect_ispgl.proiect_ispgl.dto.AdopterProfileDTO;

import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/adopter/profile")
public class AdopterProfileController {

    private final AdopterProfileService profileService;
    private final AccountSessionService sessionService;

    public AdopterProfileController(
            AdopterProfileService profileService,
            AccountSessionService sessionService
    ) {
        this.profileService = profileService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public ResponseEntity<AdopterProfileDTO> getMyProfile(HttpServletRequest request) {
        Integer userId = resolveUserId(request);
        try {
            return ResponseEntity.ok(profileService.getProfile(userId));
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    @PostMapping
    public ResponseEntity<AdopterProfileDTO> saveMyProfile(
            @RequestBody AdopterProfileDTO dto,
            HttpServletRequest request
    ) {
        Integer userId = resolveUserId(request);
        try {
            return ResponseEntity.ok(profileService.saveProfile(userId, dto));
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    private Integer resolveUserId(HttpServletRequest request) {
        AccountSessionService.AccountSession session = sessionService.verify(request);
        if (session == null || session.account() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Neautentificat");
        }
        long id = session.account().id();
        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ID utilizator invalid în sesiune");
        }
        return (int) id;
    }
}