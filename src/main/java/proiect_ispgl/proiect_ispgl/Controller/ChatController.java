package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final CentruAnimaleRepository centruRepo;
    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    private static final int AI_SAFE_LIMIT = 45;
    private static final int MAX_MESSAGE_LENGTH = 700;
    private final AtomicInteger aiCallsToday = new AtomicInteger(0);
    private volatile LocalDate lastReset = LocalDate.now();

    private static final Pattern EMOJI_PATTERN = Pattern.compile("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}]");
    private static final List<String> BAD_WORDS = List.of(
            "prost", "proasta", "idiot", "idioata", "naiba", "dracu", "nesimtit", "fraier", "bou", "tampit", "cretin"
    );
    private static final List<String> OFF_TOPIC = List.of(
            "ce faci", "cum esti", "spune o gluma", "zi o gluma", "vremea", "cine esti", "ce mai zici", "buna ce faci"
    );
    private static final Set<String> GENERIC_SHELTER_WORDS = Set.of(
            "fundatia", "asociatia", "centrul", "centru", "adapostul", "adapost", "casa", "lumea", "lui", "din", "pentru", "animale"
    );

    private static final Map<String, String> CITY_MAP = Map.ofEntries(
            Map.entry("iasi", "Iași"),
            Map.entry("bucuresti", "București"),
            Map.entry("cluj", "Cluj"),
            Map.entry("timis", "Timiș"),
            Map.entry("timisoara", "Timiș"),
            Map.entry("brasov", "Brașov"),
            Map.entry("constanta", "Constanța"),
            Map.entry("sibiu", "Sibiu"),
            Map.entry("oradea", "Bihor"),
            Map.entry("suceava", "Suceava"),
            Map.entry("bacau", "Bacău"),
            Map.entry("galati", "Galați"),
            Map.entry("craiova", "Dolj"),
            Map.entry("ploiesti", "Prahova"),
            Map.entry("arad", "Arad")
    );

    private static final Map<String, String> COLOR_MAP = Map.ofEntries(
            Map.entry("alb", "alb"), Map.entry("alba", "alb"), Map.entry("albi", "alb"), Map.entry("white", "alb"),
            Map.entry("negru", "negru"), Map.entry("neagra", "negru"), Map.entry("negri", "negru"), Map.entry("black", "negru"),
            Map.entry("maro", "maro"), Map.entry("maroniu", "maro"), Map.entry("brown", "maro"),
            Map.entry("gri", "gri"), Map.entry("gray", "gri"), Map.entry("grey", "gri"),
            Map.entry("portocaliu", "portocaliu"), Map.entry("portocalie", "portocaliu"), Map.entry("roscat", "portocaliu"), Map.entry("roscata", "portocaliu"), Map.entry("orange", "portocaliu"),
            Map.entry("auriu", "auriu"), Map.entry("aurie", "auriu"), Map.entry("golden", "auriu"),
            Map.entry("bej", "bej"), Map.entry("crem", "crem"),
            Map.entry("rosu", "rosu"), Map.entry("rosie", "rosu"), Map.entry("roz", "roz"), Map.entry("verde", "verde")
    );

    public ChatController(CentruAnimaleRepository centruRepo) {
        this.centruRepo = centruRepo;
    }

    public record ChatReq(String message, String lang, String role) {}
    public record ChatAction(String label, String url, boolean external) {}
    public record ChatRes(String reply, List<ChatAction> actions, String source) {}

    @PostMapping
    public ResponseEntity<ChatRes> chat(@RequestBody ChatReq req) {
        String raw = req.message() == null ? "" : req.message().trim();
        boolean en = "en".equalsIgnoreCase(req.lang());
        String role = req.role() == null ? "guest" : req.role().toLowerCase(Locale.ROOT);

        // 1. Guardrails (0 AI)
        if (raw.isEmpty() || EMOJI_PATTERN.matcher(raw).find()) {
            return ResponseEntity.ok(new ChatRes(
                    en ? "Please write a text question without emojis."
                            : "Te rog să scrii o întrebare fără emoticoane.",
                    List.of(), "guardrail"));
        }
        if (raw.length() > MAX_MESSAGE_LENGTH) {
            return ResponseEntity.ok(new ChatRes(
                    en ? "Your message is a bit too long. Please summarize your question in 1–2 sentences."
                            : "Mesajul tău este prea lung. Te rog să rezumi întrebarea în 1–2 propoziții scurte.",
                    List.of(), "guardrail"));
        }

        String text = normalize(raw);
        int wordCount = text.split("\\s+").length;

        if (BAD_WORDS.stream().anyMatch(w -> hasWord(text, w))) {
            return ResponseEntity.ok(new ChatRes(
                    en ? "Inappropriate language is not allowed. Please ask about FurEverHome or pet adoption."
                            : "Limbajul neadecvat nu este permis. Te rog adresează o întrebare despre FurEverHome sau adopții.",
                    List.of(), "guardrail"));
        }

        // Off-topic doar dacă e mesaj scurt și nu conține termeni de site/animale
        boolean hasDomainWord = containsAny(text, "adopt", "animal", "cain", "pisic", "adapost", "cerere", "profil", "donat", "vizit", "catalog");
        if (!hasDomainWord && wordCount <= 6 && OFF_TOPIC.stream().anyMatch(text::contains)) {
            return ResponseEntity.ok(new ChatRes(
                    en ? "I can only answer questions about the FurEverHome platform, adoptions, and shelters."
                            : "Te pot ajuta doar cu întrebări despre site-ul FurEverHome, adopții și adăposturi.",
                    List.of(), "guardrail"));
        }

        // 2. Căutare directă în DB pentru adăposturi (potrivire flexibilă pe nume sau cuvânt distinctiv) (0 AI)
        CentruAnimale matchedShelter = findShelterInText(text);
        if (matchedShelter != null && containsAny(text, "adresa", "program", "telefon", "nr de tel", "unde", "contact", "email", "orar", "address", "hours", "phone")) {
            String info = en
                    ? String.format("%s is in %s, address: %s. Hours: %s. Phone: %s.",
                    safe(matchedShelter.getNumeCentru()), safe(matchedShelter.getOras()),
                    safe(matchedShelter.getAdresa()), safe(matchedShelter.getProgramLucru()), safe(matchedShelter.getNrTelefon()))
                    : String.format("%s se află în %s, adresa: %s. Program: %s. Telefon: %s.",
                    safe(matchedShelter.getNumeCentru()), safe(matchedShelter.getOras()),
                    safe(matchedShelter.getAdresa()), safe(matchedShelter.getProgramLucru()), safe(matchedShelter.getNrTelefon()));
            return ResponseEntity.ok(new ChatRes(
                    info,
                    List.of(
                            new ChatAction(en ? "View shelters" : "Vezi adăposturile", "/adaposturi", false),
                            new ChatAction(en ? "Pets at this shelter" : "Animalele acestui adăpost",
                                    "/catalog?shelter=" + enc(matchedShelter.getNumeCentru()), false)
                    ),
                    "db"));
        }

        // 3. Detector inteligent pentru filtrele din Catalog (doar când utilizatorul caută animale, NU la sfaturi/costuri/povești lungi) (0 AI)
        ChatRes filterRes = detectAllCatalogFilters(text, wordCount, matchedShelter, en);
        if (filterRes != null) {
            return ResponseEntity.ok(filterRes);
        }

        // 4. Întrebări frecvente pe rol (doar dacă nu e o poveste complexă care necesită AI) (0 AI)
        if (wordCount <= 18) {
            ChatRes intentRes = matchRoleIntents(text, role, en);
            if (intentRes != null) {
                return ResponseEntity.ok(intentRes);
            }
        }

        // 5. Gemini API (gemini-3.5-flash-lite) cu prag de siguranță 45/50
        if (!LocalDate.now().equals(lastReset)) {
            lastReset = LocalDate.now();
            aiCallsToday.set(0);
        }

        String cleanKey = geminiApiKey == null ? "" : geminiApiKey.trim();
        if (cleanKey.isEmpty() || aiCallsToday.get() >= AI_SAFE_LIMIT) {
            System.out.println("[ChatController] Fallback: keyEmpty=" + cleanKey.isEmpty() + ", aiCallsToday=" + aiCallsToday.get());
            return ResponseEntity.ok(contactFallback(en, true));
        }

        try {
            aiCallsToday.incrementAndGet();
            String systemPrompt = en
                    ? "You are the FurEverHome pet adoption assistant. Reply in English, max 3 short sentences, friendly and clear. " +
                    "Platform facts: physical adoption is free; distance adoption sponsors seniors/special-needs pets monthly; " +
                    "guests must sign in to save favorites, book shelter visits, or submit adoption requests; " +
                    "adopters track requests in My Dashboard (/panoul-meu) and My Requests (/cereri-adoptie); " +
                    "shelters manage requests, calendar, animals, donations, and reports in Shelter Portal (/panou-centru). " +
                    "Never invent shelter addresses, phone numbers, or specific pet names. If unsure, direct to fureverhome.contact@gmail.com. " +
                    "Current user role: " + role
                    : "Ești asistentul platformei de adopție animale FurEverHome. Răspunde strict în română, max 3 propoziții scurte, prietenos și clar. " +
                    "Fapte platformă: adopția fizică este gratuită; adopția la distanță sprijină lunar seniorii sau animalele cu nevoi speciale; " +
                    "vizitatorii (guest) trebuie să își facă cont pentru favorite, vizite și cereri; " +
                    "adoptatorii văd statusul cererilor în Panoul meu (/panoul-meu) și Cererile mele (/cereri-adoptie); " +
                    "centrele gestionează cereri, calendar, animale, donații și rapoarte în Portalul Centrului (/panou-centru). " +
                    "Nu inventa adrese de adăposturi, telefoane sau nume de animale. Dacă nu ești sigur, îndrumă spre fureverhome.contact@gmail.com. " +
                    "Rolul utilizatorului curent: " + role;

            String payload = "{\"contents\":[{\"parts\":[{\"text\":" + jsonEscape(systemPrompt + "\nUser: " + raw) + "}]}]}";

            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=" + cleanKey))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> resp = http.send(httpReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) {
                System.out.println("[ChatController] Gemini HTTP " + resp.statusCode() + ": " + resp.body());
                return ResponseEntity.ok(contactFallback(en, true));
            }

            String extracted = extractGeminiText(resp.body());
            if (extracted == null || extracted.isBlank()) {
                System.out.println("[ChatController] Gemini empty response: " + resp.body());
                return ResponseEntity.ok(contactFallback(en, true));
            }

            return ResponseEntity.ok(new ChatRes(extracted.trim(), List.of(), "ai"));
        } catch (Exception e) {
            System.out.println("[ChatController] Gemini exception: " + e.getMessage());
            return ResponseEntity.ok(contactFallback(en, true));
        }
    }

    private CentruAnimale findShelterInText(String text) {
        List<CentruAnimale> all = centruRepo.findAll();
        // 1. Potrivire exactă pe numele complet al centrului
        for (CentruAnimale c : all) {
            if (c.getNumeCentru() != null && text.contains(normalize(c.getNumeCentru()))) {
                return c;
            }
        }
        // 2. Potrivire pe un cuvânt distinctiv (ex: "sky", "cindy", "azor")
        for (CentruAnimale c : all) {
            if (c.getNumeCentru() == null) continue;
            for (String token : normalize(c.getNumeCentru()).split("\\s+")) {
                if (token.length() >= 3 && !GENERIC_SHELTER_WORDS.contains(token) && hasWord(text, token)) {
                    return c;
                }
            }
        }
        return null;
    }

    private ChatRes detectAllCatalogFilters(String text, int wordCount, CentruAnimale matchedShelter, boolean en) {
        // Dacă e întrebare de sfat / costuri / îngrijire / situație personală („am deja...”, „stau la bloc...”), lasă la Gemini
        if (containsAny(text,
                "cat costa", "cat ma costa", "costa pe luna", "hrana", "hranit", "mancare", "ingrij",
                "recomand", "sfat", "cum sa", "de ce ", "veterinar", "boala", "alergie", "pot sa tin",
                "am deja", "am un ", "am o ", "stau la", "locuiesc la", "ce animal", "ce rasa",
                "how much", "food", "care", "recommend", "advice", "already have", "which pet")) {
            return null;
        }

        // Filtrează catalogul DOAR dacă cere explicit să vadă/caute animale SAU e o căutare scurtă (ex: "pisici albe iasi")
        boolean hasBrowseIntent = containsAny(text,
                "caut", "vreau", "arata", "aveti", "exista", "gasesc", "unde gasesc",
                "disponibil", "catalog", "lista", "filtr", "sa adopt", "adopt o ", "adopt un ",
                "looking for", "show", "find", "available", "browse", "want a", "want to adopt");
        if (!hasBrowseIntent && wordCount > 5) {
            return null;
        }

        List<String> params = new ArrayList<>();

        // Tip adopție
        if (containsAny(text, "la distanta", "distanta", "sponsor", "distance adoption")) {
            params.add("tip=la_distanta");
        } else if (containsAny(text, "adoptie fizica", "physical adoption")) {
            params.add("tip=fizica");
        }

        // Specie (multiplu, cu toleranță la greșeli de tastare uzuale)
        List<String> species = new ArrayList<>();
        if (containsAny(text, "cain", "kain", "catel", "dog", "puppy")) species.add("Caine");
        if (containsAny(text, "pisic", "pisik", "motan", "miau", "cat", "kitten")) species.add("Pisica");
        if (containsAny(text, "iepur", "hamster", "papagal", "dihor", "altele", "other pet")) species.add("Altele");
        if (!species.isEmpty()) params.add("categorie=" + enc(String.join(",", species)));

        // Sex (multiplu, cu word boundary)
        List<String> genders = new ArrayList<>();
        if (hasAnyWord(text, "mascul", "masculi", "baiat", "motan", "male")) genders.add("Mascul");
        if (hasAnyWord(text, "femela", "femele", "fetita", "female")) genders.add("Femela");
        if (!genders.isEmpty()) params.add("gender=" + enc(String.join(",", genders)));

        // Talie (multiplu, cu word boundary ca să nu prindă „problema mare” sau „microcip”)
        List<String> sizes = new ArrayList<>();
        if (containsAny(text, "talie mica") || hasAnyWord(text, "mic", "mica", "mici", "micut", "small")) sizes.add("Mica");
        if (containsAny(text, "talie medie") || hasAnyWord(text, "mediu", "medie", "medium")) sizes.add("Medie");
        if (containsAny(text, "talie mare") || hasAnyWord(text, "mare", "mari", "large", "big")) sizes.add("Mare");
        if (!sizes.isEmpty()) params.add("size=" + enc(String.join(",", sizes)));

        // Vârstă (multiplu)
        List<String> ages = new ArrayList<>();
        if (hasAnyWord(text, "pui", "puisor", "puppy", "kitten", "bebelus")) ages.add("pui");
        if (hasAnyWord(text, "tanar", "tanara", "tineri", "young")) ages.add("tanar");
        if (hasAnyWord(text, "adult", "adulti", "adulta")) ages.add("adult");
        if (hasAnyWord(text, "senior", "seniori", "batran", "batrana", "varstnic")) ages.add("senior");
        if (!ages.isEmpty()) params.add("ageGroup=" + enc(String.join(",", ages)));

        // Temperament (multiplu)
        List<String> temps = new ArrayList<>();
        if (containsAny(text, "jucaus", "playful")) temps.add("jucaus");
        if (hasAnyWord(text, "calm", "calma", "calmi", "linistit", "linistita")) temps.add("calm");
        if (containsAny(text, "energic", "energetic") || hasAnyWord(text, "activ", "activa")) temps.add("energic");
        if (hasAnyWord(text, "timid", "timida", "shy")) temps.add("timid");
        if (!temps.isEmpty()) params.add("temperament=" + enc(String.join(",", temps)));

        // Culoare (multiplu, STRICT cu word boundary ca „ingrijit” să NU prindă „gri”!)
        Set<String> colors = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : COLOR_MAP.entrySet()) {
            if (hasWord(text, e.getKey())) colors.add(e.getValue());
        }
        if (!colors.isEmpty()) params.add("color=" + enc(String.join(",", colors)));

        // Județ / Oraș (multiplu)
        Set<String> counties = new LinkedHashSet<>();
        for (Map.Entry<String, String> e : CITY_MAP.entrySet()) {
            if (hasWord(text, e.getKey())) counties.add(e.getValue());
        }
        if (!counties.isEmpty()) params.add("county=" + enc(String.join(",", counties)));

        // Adăpost
        if (matchedShelter != null) {
            params.add("shelter=" + enc(matchedShelter.getNumeCentru()));
        }

        // Tip locație
        if (hasAnyWord(text, "foster", "temporar")) params.add("locationType=Foster");

        // Compatibilitate & Sănătate (booleans)
        if (containsAny(text, "alte animale", "pet friendly", "cu alti caini", "cu alte pisici")) params.add("petFriendly=true");
        if (containsAny(text, "cu copii", "pentru copii", "child friendly", "kids")) params.add("childFriendly=true");
        if (containsAny(text, "fara alergii", "hipoalergenic", "no allergies")) params.add("noAllergies=true");
        if (containsAny(text, "microcip", "cipat", "microchipped")) params.add("microchipped=true");
        if (containsAny(text, "vaccinat", "vaccinated")) params.add("vaccinated=true");
        if (containsAny(text, "sterilizat", "castrat", "sterilized")) params.add("sterilized=true");
        if (containsAny(text, "deparazitat", "dewormed")) params.add("dewormed=true");

        if (params.isEmpty()) return null;

        String url = "/catalog?" + String.join("&", params);
        return new ChatRes(
                en ? "I filtered the catalog based on your criteria:"
                        : "Am pregătit catalogul filtrat exact după criteriile tale:",
                List.of(new ChatAction(en ? "Open filtered catalog" : "Deschide catalogul filtrat", url, false)),
                "filter");
    }

    private ChatRes matchRoleIntents(String text, String role, boolean en) {
        // --- SHELTER (CENTRU) ---
        if ("shelter".equals(role)) {
            if (containsAny(text, "cereri", "asteptare", "aprob", "resping", "requests", "approve")) {
                return new ChatRes(
                        en ? "Review, approve, or reject incoming adoption requests in the Requests section."
                                : "Poți verifica, aproba sau respinge cererile primite din secțiunea Cereri.",
                        List.of(new ChatAction(en ? "Open Requests" : "Vezi cererile", "/panou-centru/cereri", false)), "faq");
            }
            if (containsAny(text, "vizit", "calendar", "program", "orar", "schedule")) {
                return new ChatRes(
                        en ? "Configure visit hours and view today's scheduled visits in Calendar."
                                : "Poți configura programul de vizite și vedea programările de azi în secțiunea Calendar.",
                        List.of(new ChatAction(en ? "Open Calendar" : "Deschide Calendar", "/panou-centru/calendar", false)), "faq");
            }
            if (containsAny(text, "adaug", "rezervat", "editez", "sterge", "add pet", "manage")) {
                return new ChatRes(
                        en ? "Add new pets, update medical records, or manage reserved animals in the Animals tab."
                                : "Poți adăuga animale noi, actualiza fișele și gestiona animalele rezervate din secțiunea Animale.",
                        List.of(new ChatAction(en ? "Manage Animals" : "Animale", "/panou-centru/animale", false)), "faq");
            }
            if (containsAny(text, "donati", "raport", "statistic", "noutati", "donations", "reports")) {
                return new ChatRes(
                        en ? "Track monthly donations, donor updates, and shelter reports here:"
                                : "Poți urmări donațiile lunare, noutățile pentru donatori și rapoartele aici:",
                        List.of(
                                new ChatAction(en ? "Donations" : "Donații", "/panou-centru/donatii", false),
                                new ChatAction(en ? "Reports" : "Rapoarte", "/panou-centru/rapoarte", false)
                        ), "faq");
            }
        }

        // --- ADOPTER (CONT ACTIV) ---
        if ("adopter".equals(role)) {
            if (containsAny(text, "status", "cerere", "cereri", "anulez", "anulare", "nu raspunde", "requests", "cancel")) {
                return new ChatRes(
                        en ? "Track request stages, contact the shelter, or cancel a request from My Requests."
                                : "Poți urmări etapele cererilor, contacta adăpostul sau anula o cerere din Cererile mele.",
                        List.of(
                                new ChatAction(en ? "My Requests" : "Cererile mele", "/cereri-adoptie", false),
                                new ChatAction(en ? "My Dashboard" : "Panoul meu", "/panoul-meu", false)
                        ), "faq");
            }
            if (containsAny(text, "profil", "editez", "datele mele", "procent", "profile")) {
                return new ChatRes(
                        en ? "Update your home, family, and pet experience details in My Profile."
                                : "Îți poți actualiza datele despre locuință și experiență din Profilul meu.",
                        List.of(new ChatAction(en ? "My Profile" : "Profilul meu", "/profilul-meu", false)), "faq");
            }
            if (containsAny(text, "favorit", "salvat", "inima", "saved")) {
                return new ChatRes(
                        en ? "View all pets you saved in your Favorites list:"
                                : "Poți vedea toate animalele salvate în pagina Favorite:",
                        List.of(new ChatAction(en ? "Favorites" : "Favorite", "/favorite", false)), "faq");
            }
            if (containsAny(text, "card", "plata", "donati", "payment", "donations")) {
                return new ChatRes(
                        en ? "Manage saved payment cards and view your distance adoptions in My Dashboard."
                                : "Poți gestiona cardurile salvate și donațiile tale din Panoul meu sau Adopții la distanță.",
                        List.of(
                                new ChatAction(en ? "My Dashboard" : "Panoul meu", "/panoul-meu", false),
                                new ChatAction(en ? "Distance Adoptions" : "Adopții la distanță", "/adoptii-distanta", false)
                        ), "faq");
            }
            if (containsAny(text, "notificari", "alerta", "notifications")) {
                return new ChatRes(
                        en ? "Check all your updates and shelter messages in Notifications."
                                : "Poți vedea toate actualizările și mesajele în pagina Notificări.",
                        List.of(new ChatAction(en ? "Notifications" : "Notificări", "/notificari", false)), "faq");
            }
        }

        // --- GUEST & GENERAL ---
        if ("guest".equals(role) && containsAny(text, "favorit", "vizit", "cont", "inregistrare", "login", "register", "sign in", "nu merge sa")) {
            return new ChatRes(
                    en ? "To save favorites, schedule visits, or submit adoption requests, please sign in or create an account."
                            : "Pentru a salva la favorite, programa vizite sau trimite cereri de adopție, autentifică-te sau creează un cont.",
                    List.of(new ChatAction(en ? "Sign in / Register" : "Autentificare / Cont nou", "/login", false)), "faq");
        }
        if (containsAny(text, "cum adopt", "pasi", "proces", "ghid", "acte", "document", "buletin", "how to adopt", "guide")) {
            return new ChatRes(
                    en ? "Adoption is simple: create an account, complete your profile, and submit a request. Full steps are in the Adopter Guide."
                            : "Adopția este simplă: creezi cont, completezi profilul și trimiți cererea. Toți pașii și actele sunt în Ghidul Adoptatorului.",
                    List.of(new ChatAction(en ? "Adopter Guide" : "Ghidul adoptatorului", "/ghidul-adoptatorului", false)), "faq");
        }
        if (containsAny(text, "cat costa adoptia", "costa adoptia", "pret adoptie", "e gratuit", "este gratuit", "adoption free")) {
            return new ChatRes(
                    en ? "Physical adoption on FurEverHome is completely free. You can optionally support shelters via donations."
                            : "Adopția fizică pe FurEverHome este complet gratuită. Opțional, poți susține adăposturile prin donații.",
                    List.of(new ChatAction(en ? "Browse Catalog" : "Vezi catalogul", "/catalog", false)), "faq");
        }
        if (containsAny(text, "voluntar", "colabor", "partener", "donat", "volunteer", "partner", "donate")) {
            return new ChatRes(
                    en ? "You can apply as a volunteer, donate, or partner with us on the Collaborations page."
                            : "Te poți înscrie ca voluntar, poți dona sau colabora cu noi din pagina Colaborări.",
                    List.of(new ChatAction(en ? "Collaborations" : "Colaborări", "/colaborari", false)), "faq");
        }
        if (containsAny(text, "adapost", "centr", "harta", "shelter", "map")) {
            return new ChatRes(
                    en ? "Browse all partner shelters, addresses, and map locations on the Shelters page."
                            : "Poți vedea toate adăposturile partenere, adresele și harta pe pagina Adăposturi.",
                    List.of(new ChatAction(en ? "Shelters" : "Adăposturi", "/adaposturi", false)), "faq");
        }
        if (containsAny(text, "gdpr", "confidentialitate", "date personale", "privacy", "cookies")) {
            return new ChatRes(
                    en ? "You can read how we protect your data in our Privacy Policy and GDPR pages."
                            : "Poți consulta modul în care protejăm datele tale în Politica de confidențialitate și GDPR.",
                    List.of(new ChatAction("GDPR", "/GDPR", false)), "faq");
        }
        if (containsAny(text, "mail", "email", "contact", "suport", "ajutor", "help")) {
            return contactFallback(en, false);
        }

        return null;
    }

    private ChatRes contactFallback(boolean en, boolean unavailable) {
        String msg = unavailable
                ? (en ? "The assistant is currently unavailable. Please email us at fureverhome.contact@gmail.com or use our contact form."
                : "Momentan agentul nu este disponibil. Ne poți scrie pe email la fureverhome.contact@gmail.com sau poți completa formularul de contact.")
                : (en ? "You can reach us at fureverhome.contact@gmail.com or via the contact form:"
                : "Ne poți contacta la fureverhome.contact@gmail.com sau prin formularul de contact:");
        return new ChatRes(msg, List.of(
                new ChatAction(en ? "Contact form" : "Formular contact", "/despre-noi", false),
                new ChatAction(en ? "Send email" : "Trimite email", "mailto:fureverhome.contact@gmail.com", true)
        ), "fallback");
    }

    private boolean containsAny(String text, String... keywords) {
        for (String k : keywords) {
            if (text.contains(k)) return true;
        }
        return false;
    }

    private boolean hasWord(String text, String word) {
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(word) + "(?![a-z0-9])").matcher(text).find();
    }

    private boolean hasAnyWord(String text, String... words) {
        for (String w : words) {
            if (hasWord(text, w)) return true;
        }
        return false;
    }

    private String safe(String val) {
        return val == null || val.isBlank() ? "-" : val;
    }

    private String enc(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private String jsonEscape(String s) {
        if (s == null) return "\"\"";
        return "\"" + s
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t") + "\"";
    }

    private String extractGeminiText(String json) {
        if (json == null) return null;
        StringBuilder result = new StringBuilder();
        int searchFrom = 0;

        while (true) {
            int idx = json.indexOf("\"text\"", searchFrom);
            if (idx == -1) break;

            int colon = json.indexOf(':', idx + 6);
            if (colon == -1) break;
            int q1 = json.indexOf('"', colon + 1);
            if (q1 == -1) break;

            StringBuilder part = new StringBuilder();
            boolean esc = false;
            int i = q1 + 1;
            for (; i < json.length(); i++) {
                char ch = json.charAt(i);
                if (esc) {
                    if (ch == 'n') part.append('\n');
                    else if (ch == 'r') part.append('\r');
                    else if (ch == 't') part.append('\t');
                    else part.append(ch);
                    esc = false;
                } else if (ch == '\\') {
                    esc = true;
                } else if (ch == '"') {
                    break;
                } else {
                    part.append(ch);
                }
            }

            // Ignoră blocurile marcate cu "thought": true
            int lookAheadEnd = Math.min(json.length(), i + 60);
            String after = json.substring(i, lookAheadEnd);
            if (!after.contains("\"thought\": true") && !after.contains("\"thought\":true")) {
                if (result.length() > 0) result.append("\n");
                result.append(part);
            }

            searchFrom = i + 1;
        }
        return result.toString().trim();
    }

    private String normalize(String input) {
        if (input == null) return "";
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}