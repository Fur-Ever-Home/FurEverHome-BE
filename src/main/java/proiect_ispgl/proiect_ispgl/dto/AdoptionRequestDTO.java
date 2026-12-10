package proiect_ispgl.proiect_ispgl.dto;

import java.util.Map;
public record AdoptionRequestDTO (
        String id,
        Object animalId,
        String animalName,
        String animalImage,
        String shelterName,
        Integer shelterId,
        String shelterLocation,
        String submittedDate,
        String completedDate,
        String proposedVisit,
        String visitDate,
        String visitTime,
        String preferredSlot,
        String status,
        String statusBadge,
        String stage,
        String reviewNote,
        String approvedNote,
        String applicantNotes,
        String applicantDetails,
        String signatureName,
        String signatureImage,
        Map<String, Object> acceptedConditions
) {}
