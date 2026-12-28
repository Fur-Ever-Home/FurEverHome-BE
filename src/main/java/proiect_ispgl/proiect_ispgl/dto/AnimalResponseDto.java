package proiect_ispgl.proiect_ispgl.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnimalResponseDto {
    private Long id;
    private String name;
    private String species;
    private String county;
    private String breed;
    private String status;
    private String gender;
    private String age;
    private String ageGroup;
    private String locationType;
    private String temperament;
    private String color;
    private String size;
    private String shelter;
    private Integer shelterId;
    private boolean petFriendly;
    private boolean childFriendly;
    private boolean vaccinated;
    private boolean dewormed;
    private boolean sterilized;
    private String imageUrl;
    private String adoptionType;
    private String needType;
    private Integer fundingPercent;
    private Integer calculatedFundingPercent;
    private LocalDateTime createdAt;
    private String description;
    private String descriptionEn;
    private Boolean isDistanceAdoption;
    private boolean apartmentFriendly;
    private boolean houseFriendly;
    private Boolean microchipped;
    private String allergiesAndConditions;
    private String healthStatus;
    private List<String> images;
    private List<MedicalTreatmentDto> treatments;
    private BigDecimal monthlyDonationTarget;
    private BigDecimal fundedAmount;
    private BigDecimal remainingAmount;
    private String fundingMonth;
    private boolean fundingTargetConfigured;

}
