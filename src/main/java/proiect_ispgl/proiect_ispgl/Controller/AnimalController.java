package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Service.AnimalService;
import proiect_ispgl.proiect_ispgl.Service.FavoritNotificareService;
import proiect_ispgl.proiect_ispgl.dto.AnimalCountDto;
import proiect_ispgl.proiect_ispgl.dto.AnimalResponseDto;

import java.util.List;

@RestController
@RequestMapping("/api/animals")
public class AnimalController {
    private final AnimalService animalService;
    private final AnimalRepository animalRepository;
    private final FavoritNotificareService favoritNotificareService;

    public AnimalController(AnimalService animalService,
                            AnimalRepository animalRepository,
                            FavoritNotificareService favoritNotificareService) {
        this.animalService = animalService;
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

    //endpoint-ul de schimbare status Agnes
    @PatchMapping("/{id}/status")
    public ResponseEntity<AnimalResponseDto> updateStatus(
            @PathVariable Long id,
            @RequestParam String status
    ) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animalul nu exista"));

        String oldStatus = animal.getStatus();
        animal.setStatus(status);
        animalRepository.save(animal);

        favoritNotificareService.notifyOnStatusChange(animal, oldStatus, status);

        return ResponseEntity.ok(animalService.getAnimal(id));
    }
}