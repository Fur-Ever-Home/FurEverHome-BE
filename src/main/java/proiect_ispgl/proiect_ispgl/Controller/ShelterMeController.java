package proiect_ispgl.proiect_ispgl.Controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.UserRegistrationRepository;
import proiect_ispgl.proiect_ispgl.Repository.UtilizatorRepository;
import proiect_ispgl.proiect_ispgl.Service.AccountRegistrationService;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService.AccountSession;
import proiect_ispgl.proiect_ispgl.Service.PhotoDataUrl;
import proiect_ispgl.proiect_ispgl.Service.ShelterAccountService;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService;
import proiect_ispgl.proiect_ispgl.Service.ShelterAnimalService.AnimalView;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.BiConsumer;

@RestController
@RequestMapping("/api/shelter")
public class ShelterMeController {

    public record ShelterMeResponse(
            boolean isNewShelter,
            CentruAnimale shelter,
            List<AnimalView> animals,
            String cui
    ) {}

    public record SettingsResponse(CentruAnimale shelter, String cui) {}

    public record IdentitySettings(
            @NotBlank @Size(max = 150) String name,
            @NotNull @Pattern(regexp = "|ngo|public|private") String organization,
            @NotBlank @Size(max = 255) String county,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 255) String address,
            @NotNull @Size(max = 33) String cui
    ) {}

    public record ContactSettings(
            @NotNull @Size(max = 150) String contact,
            @NotNull @Size(max = 5) String prefix,
            @NotNull @Size(max = 20) String phone,
            @NotBlank @Email @Pattern(regexp = "^[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+\\.[A-Za-z]+$") @Size(max = 120) String email,
            @NotNull @Size(max = 255) String website,
            @Size(max = 255) String facebook,
            @Size(max = 255) String instagram,
            @NotNull @Size(max = 1500) String description,
            @Size(max = 1500) String descriptionEn
    ) {}

    public record BankSettings(
            @NotNull @Size(max = 200) String holder,
            @NotNull @Size(max = 150) String bank,
            @NotNull @Pattern(regexp = "|[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}") String iban,
            @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal contribution,
            @NotNull Boolean acceptsDonations
    ) {}

    public record PhotoSettings(@NotNull @Size(max = PhotoDataUrl.MAX_LENGTH) String logo) {}

    private final CentruAnimaleRepository centruAnimaleRepository;
    private final ShelterAnimalService animals;
    private final UtilizatorRepository userRepository;
    private final UserRegistrationRepository registrationRepository;
    private final ShelterAccountService shelterAccounts;

    public ShelterMeController(
            CentruAnimaleRepository centruAnimaleRepository,
            ShelterAnimalService animals,
            UtilizatorRepository userRepository,
            UserRegistrationRepository registrationRepository,
            ShelterAccountService shelterAccounts
    ) {
        this.centruAnimaleRepository = centruAnimaleRepository;
        this.animals = animals;
        this.userRepository = userRepository;
        this.registrationRepository = registrationRepository;
        this.shelterAccounts = shelterAccounts;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<ShelterMeResponse> getMyShelter(
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        long userId = session.account().id();
        var user = userRepository.findByIdUtilizator(userId).orElseThrow(ShelterMeController::missingAccount);
        CentruAnimale shelter = centruAnimaleRepository.findByIdUtilizator((int) userId).orElse(null);
        List<AnimalView> ownedAnimals = shelter == null ? List.of() : animals.list(shelter.getIdCentru());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ShelterMeResponse(shelter == null, shelter, ownedAnimals, user.getCuiCif()));
    }

    @PostMapping("/me")
    @Transactional
    public ResponseEntity<ShelterMeResponse> saveMyShelter(
            @RequestBody CentruAnimale body,
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        var user = shelterAccounts.lockUser(session.account().id());
        int userId = user.getIdUtilizator().intValue();
        CentruAnimale shelter = centruAnimaleRepository.findByIdUtilizator(userId)
                .orElseGet(CentruAnimale::new);

        shelter.setIdUtilizator(userId);
        if (body.getNumeCentru() != null) shelter.setNumeCentru(body.getNumeCentru());
        if (body.getCodTara() != null) shelter.setCodTara(body.getCodTara());
        if (body.getNrTelefon() != null) shelter.setNrTelefon(body.getNrTelefon());
        if (body.getEmail() != null) shelter.setEmail(body.getEmail());
        if (body.getAdresa() != null) shelter.setAdresa(body.getAdresa());
        if (body.getProgramLucru() != null) shelter.setProgramLucru(body.getProgramLucru());
        if (body.getLatitudine() != null) shelter.setLatitudine(body.getLatitudine());
        if (body.getLongitudine() != null) shelter.setLongitudine(body.getLongitudine());
        if (body.getUrlPozaProfil() != null) shelter.setUrlPozaProfil(body.getUrlPozaProfil());
        if (body.getDescriereRo() != null) shelter.setDescriereRo(body.getDescriereRo());
        if (body.getDescriereEn() != null) shelter.setDescriereEn(body.getDescriereEn());
        if (body.getOras() != null) shelter.setOras(body.getOras());
        if (body.getJudet() != null) shelter.setJudet(body.getJudet());
        if (body.getUrlSiteOficial() != null) shelter.setUrlSiteOficial(body.getUrlSiteOficial());
        if (body.getNrMaximAnimale() != null) shelter.setNrMaximAnimale(body.getNrMaximAnimale());
        if (body.getUrlFacebook() != null) shelter.setUrlFacebook(body.getUrlFacebook());
        if (body.getUrlInstagram() != null) shelter.setUrlInstagram(body.getUrlInstagram());

        CentruAnimale saved = centruAnimaleRepository.save(shelter);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ShelterMeResponse(false, saved, animals.list(saved.getIdCentru()), user.getCuiCif()));
    }

    @PatchMapping("/me/identity")
    @Transactional
    public ResponseEntity<SettingsResponse> saveIdentity(
            @Valid @RequestBody IdentitySettings body,
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        return saveSettings(session, (shelter, user) -> {
            updateCui(user, body.cui().strip());
            String name = body.name().strip();
            user.setNumeCentru(name);
            shelter.setNumeCentru(name);
            shelter.setTipOrganizatie(body.organization());
            shelter.setJudet(body.county().strip());
            shelter.setOras(body.city().strip());
            shelter.setAdresa(body.address().strip());
        });
    }

    @PatchMapping("/me/contact")
    @Transactional
    public ResponseEntity<SettingsResponse> saveContact(
            @Valid @RequestBody ContactSettings body,
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        return saveSettings(session, (shelter, user) -> {
            shelter.setPersoanaContact(body.contact().strip());
            shelter.setCodTara(body.prefix().strip());
            shelter.setNrTelefon(body.phone().strip());
            shelter.setEmail(body.email().strip());
            shelter.setUrlSiteOficial(body.website().strip());
            shelter.setUrlFacebook(body.facebook() == null ? "" : body.facebook().strip());
            shelter.setUrlInstagram(body.instagram() == null ? "" : body.instagram().strip());
            shelter.setDescriereRo(body.description().strip());
            shelter.setDescriereEn(body.descriptionEn() == null ? "" : body.descriptionEn().strip());
        });
    }

    @PatchMapping("/me/bank")
    @Transactional
    public ResponseEntity<SettingsResponse> saveBank(
            @Valid @RequestBody BankSettings body,
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        return saveSettings(session, (shelter, user) -> {
            shelter.setTitularCont(body.holder().strip());
            shelter.setBanca(body.bank().strip());
            shelter.setIban(body.iban());
            shelter.setContributieStandard(body.contribution());
            shelter.setAcceptaDonatii(body.acceptsDonations());
        });
    }

    @PatchMapping("/me/photo")
    @Transactional
    public ResponseEntity<SettingsResponse> savePhoto(
            @Valid @RequestBody PhotoSettings body,
            @RequestAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE) AccountSession session
    ) {
        String logo = body.logo();
        if (!logo.isEmpty() && PhotoDataUrl.decode(logo) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid shelter photo");
        }
        return saveSettings(session, (shelter, user) -> shelter.setUrlPozaProfil(logo.isEmpty() ? null : logo));
    }

    private ResponseEntity<SettingsResponse> saveSettings(AccountSession session,
                                                          BiConsumer<CentruAnimale, Utilizator> update) {
        var user = shelterAccounts.lockUser(session.account().id());
        var shelter = shelterAccounts.findOrInitializeCenter(user);
        update.accept(shelter, user);
        var saved = centruAnimaleRepository.save(shelter);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new SettingsResponse(saved, user.getCuiCif()));
    }

    private static ResponseStatusException missingAccount() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    private void updateCui(Utilizator user, String submitted) {
        if (submitted.equals(user.getCuiCif())) return;
        if (submitted.isEmpty()) {
            user.setCuiCif(null);
            return;
        }
        String cui = AccountRegistrationService.normalizeCui(submitted);
        if (cui.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CUI");
        if (!cui.equals(AccountRegistrationService.normalizeCui(user.getCuiCif()))) {
            registrationRepository.lockCui(cui);
            if (registrationRepository.cuiExists(cui)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "CUI already in use");
            }
        }
        user.setCuiCif(cui);
    }

}