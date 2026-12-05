package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.MesajContact;
import proiect_ispgl.proiect_ispgl.Repository.MesajContactRepository;
import proiect_ispgl.proiect_ispgl.Service.EmailService;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final MesajContactRepository repository;
    private final EmailService emailService;

    public ContactController(MesajContactRepository repository, EmailService emailService) {
        this.repository = repository;
        this.emailService = emailService;
    }

    @PostMapping
    public MesajContact trimiteMesaj(@RequestBody MesajContact contact) {
        MesajContact salvat = repository.save(contact);
        String subiectText = formatSubiect(contact.getSubiect());

        try {
            // 1. Notificare către echipa FurEverHome
            emailService.trimiteEmail(
                    "fureverhome.contact@gmail.com",
                    "Echipa FurEverHome",
                    "Mesaj nou pe site [" + subiectText + "] - de la " + contact.getNume(),
                    "Ai primit un mesaj nou prin formularul de contact!\n\n" +
                            "Nume: " + contact.getNume() + "\n" +
                            "Email expeditor: " + contact.getEmail() + "\n" +
                            "Subiect: " + subiectText + "\n\n" +
                            "Mesaj:\n" + contact.getMesaj()
            );

            // 2. Confirmare către persoana care a trimis mesajul
            if (contact.getEmail() != null && !contact.getEmail().isBlank()) {
                emailService.trimiteEmail(
                        contact.getEmail(),
                        contact.getNume(),
                        "Mesajul tău a fost primit cu succes!",
                        "Bună, " + contact.getNume() + ",\n\n" +
                                "Îți mulțumim că ne-ai contactat! Confirmăm faptul că mesajul tău referitor la subiectul: " + subiectText + ", a fost primit cu succes.\n\n" +
                                "Un membru al echipei FurEverHome va analiza solicitarea ta și îți va răspunde în cel mai scurt timp posibil (de obicei, în 1–2 zile lucrătoare) pe această adresă de e-mail.\n\n" +
                                "O zi frumoasă în continuare,\n\n" +
                                "Echipa FurEverHome"
                );
            }
        } catch (Exception e) {
            System.err.println("Eroare la trimiterea emailului de contact: " + e.getMessage());
        }

        return salvat;
    }

    private String formatSubiect(String cod) {
        if (cod == null) return "";
        return switch (cod) {
            case "adoptie" -> "Întrebare despre adopție";
            case "adapost" -> "Sunt un adăpost";
            case "colaborare" -> "Colaborare / Parteneriat";
            case "altceva" -> "Alt subiect";
            default -> cod;
        };
    }
}