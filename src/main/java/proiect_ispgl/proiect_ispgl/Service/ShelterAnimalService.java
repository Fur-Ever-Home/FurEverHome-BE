package proiect_ispgl.proiect_ispgl.Service;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.Animal;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.FisaMedicala;
import proiect_ispgl.proiect_ispgl.Model.ImagineAnimal;
import proiect_ispgl.proiect_ispgl.Repository.AnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.FisaMedicalaRepository;
import proiect_ispgl.proiect_ispgl.Repository.ImagineAnimalRepository;
import proiect_ispgl.proiect_ispgl.Repository.VisitBookingRepository;
import proiect_ispgl.proiect_ispgl.dto.AnimalPhotoLink;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShelterAnimalService {
    public record AnimalView(Animal animal, FisaMedicala medical, String imageUrl, List<String> images, boolean statusLocked) {}

    public record AnimalEdit(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 255) String species,
            @Size(max = 120) String breed,
            @NotBlank @Size(max = 120) String age,
            @Size(max = 255) String ageGroup,
            @NotBlank @Size(max = 255) String gender,
            @NotBlank @Size(max = 255) String size,
            @Size(max = 120) String color,
            @Size(max = 120) String temperament,
            @Size(max = 255) String housing,
            @NotBlank String status,
            boolean distance,
            @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal monthlyGoal,
            @Size(max = 120) String needType,
            Boolean vaccinated, Boolean dewormed, Boolean sterilized, Boolean microchipped,
            Boolean petFriendly, Boolean childFriendly, Boolean apartmentFriendly, Boolean houseFriendly,
            @Size(max = 1500) String allergiesAndConditions,
            @NotBlank @Size(max = 1500) String description,
            @Size(max = 1500) String descriptionEn,
            @NotNull @Size(max = 4) List<@NotBlank @Size(max = PhotoDataUrl.MAX_LENGTH) String> photos
    ) {}

    private enum AnimalStatus {
        AVAILABLE("Disponibil"), RESERVED("Rezervat"), ADOPTED("Adoptat");

        private final String label;

        AnimalStatus(String label) { this.label = label; }

        static AnimalStatus from(String value) {
            if (value == null) return null;
            return switch (value.strip().toLowerCase(Locale.ROOT)) {
                case "available", "disponibil" -> AVAILABLE;
                case "reserved", "rezervat" -> RESERVED;
                case "adopted", "adoptat" -> ADOPTED;
                default -> null;
            };
        }
    }

    private final AnimalRepository animals;
    private final CentruAnimaleRepository centers;
    private final ShelterAccountService accounts;
    private final FisaMedicalaRepository medicalFiles;
    private final ImagineAnimalRepository photos;
    private final VisitBookingRepository bookings;
    private final FavoritNotificareService notifications;

    public ShelterAnimalService(AnimalRepository animals, CentruAnimaleRepository centers, ShelterAccountService accounts,
                                FisaMedicalaRepository medicalFiles, ImagineAnimalRepository photos, VisitBookingRepository bookings,
                                FavoritNotificareService notifications) {
        this.animals = animals;
        this.centers = centers;
        this.accounts = accounts;
        this.medicalFiles = medicalFiles;
        this.photos = photos;
        this.bookings = bookings;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<AnimalView> list(int centerId) {
        return toViews(animals.findByCenterId(centerId));
    }

    @Transactional
    public AnimalView create(long userId, AnimalEdit edit) {
        var center = accounts.findOrInitializeCenter(accounts.lockUser(userId));
        if (center.getIdCentru() == null) center = centers.save(center);
        var animal = new Animal();
        animal.setCenterId(center.getIdCentru());
        animal.setShelterName(center.getNumeCentru());
        animal.setCreatedAt(LocalDateTime.now(VisitCalendarService.VISIT_ZONE));
        return save(animal, edit);
    }

    @Transactional
    public AnimalView update(long userId, long id, AnimalEdit edit) {
        return save(lockOwnedAnimal(userId, id), edit);
    }

    @Transactional
    public AnimalView updateStatus(long userId, long id, String status) {
        Animal animal = lockOwnedAnimal(userId, id);
        applyStatus(animal, status);
        return toView(animal);
    }

    @Transactional
    public AnimalView reorderPhotos(long userId, long id, List<String> order) {
        Animal animal = lockOwnedAnimal(userId, id);
        List<ImagineAnimal> existing = photos.findByAnimalIdOrderByPositionAscIdAsc(id);
        List<String> references = existing.stream().map(ImagineAnimal::getImageUrl).sorted().toList();
        if (!references.equals(order.stream().sorted().toList())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The photo gallery changed");
        }
        saveGallery(id, existing, order);
        return toView(animal);
    }

    @Transactional(readOnly = true)
    public PhotoDataUrl readPhoto(long id) {
        var photo = photos.findById(id).filter(row -> row.getContent() != null && row.getContentType() != null)
                .orElseThrow(ShelterAnimalService::notFound);
        return new PhotoDataUrl(photo.getContentType(), photo.getContent());
    }

    private AnimalView save(Animal animal, AnimalEdit edit) {
        if (edit.distance() && (edit.monthlyGoal() == null || edit.monthlyGoal().compareTo(BigDecimal.ONE) < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A monthly target is required for distance adoption");
        }
        applyStatus(animal, edit.status());
        animal.setName(edit.name().strip());
        animal.setSpecies(edit.species().strip());
        animal.setBreed(clean(edit.breed()));
        animal.setAge(edit.age().strip());
        animal.setAgeGroup(clean(edit.ageGroup()));
        animal.setGender(edit.gender().strip());
        animal.setSize(edit.size().strip());
        animal.setColor(clean(edit.color()));
        animal.setTemperament(clean(edit.temperament()));
        animal.setLocationType("foster".equalsIgnoreCase(edit.housing()) ? "Foster" : "Shelter");
        animal.setAdoptionType(edit.distance() ? "distanta" : "fizica");
        animal.setMonthlyDonationTarget(edit.distance() ? edit.monthlyGoal() : null);
        animal.setNeedType(edit.distance() ? clean(edit.needType()) : null);
        animal.setPetFriendly(Boolean.TRUE.equals(edit.petFriendly()));
        animal.setChildFriendly(Boolean.TRUE.equals(edit.childFriendly()));
        animal.setApartmentFriendly(Boolean.TRUE.equals(edit.apartmentFriendly()));
        animal.setHouseFriendly(Boolean.TRUE.equals(edit.houseFriendly()));
        animal.setDescription(edit.description().strip());
        animal.setDescriptionEn(clean(edit.descriptionEn()));
        animal = animals.save(animal);

        long id = animal.getId();
        var file = medicalFiles.findByAnimalId(id).orElseGet(FisaMedicala::new);
        file.setAnimalId(id);
        file.setIsVaccinated(Boolean.TRUE.equals(edit.vaccinated()));
        file.setIsDewormed(Boolean.TRUE.equals(edit.dewormed()));
        file.setIsSterilized(Boolean.TRUE.equals(edit.sterilized()));
        file.setMicrochipped(Boolean.TRUE.equals(edit.microchipped()));
        file.setAllergiesAndConditions(clean(edit.allergiesAndConditions()));
        medicalFiles.save(file);
        saveGallery(id, photos.findByAnimalIdOrderByPositionAscIdAsc(id), edit.photos());
        return toView(animal);
    }

    private Animal lockOwnedAnimal(long userId, long animalId) {
        int centerId = centers.findByIdUtilizator((int) userId).map(CentruAnimale::getIdCentru)
                .orElseThrow(ShelterAnimalService::notFound);
        centers.findForUpdateByIdCentru(centerId).orElseThrow(ShelterAnimalService::notFound);
        return animals.findById(animalId).filter(animal -> Objects.equals(animal.getCenterId(), centerId))
                .orElseThrow(ShelterAnimalService::notFound);
    }

    private void applyStatus(Animal animal, String value) {
        AnimalStatus desired = AnimalStatus.from(value);
        if (desired == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid animal status");
        String oldStatus = animal.getStatus();
        if (desired == AnimalStatus.from(oldStatus)) return;
        if (animal.getId() != null && activeVisitIds(List.of(animal)).contains(animal.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The animal has an active visit");
        }
        animal.setStatus(desired.label);
        animal.setAdoptedAt(desired == AnimalStatus.ADOPTED ? LocalDateTime.now(VisitCalendarService.VISIT_ZONE) : null);
        if (animal.getId() != null) notifications.notifyOnStatusChange(animal, oldStatus, desired.label);
    }

    private void saveGallery(long animalId, List<ImagineAnimal> existing, List<String> order) {
        var unused = new HashMap<String, ArrayDeque<ImagineAnimal>>();
        for (ImagineAnimal photo : existing) unused.computeIfAbsent(photo.getImageUrl(), key -> new ArrayDeque<>()).add(photo);
        for (int position = 0; position < order.size(); position++) {
            String value = order.get(position);
            var matches = unused.get(value);
            ImagineAnimal photo = matches == null ? null : matches.pollFirst();
            if (photo == null) {
                var upload = PhotoDataUrl.decode(value);
                if (upload == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid animal photo");
                photo = new ImagineAnimal();
                photo.setAnimalId(animalId);
                photo.setContent(upload.bytes());
                photo.setContentType(upload.contentType());
                photo.setImageUrl("");
            }
            photo.setPosition((short) position);
            photo.setIsMain(position == 0);
            if (photo.getId() == null) {
                photos.save(photo);
                photo.setImageUrl("/api/animals/photos/" + photo.getId());
            }
        }
        photos.deleteAll(unused.values().stream().flatMap(ArrayDeque::stream).toList());
    }

    private AnimalView toView(Animal animal) {
        return toViews(List.of(animal)).getFirst();
    }

    private List<AnimalView> toViews(List<Animal> records) {
        if (records.isEmpty()) return List.of();
        List<Long> ids = records.stream().map(Animal::getId).toList();
        var medical = medicalFiles.findByAnimalIdIn(ids).stream().collect(Collectors.toMap(FisaMedicala::getAnimalId, Function.identity()));
        var gallery = photos.findOrderedLinks(ids).stream().collect(Collectors.groupingBy(AnimalPhotoLink::animalId,
                Collectors.mapping(AnimalPhotoLink::imageUrl, Collectors.toList())));
        Set<Long> locked = activeVisitIds(records);
        return records.stream().map(animal -> {
            List<String> urls = gallery.getOrDefault(animal.getId(), List.of());
            return new AnimalView(animal, medical.get(animal.getId()), urls.isEmpty() ? null : urls.getFirst(), urls,
                    locked.contains(animal.getId()));
        }).toList();
    }

    private Set<Long> activeVisitIds(List<Animal> records) {
        var centerByAnimal = new HashMap<Integer, Integer>();
        records.stream().filter(animal -> animal.getId() <= Integer.MAX_VALUE)
                .forEach(animal -> centerByAnimal.put(animal.getId().intValue(), animal.getCenterId()));
        if (centerByAnimal.isEmpty()) return Set.of();
        return bookings.findByAnimalIdIn(centerByAnimal.keySet()).stream()
                .filter(row -> row.getCenterId() == null || Objects.equals(row.getCenterId(), centerByAnimal.get(row.getAnimalId())))
                .filter(row -> VisitCalendarService.isOpenVisit(row.getAction(), row.getStatus()))
                .map(row -> row.getAnimalId().longValue()).collect(Collectors.toSet());
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
