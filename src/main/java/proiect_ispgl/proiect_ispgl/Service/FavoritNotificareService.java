package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.AnimalFavorit;
import proiect_ispgl.proiect_ispgl.Model.NotificareAnimal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalFavoritRepository;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.NotificareAnimalRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class FavoritNotificareService {

    private final AnimalFavoritRepository favoritRepository;
    private final NotificareAnimalRepository notificareRepository;
    private final AnimalRepository animalRepository;

    public FavoritNotificareService(AnimalFavoritRepository favoritRepository,
                                    NotificareAnimalRepository notificareRepository,
                                    AnimalRepository animalRepository) {
        this.favoritRepository = favoritRepository;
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
                notificareRepository.save(notif);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<NotificareAnimal> getNotificationsForUser(Long userId) {
        return notificareRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificareRepository.countByUserIdAndCititaFalse(userId);
    }

    public NotificareAnimal markAsRead(Long notificationId) {
        NotificareAnimal notif = notificareRepository.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notificarea nu exista"));
        notif.setCitita(true);
        return notificareRepository.save(notif);
    }
}
