package proiect_ispgl.proiect_ispgl.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AdopterProfileDTO {
    private String firstName = "";
    private String lastName = "";
    private String phonePrefix = "+40";
    private String phone = "";
    private String address = "";
    private String cityCounty = "";
    private String ageGroup = "";
    private String housing = "";
    private String housingArea = "";
    private String tenure = "";
    private String hasGarden = "";
    private String gardenArea = "";
    private String gardenFenced = "";
    private String fenceHeight = "";
    private String hasFloors = "";
    private String hasElevator = "";
    private String occupation = "";
    private String occupationField = "";
    private String workMode = "";
    private String householdSize = "";
    private String children = "";
    private String childrenVisit = "";
    private String familyAgrees = "";
    private String canCollect = "";
    private String maxPickupKm = "";
    private String experienceLevel = "";
    private String experienceDetails = "";
    private String otherPets = "";
    private String firstOfSpecies = "";
    private String petsSterilized = "";
    private String hoursAlone = "";
    private String daysAlone = "";
    private String placeWhenAlone = "";
    private String placeToSleep = "";
    private String outdoorAccess = "";
    private String changesSchedule = "";
    private String scheduleDetails = "";
    private String intendsToMove = "";
    private String moveDetails = "";
    private String vacationPlan = "";
    private String adoptionPlans = "";
    private String acceptsFollowUp = "no";
    private String agreesToNotify = "no";
    private String agreesToUpdates = "no";
    private String autofill = "yes";
    private String autoSync = "no";

    private List<String> speciesInterest = new ArrayList<>();
    private List<CurrentPetDTO> currentPets = new ArrayList<>();

    @AllArgsConstructor
    @NoArgsConstructor
    @Getter
    @Setter
    public static class CurrentPetDTO {
        private String species = "";
        private String breed = "";
        private String age = "";
        private String sex = "";
        private String sterilized = "";
        private String temperament = "";
    }
}
