package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.CenterAdoptionService;
import proiect_ispgl.proiect_ispgl.Service.CenterAdoptionService.Action;
import proiect_ispgl.proiect_ispgl.Service.CenterAdoptionService.RequestView;

import java.util.List;

import static proiect_ispgl.proiect_ispgl.Service.AccountSessionService.VERIFIED_SESSION_ATTRIBUTE;

@RestController
@RequestMapping("/api/shelter/me/adoption-requests")
public class CenterAdoptionController {
    private final CenterAdoptionService adoptions;

    public CenterAdoptionController(CenterAdoptionService adoptions) {
        this.adoptions = adoptions;
    }

    public record RequestChange(@NotNull Action action) {}

    @GetMapping
    public ResponseEntity<List<RequestView>> list(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session) {
        return reply(adoptions.getRequests(session.account().id()));
    }

    @PatchMapping("/{requestId}")
    public ResponseEntity<List<RequestView>> change(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
            @PathVariable int requestId, @Valid @RequestBody RequestChange change) {
        return reply(adoptions.changeRequest(session.account().id(), requestId, change.action()));
    }

    private static ResponseEntity<List<RequestView>> reply(List<RequestView> requests) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(requests);
    }
}
