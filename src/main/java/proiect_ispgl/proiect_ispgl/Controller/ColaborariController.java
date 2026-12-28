package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.Colaborare;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereVoluntariatRepository;
import proiect_ispgl.proiect_ispgl.Repository.DonatieBaniRepository;
import proiect_ispgl.proiect_ispgl.Service.ColaborareService;
import proiect_ispgl.proiect_ispgl.dto.ColaborareDto;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ColaborariController {

    private final CentruAnimaleRepository centruAnimaleRepository;
    private final DonatieBaniRepository donatieBaniRepository;
    private final CerereVoluntariatRepository cerereVoluntariatRepository;
    private final ColaborareService colaborareService;

    public ColaborariController(
            CentruAnimaleRepository centruAnimaleRepository,
            DonatieBaniRepository donatieBaniRepository,
            CerereVoluntariatRepository cerereVoluntariatRepository,
            ColaborareService colaborareService
    ) {
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.donatieBaniRepository = donatieBaniRepository;
        this.cerereVoluntariatRepository = cerereVoluntariatRepository;
        this.colaborareService = colaborareService;
    }

    @GetMapping("/colaborari/stats")
    public Map<String, Long> getStats() {
        long partners = centruAnimaleRepository.count();
        long sponsors = donatieBaniRepository.count();
        long volunteers = cerereVoluntariatRepository.count();
        return Map.of(
                "partners", partners,
                "sponsors", sponsors,
                "volunteers", volunteers
        );
    }

    @GetMapping("/colaborari")
    public List<ColaborareDto> getColaborari() {
        return colaborareService.getAllCollaborations();
    }

    @GetMapping("/ghid-adoptator/recomandari")
    public List<ColaborareDto> getRecomandariGhid() {
        return colaborareService.getGuideRecommendations();
    }

    @PostMapping("/colaborari")
    @ResponseStatus(HttpStatus.CREATED)
    public ColaborareDto createColaborare(@RequestBody Colaborare colaborare) {
        return colaborareService.create(colaborare);
    }
}