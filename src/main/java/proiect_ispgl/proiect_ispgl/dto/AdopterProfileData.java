
package proiect_ispgl.proiect_ispgl.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdopterProfileData(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Pattern(regexp = "(?:\\+[1-9][0-9]{0,3})?") String phonePrefix,
        @Pattern(regexp = "(?=.{0,30}$)[0-9 ().-]*") String phone,
        @Size(max = 320) String address,
        @Pattern(regexp = "|apartment|house|other") String housing,
        @Pattern(regexp = "(?:[0-9]{1,6}(?:\\.[0-9]{1,4})?)?") String housingArea,
        @Pattern(regexp = "|yes|no") String outdoorAccess,
        @Pattern(regexp = "|18–24|25–34|35–44|45–54|55–64|65\\+") String ageGroup,
        @Pattern(regexp = "|employee|student|retired|unemployed|self-employed|other") String occupation,
        @Pattern(regexp = "|[1-5]|6\\+") String householdSize,
        @Pattern(regexp = "|[0-5]|6\\+") String children,
        @Pattern(regexp = "|yes|no") String childrenVisit,
        @Pattern(regexp = "|yes|no") String familyAgrees,
        @Pattern(regexp = "|yes|no") String canCollect,
        @Pattern(regexp = "|yes|no") String otherPets,
        @Pattern(regexp = "|[0-9]|1[0-9]|2[0-4]") String hoursAlone,
        @Pattern(regexp = "|[0-7]") String daysAlone,
        @Size(max = 1500) String placeWhenAlone,
        @Size(max = 1500) String adoptionPlans,
        @Size(max = 100) String cityCounty,
        @Pattern(regexp = "|own|rent|family") String tenure,
        @Pattern(regexp = "|yes|no") String hasGarden,
        @Pattern(regexp = "(?:[0-9]{1,6}(?:\\.[0-9]{1,4})?)?") String gardenArea,
        @Pattern(regexp = "|yes|no") String gardenFenced,
        @Size(max = 100) String fenceHeight,
        @Pattern(regexp = "|yes|no") String hasFloors,
        @Pattern(regexp = "|yes|no") String hasElevator,
        @Size(max = 100) String occupationField,
        @Pattern(regexp = "|remote|hybrid|onsite|shifts|other") String workMode,
        @Pattern(regexp = "|[0-9]{1,4}|10000") String maxPickupKm,
        @Size(max = 6) List<@Pattern(regexp = "dog|cat|rabbit|bird|rodent|other") String> speciesInterest,
        @Pattern(regexp = "|first|past|current") String experienceLevel,
        @Size(max = 1500) String experienceDetails,
        @Size(max = 20) List<@Valid CurrentPet> currentPets,
        @Size(max = 100) String placeToSleep,
        @Pattern(regexp = "|yes|no") String changesSchedule,
        @Size(max = 1500) String scheduleDetails,
        @Pattern(regexp = "|yes|no") String intendsToMove,
        @Size(max = 1500) String moveDetails,
        @Size(max = 1500) String vacationPlan,
        @Pattern(regexp = "|yes|no") String acceptsFollowUp,
        @Pattern(regexp = "|yes|no") String agreesToNotify,
        @Pattern(regexp = "|yes|no") String agreesToUpdates,
        @Pattern(regexp = "|yes|no") String autofill,
        @Pattern(regexp = "|yes|no") String autoSync) {

    public record CurrentPet(
            @Size(max = 100) String species,
            @Size(max = 100) String breed,
            @Size(max = 100) String age,
            @Pattern(regexp = "|female|male") String sex,
            @Pattern(regexp = "|yes|no") String sterilized,
            @Size(max = 100) String temperament) {
    }
}
