package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.CerereAdoptieService;
import proiect_ispgl.proiect_ispgl.dto.AdoptionRequestDTO;

import java.util.List;

@RestController
@RequestMapping("/api/adoption-requests")
public class AdoptionRequestController {
    private final CerereAdoptieService cerereAdoptieService;
    private final AccountSessionService sessionService;

    public AdoptionRequestController(
            CerereAdoptieService cerereAdoptieService,
            AccountSessionService sessionService
    ) {
        this.cerereAdoptieService = cerereAdoptieService;
        this.sessionService = sessionService;
    }

    @GetMapping
    public ResponseEntity<List<AdoptionRequestDTO>> getMyRequests(HttpServletRequest request) {
        Integer userId = resolveUserId(request);
        return ResponseEntity.ok(cerereAdoptieService.getRequestsForUser(userId));
    }

    @PostMapping
    public ResponseEntity<AdoptionRequestDTO> createRequest(
            @RequestBody AdoptionRequestDTO dto,
            HttpServletRequest request
    ) {
        Integer userId = resolveUserId(request);
        AdoptionRequestDTO created = cerereAdoptieService.createRequest(userId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRequest(
            @PathVariable String id,
            HttpServletRequest request
    ) {
        Integer userId = resolveUserId(request);
        cerereAdoptieService.cancelRequest(userId, id);
        return ResponseEntity.noContent().build();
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
