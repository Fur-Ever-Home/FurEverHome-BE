package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.CerereVoluntariatRepository;
import proiect_ispgl.proiect_ispgl.Repository.DonatieBaniRepository;

import java.util.Map;

@RestController
@RequestMapping("/api/colaborari")
public class ColaborariController {

    private final CentruAnimaleRepository centruAnimaleRepository;
    private final DonatieBaniRepository donatieBaniRepository;
    private final CerereVoluntariatRepository cerereVoluntariatRepository;

    public ColaborariController(
            CentruAnimaleRepository centruAnimaleRepository,
            DonatieBaniRepository donatieBaniRepository,
            CerereVoluntariatRepository cerereVoluntariatRepository
    ) {
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.donatieBaniRepository = donatieBaniRepository;
        this.cerereVoluntariatRepository = cerereVoluntariatRepository;
    }

    @GetMapping("/stats")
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
}