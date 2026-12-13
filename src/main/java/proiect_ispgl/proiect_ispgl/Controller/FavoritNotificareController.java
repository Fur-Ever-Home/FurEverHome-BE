package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.AnimalFavorit;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.FavoritNotificareService;
import proiect_ispgl.proiect_ispgl.Service.FavoritNotificareService.NotificationView;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FavoritNotificareController {

    private final FavoritNotificareService service;

    public FavoritNotificareController(FavoritNotificareService service) {
        this.service = service;
    }

    private AccountSession requireSession(AccountSession session) {
        if (session == null || session.account() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Trebuie sa fii autentificat");
        }
        return session;
    }

    @GetMapping("/favorites")
    public List<AnimalFavorit> getFavorites(
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        return service.getFavoritesByUser(userId);
    }

    @PostMapping("/favorites/{animalId}")
    public Map<String, Object> addFavorite(
            @PathVariable Long animalId,
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        boolean alreadyFav = service.getFavoritesByUser(userId).stream()
                .anyMatch(f -> animalId.equals(f.getAnimalId()));
        if (!alreadyFav) {
            service.toggleFavorite(userId, animalId);
        }
        return Map.of("favorite", true, "animalId", animalId);
    }

    @DeleteMapping("/favorites/{animalId}")
    public Map<String, Object> removeFavorite(
            @PathVariable Long animalId,
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        boolean isFav = service.getFavoritesByUser(userId).stream()
                .anyMatch(f -> animalId.equals(f.getAnimalId()));
        if (isFav) {
            service.toggleFavorite(userId, animalId);
        }
        return Map.of("favorite", false, "animalId", animalId);
    }

    @GetMapping("/notifications")
    public List<NotificationView> getNotifications(
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        return service.getNotificationsForUser(userId);
    }

    @GetMapping("/notifications/unread-count")
    public long getUnreadCount(
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        return service.getUnreadCount(userId);
    }

    @PatchMapping("/notifications/{id}/read")
    public Map<String, Object> markAsRead(
            @PathVariable String id,
            @RequestAttribute(value = AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, required = false)
            AccountSession session
    ) {
        long userId = requireSession(session).account().id();
        return service.markAsRead(userId, id);
    }
}