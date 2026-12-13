package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.AnimalService;
import proiect_ispgl.proiect_ispgl.Service.FavoritNotificareService;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService;
import proiect_ispgl.proiect_ispgl.dto.AnimalCountDto;
import proiect_ispgl.proiect_ispgl.dto.AnimalResponseDto;

import java.time.Duration;
import java.util.List;

import static proiect_ispgl.proiect_ispgl.Service.AccountSessionService.VERIFIED_SESSION_ATTRIBUTE;

@RestController
@RequestMapping("/api/animals")
public class AnimalController {
    private final AnimalService animalService;
    private final ShelterAnimalService shelterAnimals;
    private final AnimalRepository animalRepository;
    private final FavoritNotificareService favoritNotificareService;

    public AnimalController(AnimalService animalService,
                            ShelterAnimalService shelterAnimals,
                            AnimalRepository animalRepository,
                            FavoritNotificareService favoritNotificareService) {
        this.animalService = animalService;
        this.shelterAnimals = shelterAnimals;
        this.animalRepository = animalRepository;
        this.favoritNotificareService = favoritNotificareService;
    }

    @GetMapping("/count")
    public AnimalCountDto getAnimalCount() {
        return new AnimalCountDto(animalService.countAnimals());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AnimalResponseDto> getAnimal(@PathVariable Long id) {
        return ResponseEntity.ok(animalService.getAnimal(id));
    }

    @GetMapping("/photos/{photoId}")
    public ResponseEntity<byte[]> getPhoto(@PathVariable long photoId) {
        var photo = shelterAnimals.readPhoto(photoId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePublic())
                .header("X-Content-Type-Options", "nosniff").body(photo.bytes());
    }

    @GetMapping
    public ResponseEntity<List<AnimalResponseDto>> getAnimals(
            @RequestParam(required = false) String adoptionType,
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String locationType,
            @RequestParam(required = false) String temperament,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String shelter,
            @RequestParam(required = false) Integer shelterId,
            @RequestParam(required = false) Boolean petFriendly,
            @RequestParam(required = false) Boolean childFriendly,
            @RequestParam(required = false) Boolean vaccinated,
            @RequestParam(required = false) Boolean dewormed,
            @RequestParam(required = false) Boolean sterilized,
            @RequestParam(required = false) Integer limit
    ) {
        List<AnimalResponseDto> animals = animalService.getAnimals(
                adoptionType, species, gender, ageGroup, locationType,
                temperament, color, size, shelter, shelterId, petFriendly,
                childFriendly, vaccinated, dewormed, sterilized, limit
        );
        return ResponseEntity.ok(animals);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AnimalResponseDto> updateStatus(
            @RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
            @PathVariable Long id,
            @RequestParam String status
    ) {
        String oldStatus = animalRepository.findById(id)
                .map(Animal::getStatus)
                .orElse(null);

        shelterAnimals.updateStatus(session.account().id(), id, status);

        animalRepository.findById(id).ifPresent(animal ->
                favoritNotificareService.notifyOnStatusChange(animal, oldStatus, animal.getStatus())
        );

        return ResponseEntity.ok(animalService.getAnimal(id));
    }
}