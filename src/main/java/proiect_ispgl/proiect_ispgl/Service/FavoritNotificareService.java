package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.AnimalFavorit;
import proiect_ispgl.proiect_ispgl.Model.Notificare;
import proiect_ispgl.proiect_ispgl.Model.NotificareAnimal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalFavoritRepository;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.NotificareAnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.NotificareRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class FavoritNotificareService {

    public record NotificationView(
            String id,
            String sursa,
            String titlu,
            String mesaj,
            String tip,
            boolean citita,
            LocalDateTime createdAt,
            Long animalId
    ) {}

    private final AnimalFavoritRepository favoritRepository;
    private final NotificareAnimalRepository notificareAnimalRepository;
    private final NotificareRepository notificareRepository;
    private final AnimalRepository animalRepository;

    public FavoritNotificareService(
            AnimalFavoritRepository favoritRepository,
            NotificareAnimalRepository notificareAnimalRepository,
            NotificareRepository notificareRepository,
            AnimalRepository animalRepository
    ) {
        this.favoritRepository = favoritRepository;
        this.notificareAnimalRepository = notificareAnimalRepository;
        this.notificareRepository = notificareRepository;
        this.animalRepository = animalRepository;
    }

    public Map<String, Object> toggleFavorite(Long userId, Long animalId) {
        if (!animalRepository.existsById(animalId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Animalul nu exista");
        }

        return favoritRepository.findByUserIdAndAnimalId(userId, animalId)
                .map(existing -> {
                    favoritRepository.delete(existing);
                    return Map.<String, Object>of("favorite", false, "animalId", animalId);
                })
                .orElseGet(() -> {
                    AnimalFavorit fav = new AnimalFavorit();
                    fav.setUserId(userId);
                    fav.setAnimalId(animalId);
                    fav.setCreatedAt(LocalDateTime.now());
                    favoritRepository.save(fav);
                    return Map.<String, Object>of("favorite", true, "animalId", animalId);
                });
    }

    @Transactional(readOnly = true)
    public List<AnimalFavorit> getFavoritesByUser(Long userId) {
        return favoritRepository.findByUserId(userId);
    }

    public void createUserNotification(Integer userId, String titlu, String mesaj) {
        if (userId == null || userId <= 0 || mesaj == null || mesaj.isBlank()) {
            return;
        }
        Notificare n = new Notificare();
        n.setIdUtilizator(userId);
        n.setTitlu(titlu == null || titlu.isBlank() ? "Notificare FurEverHome" : titlu.trim());
        n.setMesaj(mesaj.trim());
        n.setCanal("in_app");
        n.setStatusCitire(false);
        n.setDataTrimitere(LocalDateTime.now());
        notificareRepository.save(n);
    }

    public void notifyOnStatusChange(Animal animal, String oldStatus, String newStatus) {
        String normOld = oldStatus == null ? "" : oldStatus.trim().toLowerCase();
        String normNew = newStatus == null ? "" : newStatus.trim().toLowerCase();

        if (normOld.equals(normNew)) {
            return;
        }

        String tip = null;
        String mesaj = null;

        if (normNew.contains("rezerv") || normNew.equals("reserved")) {
            tip = "REZERVAT";
            mesaj = "Animalul " + animal.getName() + " de la favorite a devenit rezervat.";
        } else if (normNew.contains("adopt") || normNew.equals("adopted")) {
            tip = "ADOPTAT";
            mesaj = "Vești bune! Animalul " + animal.getName() + " de la favorite a fost adoptat.";
        } else if ((normOld.contains("rezerv") || normOld.equals("reserved"))
                && (normNew.contains("disponibil") || normNew.equals("available"))) {
            tip = "DISPONIBIL";
            mesaj = "Animalul " + animal.getName() + " de la favorite este din nou disponibil!";
        }

        if (mesaj != null) {
            List<AnimalFavorit> favorite = favoritRepository.findByAnimalId(animal.getId());
            for (AnimalFavorit fav : favorite) {
                NotificareAnimal notif = new NotificareAnimal();
                notif.setUserId(fav.getUserId());
                notif.setAnimalId(animal.getId());
                notif.setTip(tip);
                notif.setMesaj(mesaj);
                notif.setCitita(false);
                notif.setCreatedAt(LocalDateTime.now());
                notificareAnimalRepository.save(notif);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationView> getNotificationsForUser(Long userId) {
        List<NotificationView> result = new ArrayList<>();

        for (Notificare n : notificareRepository.findByIdUtilizatorOrderByDataTrimitereDescIdNotificareDesc(userId.intValue())) {
            result.add(new NotificationView(
                    "n-" + n.getIdNotificare(),
                    "notificari",
                    n.getTitlu(),
                    n.getMesaj(),
                    "GENERAL",
                    Boolean.TRUE.equals(n.getStatusCitire()),
                    n.getDataTrimitere(),
                    null
            ));
        }

        for (NotificareAnimal na : notificareAnimalRepository.findByUserIdOrderByCreatedAtDesc(userId)) {
            result.add(new NotificationView(
                    "a-" + na.getId(),
                    "notificari_animale",
                    "Actualizare animal favorit",
                    na.getMesaj(),
                    na.getTip(),
                    na.isCitita(),
                    na.getCreatedAt(),
                    na.getAnimalId()
            ));
        }

        result.sort(Comparator.comparing(
                NotificationView::createdAt,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return result;
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificareRepository.countByIdUtilizatorAndStatusCitireFalse(userId.intValue())
                + notificareAnimalRepository.countByUserIdAndCititaFalse(userId);
    }

    public Map<String, Object> markAsRead(Long userId, String rawNotificationId) {
        if (rawNotificationId == null || rawNotificationId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID notificare invalid");
        }

        if (rawNotificationId.startsWith("n-")) {
            int id = parseId(rawNotificationId.substring(2));
            Notificare n = notificareRepository.findByIdNotificareAndIdUtilizator(id, userId.intValue())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificarea nu exista"));
            n.setStatusCitire(true);
            notificareRepository.save(n);
            return Map.of("id", "n-" + n.getIdNotificare(), "citita", true);
        }

        String numericPart = rawNotificationId.startsWith("a-") ? rawNotificationId.substring(2) : rawNotificationId;
        long id = parseLongId(numericPart);
        NotificareAnimal na = notificareAnimalRepository.findById(id)
                .filter(item -> userId.equals(item.getUserId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificarea nu exista"));
        na.setCitita(true);
        notificareAnimalRepository.save(na);
        return Map.of("id", "a-" + na.getId(), "citita", true);
    }

    private static int parseId(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID notificare invalid");
        }
    }

    private static long parseLongId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID notificare invalid");
        }
    }
}