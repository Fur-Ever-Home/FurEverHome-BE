
package proiect_ispgl.proiect_ispgl.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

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
        @Size(max = 1500) String adoptionPlans) {
}
