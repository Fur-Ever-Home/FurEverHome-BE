package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.ImagineAnimal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.ImagineAnimalRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/shelter")
public class ShelterMeController {

    public record ShelterAnimalDto(
            Animal animal,
            String imageUrl,
            List<String> images
    ) {}

    public record ShelterMeResponse(
            boolean isNewShelter,
            CentruAnimale shelter,
            List<ShelterAnimalDto> animals
    ) {}

    private final CentruAnimaleRepository centruAnimaleRepository;
    private final AnimalRepository animalRepository;
    private final ImagineAnimalRepository imagineAnimalRepository;
    private final AccountSessionService sessionService;

    public ShelterMeController(
            CentruAnimaleRepository centruAnimaleRepository,
            AnimalRepository animalRepository,
            ImagineAnimalRepository imagineAnimalRepository,
            AccountSessionService sessionService
    ) {
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.animalRepository = animalRepository;
        this.imagineAnimalRepository = imagineAnimalRepository;
        this.sessionService = sessionService;
    }

    @GetMapping("/me")
    public ResponseEntity<ShelterMeResponse> getMyShelter(HttpServletRequest request) {
        var session = sessionService.verify(request);
        if (session == null || session.account() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        int userId = (int) session.account().id();
        var shelterOpt = centruAnimaleRepository.findByIdUtilizator(userId);
        if (shelterOpt.isEmpty()) {
            return ResponseEntity.ok(new ShelterMeResponse(true, null, List.of()));
        }

        CentruAnimale shelter = shelterOpt.get();
        return ResponseEntity.ok(new ShelterMeResponse(false, shelter, mapAnimalsWithImages(shelter.getIdCentru())));
    }

    @PostMapping("/me")
    public ResponseEntity<ShelterMeResponse> saveMyShelter(
            @RequestBody CentruAnimale body,
            HttpServletRequest request
    ) {
        var session = sessionService.verify(request);
        if (session == null || session.account() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        int userId = (int) session.account().id();
        CentruAnimale shelter = centruAnimaleRepository.findByIdUtilizator(userId)
                .orElseGet(CentruAnimale::new);

        shelter.setIdUtilizator(userId);
        shelter.setNumeCentru(body.getNumeCentru());
        shelter.setCodTara(body.getCodTara());
        shelter.setNrTelefon(body.getNrTelefon());
        shelter.setEmail(body.getEmail());
        shelter.setAdresa(body.getAdresa());
        shelter.setProgramLucru(body.getProgramLucru());
        shelter.setLatitudine(body.getLatitudine());
        shelter.setLongitudine(body.getLongitudine());
        shelter.setUrlPozaProfil(body.getUrlPozaProfil());
        shelter.setDescriereRo(body.getDescriereRo());
        shelter.setDescriereEn(body.getDescriereEn());
        shelter.setOras(body.getOras());
        shelter.setJudet(body.getJudet());
        shelter.setUrlSiteOficial(body.getUrlSiteOficial());
        shelter.setNrMaximAnimale(body.getNrMaximAnimale());
        shelter.setUrlFacebook(body.getUrlFacebook());
        shelter.setUrlInstagram(body.getUrlInstagram());

        CentruAnimale saved = centruAnimaleRepository.save(shelter);
        return ResponseEntity.ok(new ShelterMeResponse(false, saved, mapAnimalsWithImages(saved.getIdCentru())));
    }

    private List<ShelterAnimalDto> mapAnimalsWithImages(Integer centerId) {
        List<Animal> animals = animalRepository.findByCenterId(centerId);
        if (animals.isEmpty()) return List.of();

        List<Long> ids = animals.stream()
                .map(a -> a.getId().longValue())
                .toList();

        Map<Long, List<ImagineAnimal>> imagesByAnimal = imagineAnimalRepository
                .findByAnimalIdInOrderByIsMainDescIdAsc(ids)
                .stream()
                .collect(Collectors.groupingBy(ImagineAnimal::getAnimalId));

        return animals.stream().map(a -> {
            List<String> urls = imagesByAnimal.getOrDefault(a.getId().longValue(), List.of())
                    .stream()
                    .map(ImagineAnimal::getImageUrl)
                    .toList();
            String mainUrl = urls.isEmpty() ? null : urls.get(0);
            return new ShelterAnimalDto(a, mainUrl, urls);
        }).toList();
    }
}