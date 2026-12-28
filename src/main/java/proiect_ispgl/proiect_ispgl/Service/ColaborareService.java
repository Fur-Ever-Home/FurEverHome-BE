package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.stereotype.Service;
import proiect_ispgl.proiect_ispgl.dto.ColaborareDto;
import proiect_ispgl.proiect_ispgl.Model.Colaborare;
import proiect_ispgl.proiect_ispgl.Repository.ColaborareRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ColaborareService {

    private final ColaborareRepository colaborareRepository;
    private final CentruAnimaleRepository shelterRepository;

    public ColaborareService(
            ColaborareRepository colaborareRepository,
            CentruAnimaleRepository shelterRepository
    ) {
        this.colaborareRepository = colaborareRepository;
        this.shelterRepository = shelterRepository;
    }

    public List<ColaborareDto> getAllCollaborations() {
        List<ColaborareDto> result = new ArrayList<>();

        shelterRepository.findAll().forEach(shelter -> {
            String desc = (shelter.getOras() != null && !shelter.getOras().isBlank())
                    ? "Centru / adăpost animale — " + shelter.getOras()
                    : "Centru / adăpost animale partener.";
            result.add(new ColaborareDto(
                    "center-" + shelter.getIdCentru(),
                    shelter.getNumeCentru(),
                    "adapost",
                    null,
                    desc,
                    null,
                    null,
                    shelter.getUrlPozaProfil(),
                    shelter.getUrlSiteOficial(),
                    false,
                    100
            ));
        });

        for (Colaborare c : colaborareRepository.findAllByActivTrueOrderByOrdineAscIdAsc()) {
            result.add(toDto("collab-" + c.getId(), c));
        }

        result.sort(Comparator
                .comparingInt(ColaborareDto::ordine)
                .thenComparing(ColaborareDto::nume, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public List<ColaborareDto> getGuideRecommendations() {
        return colaborareRepository.findAllByActivTrueAndShowInGuideTrueOrderByOrdineAscIdAsc()
                .stream()
                .map(c -> toDto("collab-" + c.getId(), c))
                .toList();
    }

    public ColaborareDto create(Colaborare colaborare) {
        Colaborare saved = colaborareRepository.save(colaborare);
        return toDto("collab-" + saved.getId(), saved);
    }

    private ColaborareDto toDto(String id, Colaborare c) {
        return new ColaborareDto(
                id,
                c.getNume(),
                c.getTipEntitate(),
                c.getCategorieGhid(),
                c.getDescriereScurta(),
                c.getProduseRecomandate(),
                c.getBeneficiuGhid(),
                c.getLogoUrl(),
                c.getWebsiteUrl(),
                c.isShowInGuide(),
                c.getOrdine() != null ? c.getOrdine() : 0
        );
    }
}