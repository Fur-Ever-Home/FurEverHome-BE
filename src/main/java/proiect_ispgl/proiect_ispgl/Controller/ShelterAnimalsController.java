package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService.AnimalEdit;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService.AnimalView;

import java.util.List;

import static proiect_ispgl.proiect_ispgl.Service.AccountSessionService.VERIFIED_SESSION_ATTRIBUTE;

@RestController
@RequestMapping("/api/shelter/me/animals")
public class ShelterAnimalsController {
    private final ShelterAnimalService animals;

    public ShelterAnimalsController(ShelterAnimalService animals) { this.animals = animals; }

    public record StatusChange(@NotBlank String status) {}
    public record GalleryOrder(@NotNull @Size(max = 4) List<@NotBlank @Size(max = 255) String> photos) {}

    @PostMapping
    public ResponseEntity<AnimalView> create(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                              @Valid @RequestBody AnimalEdit edit) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(animals.create(session.account().id(), edit));
    }

    @PatchMapping("/{animalId}")
    public ResponseEntity<AnimalView> update(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                              @PathVariable long animalId, @Valid @RequestBody AnimalEdit edit) {
        return reply(animals.update(session.account().id(), animalId, edit));
    }

    @PatchMapping("/{animalId}/status")
    public ResponseEntity<AnimalView> status(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                              @PathVariable long animalId, @Valid @RequestBody StatusChange change) {
        return reply(animals.updateStatus(session.account().id(), animalId, change.status()));
    }

    @PatchMapping("/{animalId}/photos")
    public ResponseEntity<AnimalView> reorder(@RequestAttribute(VERIFIED_SESSION_ATTRIBUTE) AccountSession session,
                                               @PathVariable long animalId, @Valid @RequestBody GalleryOrder order) {
        return reply(animals.reorderPhotos(session.account().id(), animalId, order.photos()));
    }

    private static ResponseEntity<AnimalView> reply(AnimalView value) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);
    }
}
