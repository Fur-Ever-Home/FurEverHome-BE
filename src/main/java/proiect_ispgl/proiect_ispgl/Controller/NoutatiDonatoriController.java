package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.NoutateDonator;
import proiect_ispgl.proiect_ispgl.Repository.NoutatiDonatoriRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;

import java.time.LocalDateTime;
import java.util.List;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;

@RestController
@RequestMapping("/api/noutati-donatori")
public class NoutatiDonatoriController {
    private final NoutatiDonatoriRepository repository;
    private final AccountSessionService sessionService;
    private final CentruAnimaleRepository centruAnimaleRepository;
    private final AnimalRepository animalRepository;

    public NoutatiDonatoriController(
            NoutatiDonatoriRepository repository,
            AccountSessionService sessionService,
            CentruAnimaleRepository centruAnimaleRepository,
            AnimalRepository animalRepository
    ) {
        this.repository = repository;
        this.sessionService = sessionService;
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.animalRepository = animalRepository;
    }

    public record NoutateRequest(Long idAnimal, String mesaj) {}

    @PostMapping
    public NoutateDonator creeazaNoutate(
            @RequestBody NoutateRequest body,
            HttpServletRequest request
    ) {
        var session = sessionService.verify(request);

        if (session == null || session.account() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Neautentificat");
        }

        int userId = (int) session.account().id();

        var centru = centruAnimaleRepository
                .findByIdUtilizator(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Nu ai un centru asociat"));

        if (body.mesaj() == null || body.mesaj().isBlank()
                || body.mesaj().length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Mesaj invalid");
        }

        if (body.idAnimal() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Animalul este obligatoriu");
        }

        var animal = animalRepository.findById(body.idAnimal())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Animal inexistent"));

        if (!centru.getIdCentru().equals(animal.getCenterId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Animalul nu aparține centrului tău");
        }

        NoutateDonator noutate = repository
                .findByIdCentruAndIdAnimal(
                        centru.getIdCentru(),
                        body.idAnimal()
                )
                .orElseGet(NoutateDonator::new);
        noutate.setIdCentru(centru.getIdCentru());
        noutate.setIdAnimal(body.idAnimal());
        noutate.setMesaj(body.mesaj().trim());
        noutate.setDataActualizare(LocalDateTime.now());

        return repository.save(noutate);
    }

    @GetMapping("/animal/{idAnimal}")
    public List<NoutateDonator> noutatiPeAnimal(@PathVariable Long idAnimal) {
        return repository.findByIdAnimalOrderByDataActualizareDescIdNoutateDesc(idAnimal);
    }

    @GetMapping("/centru/{idCentru}")
    public List<NoutateDonator> noutatiPeCentru(@PathVariable Integer idCentru) {
        return repository.findByIdCentruOrderByDataActualizareDescIdNoutateDesc(idCentru);
    }

    @GetMapping("/mele")
    public List<NoutateDonator> noutatileMeleCaDonator(HttpServletRequest request) {
        AccountSessionService.AccountSession session = sessionService.verify(request);
        if (session == null || session.account() == null || session.account().id() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Neautentificat");
        }
        return repository.findNoutatiPentruDonator((int) session.account().id());
    }
}
