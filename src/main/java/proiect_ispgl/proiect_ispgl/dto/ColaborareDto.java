package proiect_ispgl.proiect_ispgl.dto;

public record ColaborareDto(
        String id,
        String nume,
        String tipEntitate,
        String categorieGhid,
        String descriereScurta,
        String produseRecomandate,
        String beneficiuGhid,
        String logoUrl,
        String websiteUrl,
        boolean showInGuide,
        int ordine
) {}