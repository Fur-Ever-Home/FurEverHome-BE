package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.CerereVoluntariat;
import proiect_ispgl.proiect_ispgl.Repository.CerereVoluntariatRepository;
import proiect_ispgl.proiect_ispgl.Service.EmailService;

@RestController
@RequestMapping("/api/voluntariat")
public class VoluntariatController {

    private final CerereVoluntariatRepository repository;
    private final EmailService emailService;

    public VoluntariatController(CerereVoluntariatRepository repository, EmailService emailService) {
        this.repository = repository;
        this.emailService = emailService;
    }

    @PostMapping
    public CerereVoluntariat inscrieVoluntar(@RequestBody CerereVoluntariat cerere) {
        // 1. Salvează cererea în baza de date Neon
        CerereVoluntariat salvata = repository.save(cerere);

        String activitateText = formatActivitate(cerere.getActivitateDorita());
        String disponibilitateText = formatDisponibilitate(cerere.getDisponibilitate());

        try {
            // 2. Trimite email de notificare către tine (echipa / fundația)
            emailService.trimiteEmail(
                    "fureverhome.contact@gmail.com",
                    "Echipa FurEverHome",
                    "Cerere nouă de voluntariat: " + cerere.getNumeComplet(),
                    "Ai primit o nouă înscriere în echipă!\n\n" +
                            "Nume: " + cerere.getNumeComplet() + "\n" +
                            "Telefon: " + cerere.getTelefon() + "\n" +
                            "Email: " + cerere.getEmail() + "\n" +
                            "Activitate: " + activitateText + "\n" +
                            "Disponibilitate: " + disponibilitateText + "\n" +
                            "Despre: " + cerere.getDespreTine()
            );

            // 3. Trimite email de confirmare către persoana care s-a înscris
            if (cerere.getEmail() != null && !cerere.getEmail().isBlank()) {
                emailService.trimiteEmail(
                        cerere.getEmail(),
                        cerere.getNumeComplet(),
                        "Înscrierea ta ca voluntar pentru adăpostul de animale a fost primită cu succes ! 🐾",
                        "Bună, " + cerere.getNumeComplet() + ",\n\n" +
                                "Vă mulțumim pentru timpul pe care îl puneți la dispoziție și pentru dorința de a susține adăposturile partenere FurEverHome!\n\n" +
                                "Confirmăm că formularul dumneavoastră de înscriere (Activitate: " + activitateText + ", Disponibilitate: " + disponibilitateText + ") a fost înregistrat cu succes și se află în curs de procesare. Echipa noastră va analiza detaliile transmise și te va pune în legătură cu centrele care au cea mai mare nevoie de ajutorul tău.\n\n" +
                                "Vei primi un răspuns din partea noastră în cel mai scurt timp, direct pe această adresă de e-mail.\n\n" +
                                "Cu recunoștință,\n\n" +
                                "Echipa FurEverHome"
                );
            }
        } catch (Exception e) {
            System.err.println("Eroare la trimiterea emailului de voluntariat: " + e.getMessage());
        }

        return salvata;
    }

    private String formatActivitate(String cod) {
        if (cod == null) return "";
        return switch (cod) {
            case "voluntar" -> "Voluntar la adăpost";
            case "sponsor" -> "Sponsor / Parteneriat";
            case "promovare" -> "Promovare și Social Media";
            case "ingrijire" -> "Îngrijire animale la adăpost";
            case "transport" -> "Transport animale / provizii";
            case "evenimente" -> "Organizare evenimente";
            case "altceva" -> "Alte activități";
            default -> cod;
        };
    }

    private String formatDisponibilitate(String cod) {
        if (cod == null) return "";
        return switch (cod) {
            case "weekend" -> "În weekend";
            case "weekdays" -> "În timpul săptămânii";
            case "flexibil" -> "Program flexibil";
            case "peste5ore" -> "Peste 5 ore / săptămână";
            default -> cod;
        };
    }
}