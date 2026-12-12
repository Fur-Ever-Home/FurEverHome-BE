package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proiect_ispgl.proiect_ispgl.Model.ProfilAdoptator;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;
import proiect_ispgl.proiect_ispgl.Repository.ProfilAdoptatorRepository;
import proiect_ispgl.proiect_ispgl.Repository.UtilizatorRepository;
import proiect_ispgl.proiect_ispgl.dto.AdopterProfileDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class AdopterProfileService {

    private final UtilizatorRepository utilizatorRepository;
    private final ProfilAdoptatorRepository profilAdoptatorRepository;

    public AdopterProfileService(
            UtilizatorRepository utilizatorRepository,
            ProfilAdoptatorRepository profilAdoptatorRepository
    ) {
        this.utilizatorRepository = utilizatorRepository;
        this.profilAdoptatorRepository = profilAdoptatorRepository;
    }

    @Transactional(readOnly = true)
    public AdopterProfileDTO getProfile(Integer userId) {
        Utilizator user = utilizatorRepository.findByIdUtilizator(userId.longValue())
                .orElseThrow(() -> new NoSuchElementException("Utilizatorul nu a fost găsit"));

        AdopterProfileDTO dto = new AdopterProfileDTO();
        dto.setFirstName(nvl(user.getPrenume()));
        dto.setLastName(nvl(user.getNume()));
        dto.setPhonePrefix(notBlankOrDefault(user.getCodTara(), "+40"));
        dto.setPhone(nvl(user.getTelefon()));

        Optional<ProfilAdoptator> optProfile = profilAdoptatorRepository.findByUtilizatorId(userId);
        if (optProfile.isEmpty()) {
            return dto;
        }

        ProfilAdoptator p = optProfile.get();
        if (p.getPrefixTara() != null && !p.getPrefixTara().isBlank()) {
            dto.setPhonePrefix(p.getPrefixTara());
        }
        dto.setAddress(nvl(p.getAdresa()));
        dto.setCityCounty(joinCityCounty(p.getOras(), p.getJudet()));
        dto.setAgeGroup(nvl(p.getGrupaVarsta()));
        dto.setHousing(nvl(p.getTipLocuinta()));
        dto.setHousingArea(p.getSuprafataLocuinta() != null ? p.getSuprafataLocuinta().stripTrailingZeros().toPlainString() : "");
        dto.setTenure(nvl(p.getRegimLocuinta()));
        dto.setHasGarden(nvl(p.getAreCurte()));
        dto.setGardenArea(p.getSuprafataCurte() != null ? p.getSuprafataCurte().stripTrailingZeros().toPlainString() : "");
        dto.setGardenFenced(nvl(p.getCurteImprejmuita()));
        dto.setFenceHeight(nvl(p.getInaltimeGard()));
        dto.setHasFloors(nvl(p.getAreEtaje()));
        dto.setHasElevator(nvl(p.getAreLift()));
        dto.setOccupation(nvl(p.getSituatieProfesionala()));
        dto.setOccupationField(nvl(p.getOcupatieDomeniu()));
        dto.setWorkMode(nvl(p.getProgramZilnic()));
        dto.setHouseholdSize(nvl(p.getNrPersoaneLocuinta()));
        dto.setChildren(nvl(p.getNrCopiiLocuinta()));
        dto.setChildrenVisit(nvl(p.getCopiiInVizita()));
        dto.setFamilyAgrees(nvl(p.getAcordMembriFamilie()));
        dto.setCanCollect(nvl(p.getPoatePreluaPersonal()));
        dto.setMaxPickupKm(p.getMaxPickupKm() != null ? p.getMaxPickupKm().stripTrailingZeros().toPlainString() : "");
        dto.setExperienceLevel(nvl(p.getExperientaAnimale()));
        dto.setExperienceDetails(nvl(p.getDetaliiExperienta()));
        dto.setOtherPets(nvl(p.getAreAlteAnimale()));
        dto.setFirstOfSpecies(nvl(p.getPrimulDinSpecie()));
        dto.setPetsSterilized(nvl(p.getAnimaleSterilizate()));
        dto.setHoursAlone(nvl(p.getOreSingurZi()));
        dto.setDaysAlone(nvl(p.getZileSingurSaptamana()));
        dto.setPlaceWhenAlone(nvl(p.getUndeStaSingur()));
        dto.setPlaceToSleep(nvl(p.getUndeDoarme()));
        dto.setOutdoorAccess(nvl(p.getAccesExterior()));
        dto.setChangesSchedule(nvl(p.getSchimbareProgram()));
        dto.setScheduleDetails(nvl(p.getDetaliiSchimbareProgram()));
        dto.setIntendsToMove(nvl(p.getMutareInCurand()));
        dto.setMoveDetails(nvl(p.getDetaliiMutare()));
        dto.setVacationPlan(nvl(p.getIngrijireVacante()));
        dto.setAdoptionPlans(nvl(p.getPlanIngrijireAdoptie()));
        dto.setAutofill(notBlankOrDefault(p.getAutoCompletare(), "yes"));
        dto.setAutoSync(notBlankOrDefault(p.getSincronizareAutomata(), "no"));

        if (p.getSpeciiDorite() != null) {
            dto.setSpeciesInterest(new ArrayList<>(p.getSpeciiDorite()));
        }

        if (p.getAnimaleActuale() != null) {
            List<AdopterProfileDTO.CurrentPetDTO> pets = new ArrayList<>();
            for (AdopterProfileDTO.CurrentPetDTO item : p.getAnimaleActuale()) {
                AdopterProfileDTO.CurrentPetDTO pet = new AdopterProfileDTO.CurrentPetDTO();
                pet.setSpecies(nvl(item.getSpecies()));
                pet.setBreed(nvl(item.getBreed()));
                pet.setAge(nvl(item.getAge()));
                pet.setSex(nvl(item.getSex()));
                pet.setSterilized(nvl(item.getSterilized()));
                pet.setTemperament(nvl(item.getTemperament()));
                pets.add(pet);
            }
            dto.setCurrentPets(pets);
        }

        if (p.getAcordMonitorizare() instanceof Map<?, ?> agreement) {
            dto.setAcceptsFollowUp(asYesNo(agreement.get("acceptsFollowUp")));
            dto.setAgreesToNotify(asYesNo(agreement.get("agreesToNotify")));
            dto.setAgreesToUpdates(asYesNo(agreement.get("agreesToUpdates")));
        }

        return dto;
    }

    @Transactional
    public AdopterProfileDTO saveProfile(Integer userId, AdopterProfileDTO dto) {
        Utilizator user = utilizatorRepository.findForUpdateByIdUtilizator(userId.longValue())
                .orElseThrow(() -> new NoSuchElementException("Utilizatorul nu a fost găsit"));

        user.setPrenume(nvl(dto.getFirstName()));
        user.setNume(nvl(dto.getLastName()));
        user.setCodTara(notBlankOrDefault(dto.getPhonePrefix(), "+40"));
        user.setTelefon(nvl(dto.getPhone()));
        utilizatorRepository.save(user);

        ProfilAdoptator p = profilAdoptatorRepository.findByUtilizatorId(userId)
                .orElseGet(() -> {
                    ProfilAdoptator created = new ProfilAdoptator();
                    created.setUtilizatorId(userId);
                    created.setCreatedAt(LocalDateTime.now());
                    return created;
                });

        String[] cityAndCounty = splitCityCounty(dto.getCityCounty());
        p.setPrefixTara(notBlankOrDefault(dto.getPhonePrefix(), "+40"));
        p.setOras(cityAndCounty[0]);
        p.setJudet(cityAndCounty[1]);
        p.setAdresa(nvl(dto.getAddress()));
        p.setMaxPickupKm(parseDecimal(dto.getMaxPickupKm()));
        p.setTipLocuinta(nvl(dto.getHousing()));
        p.setSuprafataLocuinta(parseDecimal(dto.getHousingArea()));
        p.setAreCurte(nvl(dto.getHasGarden()));
        p.setSuprafataCurte(parseDecimal(dto.getGardenArea()));
        p.setProgramZilnic(nvl(dto.getWorkMode()));
        p.setExperientaAnimale(nvl(dto.getExperienceLevel()));
        p.setDetaliiExperienta(nvl(dto.getExperienceDetails()));
        p.setSpeciiDorite(dto.getSpeciesInterest() != null ? dto.getSpeciesInterest() : List.of());
        p.setAutoCompletare(notBlankOrDefault(dto.getAutofill(), "yes"));
        p.setSincronizareAutomata(notBlankOrDefault(dto.getAutoSync(), "no"));
        p.setAreAlteAnimale(nvl(dto.getOtherPets()));
        p.setPrimulDinSpecie(nvl(dto.getFirstOfSpecies()));
        p.setAnimaleSterilizate(nvl(dto.getPetsSterilized()));
        p.setOreSingurZi(nvl(dto.getHoursAlone()));
        p.setZileSingurSaptamana(nvl(dto.getDaysAlone()));
        p.setUndeStaSingur(nvl(dto.getPlaceWhenAlone()));
        p.setAccesExterior(nvl(dto.getOutdoorAccess()));
        p.setUndeDoarme(nvl(dto.getPlaceToSleep()));

        List<AdopterProfileDTO.CurrentPetDTO> petsList = new ArrayList<>();
        if (dto.getCurrentPets() != null) {
            for (AdopterProfileDTO.CurrentPetDTO pet : dto.getCurrentPets()) {
                AdopterProfileDTO.CurrentPetDTO copy = new AdopterProfileDTO.CurrentPetDTO();
                copy.setSpecies(nvl(pet.getSpecies()));
                copy.setBreed(nvl(pet.getBreed()));
                copy.setAge(nvl(pet.getAge()));
                copy.setSex(nvl(pet.getSex()));
                copy.setSterilized(nvl(pet.getSterilized()));
                copy.setTemperament(nvl(pet.getTemperament()));
                petsList.add(copy);
            }
        }
        p.setAnimaleActuale(petsList);

        p.setGrupaVarsta(nvl(dto.getAgeGroup()));
        p.setRegimLocuinta(nvl(dto.getTenure()));
        p.setAreEtaje(nvl(dto.getHasFloors()));
        p.setAreLift(nvl(dto.getHasElevator()));
        p.setCurteImprejmuita(nvl(dto.getGardenFenced()));
        p.setInaltimeGard(nvl(dto.getFenceHeight()));
        p.setSituatieProfesionala(nvl(dto.getOccupation()));
        p.setOcupatieDomeniu(nvl(dto.getOccupationField()));
        p.setNrPersoaneLocuinta(nvl(dto.getHouseholdSize()));
        p.setNrCopiiLocuinta(nvl(dto.getChildren()));
        p.setCopiiInVizita(nvl(dto.getChildrenVisit()));
        p.setAcordMembriFamilie(nvl(dto.getFamilyAgrees()));
        p.setPoatePreluaPersonal(nvl(dto.getCanCollect()));
        p.setSchimbareProgram(nvl(dto.getChangesSchedule()));
        p.setDetaliiSchimbareProgram(nvl(dto.getScheduleDetails()));
        p.setMutareInCurand(nvl(dto.getIntendsToMove()));
        p.setDetaliiMutare(nvl(dto.getMoveDetails()));
        p.setIngrijireVacante(nvl(dto.getVacationPlan()));
        p.setPlanIngrijireAdoptie(nvl(dto.getAdoptionPlans()));

        Map<String, Object> acord = new LinkedHashMap<>();
        acord.put("acceptsFollowUp", notBlankOrDefault(dto.getAcceptsFollowUp(), "no"));
        acord.put("agreesToNotify", notBlankOrDefault(dto.getAgreesToNotify(), "no"));
        acord.put("agreesToUpdates", notBlankOrDefault(dto.getAgreesToUpdates(), "no"));
        p.setAcordMonitorizare(acord);
        p.setUpdatedAt(LocalDateTime.now());

        p.setDescrieriAnimale(petsList);

        profilAdoptatorRepository.save(p);
        return getProfile(userId);
    }

    private String nvl(String val) {
        return val == null ? "" : val;
    }

    private String notBlankOrDefault(String val, String def) {
        return (val == null || val.isBlank()) ? def : val;
    }

    private String asYesNo(Object val) {
        return "yes".equalsIgnoreCase(String.valueOf(val)) ? "yes" : "no";
    }

    private BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return new BigDecimal(raw.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String joinCityCounty(String city, String county) {
        String c = nvl(city).trim();
        String j = nvl(county).trim();
        if (!c.isEmpty() && !j.isEmpty()) return c + ", " + j;
        return !c.isEmpty() ? c : j;
    }

    private String[] splitCityCounty(String cityCounty) {
        if (cityCounty == null || cityCounty.isBlank()) return new String[]{"", ""};
        String[] parts = cityCounty.split(",", 2);
        String city = parts[0].trim();
        String county = parts.length > 1 ? parts[1].trim() : "";
        return new String[]{city, county};
    }
}
