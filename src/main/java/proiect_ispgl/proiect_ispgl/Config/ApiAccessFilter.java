package proiect_ispgl.proiect_ispgl.Config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import proiect_ispgl.proiect_ispgl.Controller.PasswordResetController;
import proiect_ispgl.proiect_ispgl.Service.AccountSessionService;
import proiect_ispgl.proiect_ispgl.Service.ShelterApprovalService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;

public class ApiAccessFilter extends OncePerRequestFilter {
    private static final Set<String> PUBLIC_GET = Set.of(
            "/api/ping",
            "/api/animals",
            "/api/animals/count",
            "/api/shelters",
            "/api/colaborari",
            "/api/colaborari/stats",
            "/api/ghid-adoptator/recomandari",
            ShelterApprovalService.PATH
    );
    private static final Set<String> PUBLIC_POST = Set.of(
            "/api/auth/register",
            "/api/auth/login",
            PasswordResetController.PATH + "/request",
            PasswordResetController.PATH + "/confirm",
            ShelterApprovalService.PATH,
            "/api/contact",
            "/api/donatii",
            "/api/voluntariat",
            "/api/chat"
    );

    private static final Pattern ANIMAL_DETAIL = Pattern.compile("/api/animals/[+-]?[0-9]+");
    private static final Pattern ANIMAL_AVAILABILITY = Pattern.compile("/api/animals/[0-9]+/availability");
    private static final Pattern ANIMAL_STATUS = Pattern.compile("/api/animals/[0-9]+/status");
    private static final Pattern ANIMAL_PHOTO = Pattern.compile("/api/animals/photos/[0-9]+");
    private static final Pattern FAVORITE = Pattern.compile("/api/favorites/[0-9]+");
    private static final Pattern ADOPTION_REQUESTS = Pattern.compile("/api/adoption-requests");
    private static final Pattern ADOPTION_REQUEST_ITEM = Pattern.compile("/api/adoption-requests/[^/]+");
    private static final Pattern NOTIFICATION_READ = Pattern.compile("/api/notifications/(?:[na]-)?[0-9]+/read");
    private static final Pattern SHELTER_SETTINGS = Pattern.compile("/api/shelter/me/(identity|contact|bank|photo)");
    private static final String SHELTER_CALENDAR = "/api/shelter/me/calendar";
    private static final Pattern SHELTER_CALENDAR_DAY = Pattern.compile(SHELTER_CALENDAR + "/[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final String SHELTER_REQUESTS = "/api/shelter/me/adoption-requests";
    private static final Pattern SHELTER_REQUEST_ITEM = Pattern.compile(SHELTER_REQUESTS + "/[0-9]+");
    private static final String SHELTER_ANIMALS = "/api/shelter/me/animals";
    private static final Pattern SHELTER_ANIMAL = Pattern.compile(SHELTER_ANIMALS + "/[0-9]+(?:/(?:status|photos))?");
    private static final Pattern DONATION_STATS = Pattern.compile("/api/donatii/centru/[0-9]+/statistici");
    private static final Pattern DONATION_HISTORY = Pattern.compile("/api/donatii/centru/[0-9]+/istoric");
    private static final Pattern DONOR_UPDATES_ANIMAL = Pattern.compile("/api/noutati-donatori/animal/[0-9]+");
    private static final Pattern DONOR_UPDATES_CENTER = Pattern.compile("/api/noutati-donatori/centru/[0-9]+");

    private final AccountSessionService sessions;

    public ApiAccessFilter(AccountSessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String method = request.getMethod();
        boolean read = "GET".equals(method) || "HEAD".equals(method);
        boolean post = "POST".equals(method);
        boolean delete = "DELETE".equals(method);
        boolean patch = "PATCH".equals(method);

        // 1. Rute publice (nu necesita autentificare)
        if ((read && (PUBLIC_GET.contains(path) || ANIMAL_DETAIL.matcher(path).matches()
                || ANIMAL_AVAILABILITY.matcher(path).matches() || ANIMAL_PHOTO.matcher(path).matches()
                || DONOR_UPDATES_ANIMAL.matcher(path).matches() || DONOR_UPDATES_CENTER.matcher(path).matches()))
                || (post && PUBLIC_POST.contains(path))) {
            chain.doFilter(request, response);
            return;
        }

        // 2. Identificarea rutelor protejate
        boolean sessionRoute = read && "/api/auth/session".equals(path);
        boolean logoutRoute = post && "/api/auth/logout".equals(path);

        boolean favoritesRead = read && "/api/favorites".equals(path);
        boolean favoriteWrite = (post || delete) && FAVORITE.matcher(path).matches();

        boolean profileRead = read && "/api/adopter/profile".equals(path);
        boolean profileWrite = post && "/api/adopter/profile".equals(path);

        boolean adoptionRead = read && ADOPTION_REQUESTS.matcher(path).matches();
        boolean adoptionWrite = (post || delete)
                && (ADOPTION_REQUESTS.matcher(path).matches() || ADOPTION_REQUEST_ITEM.matcher(path).matches());

        boolean notificationsRead = read && ("/api/notifications".equals(path) || "/api/notifications/unread-count".equals(path));
        boolean notificationReadPatch = patch && NOTIFICATION_READ.matcher(path).matches();

        boolean shelterMeRead = read && ("/api/shelter/me".equals(path) || "/api/shelter/me/reports".equals(path)
                || SHELTER_CALENDAR.equals(path) || SHELTER_REQUESTS.equals(path));
        boolean shelterMeWrite = (post && ("/api/shelter/me".equals(path) || SHELTER_ANIMALS.equals(path)))
                || (patch && (SHELTER_SETTINGS.matcher(path).matches() || SHELTER_CALENDAR.equals(path)
                || SHELTER_CALENDAR_DAY.matcher(path).matches() || SHELTER_REQUEST_ITEM.matcher(path).matches()
                || SHELTER_ANIMAL.matcher(path).matches() || ANIMAL_STATUS.matcher(path).matches()));

        boolean donationStatsRead = read && DONATION_STATS.matcher(path).matches();
        boolean donationHistoryRead = read && DONATION_HISTORY.matcher(path).matches();
        boolean myDonationsRead = read && "/api/donatii/mele".equals(path);
        boolean donorUpdateWrite = post && "/api/noutati-donatori".equals(path);
        boolean donorUpdatesRead = read && "/api/noutati-donatori/mele".equals(path);

        boolean knownRoute = sessionRoute || logoutRoute
                || favoritesRead || favoriteWrite
                || profileRead || profileWrite
                || adoptionRead || adoptionWrite
                || notificationsRead || notificationReadPatch
                || shelterMeRead || shelterMeWrite
                || donationStatsRead
                || donationHistoryRead
                || donorUpdateWrite
                || donorUpdatesRead
                || myDonationsRead;

        if (!knownRoute) {
            reject(response, HttpServletResponse.SC_NOT_FOUND, "NOT_FOUND");
            return;
        }

        // 3. Verificarea sesiunii
        var session = sessions.verify(request);
        if (session == null) {
            if (sessionRoute) {
                replyUnauthenticatedSession(response);
                return;
            }
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "NO_SESSION");
            return;
        }

        // 4. Verificarea rolului
        boolean requiresAdopterRole = favoriteWrite || profileRead || profileWrite
                || adoptionRead || adoptionWrite || donorUpdatesRead || myDonationsRead;
        if (requiresAdopterRole && !"adopter".equals(session.account().role())) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN");
            return;
        }

        boolean requiresShelterRole = shelterMeRead
                || shelterMeWrite
                || donationStatsRead
                || donationHistoryRead
                || donorUpdateWrite;
        if (requiresShelterRole && !"shelter".equals(session.account().role())) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN");
            return;
        }

        // 5. Verificarea token-ului CSRF (pentru operatiile care modifica starea)
        boolean requiresCsrf = logoutRoute || favoriteWrite || profileWrite
                || adoptionWrite || notificationReadPatch || shelterMeWrite || donorUpdateWrite;
        if (requiresCsrf && !session.matchesCsrfToken(request.getHeader(AccountSessionService.CSRF_HEADER))) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "INVALID_CSRF_TOKEN");
            return;
        }

        request.setAttribute(AccountSessionService.VERIFIED_SESSION_ATTRIBUTE, session);
        chain.doFilter(request, response);
    }

    private static void reject(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }

    private static void replyUnauthenticatedSession(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.getWriter().write("{\"authenticated\":false,\"user\":null}");
    }
}