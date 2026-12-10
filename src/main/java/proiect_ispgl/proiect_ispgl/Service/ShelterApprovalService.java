package proiect_ispgl.proiect_ispgl.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import proiect_ispgl.proiect_ispgl.Repository.UserRegistrationRepository;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ShelterApprovalService {
    public static final String PATH = "/api/auth/shelter-approval";

    private static final Logger LOG = LoggerFactory.getLogger(ShelterApprovalService.class);
    private static final Pattern TOKEN = Pattern.compile("([1-9][0-9]{0,18})\\.([A-Za-z0-9_-]{43})");
    private static final String HMAC = "HmacSHA256";

    private final UserRegistrationRepository users;
    private final EmailService emailService;
    private final String recipient;
    private final String baseUrl;
    private final String signingKey;
    private final String frontendUrl;

    public ShelterApprovalService(UserRegistrationRepository users,
                                  EmailService emailService,
                                  @Value("${app.shelter-approval.recipient:fureverhome.contact@gmail.com}") String recipient,
                                  @Value("${app.shelter-approval.base-url:https://fureverhome-backend-9m61.onrender.com}") String baseUrl,
                                  @Value("${app.shelter-approval.signing-key:}") String signingKey,
                                  @Value("${app.password-reset.frontend-url:https://fur-ever-home-fe.vercel.app}") String frontendUrl) {
        this.users = users;
        this.emailService = emailService;
        this.recipient = recipient.strip();
        this.baseUrl = baseUrl.strip();
        this.signingKey = signingKey;
        this.frontendUrl = frontendUrl.strip();
    }

    public void notifyTeam(long id, String passwordHash, String shelterName, String cui, String email) {
        String link;
        try {
            if (recipient.isBlank() || signingKey.isBlank() || signingKey.length() < 32) {
                throw new IllegalArgumentException();
            }
            link = approvalLink(id, passwordHash);
        } catch (IllegalArgumentException exception) {
            LOG.warn("Shelter approval mail configuration is missing or invalid.");
            throw new NotificationUnavailable();
        }

        String htmlContent = """
                <div style="font-family: Arial, sans-serif; color: #3F2C20; line-height: 1.6; max-width: 580px; margin: 0 auto; padding: 24px; background-color: #FFFDF8; border: 1px solid #DFCEB8; border-radius: 16px;">
                    <h2 style="margin-top: 0; color: #3F2C20;">Solicitare nouă de colaborare (Centru) 🐾</h2>
                    <p>Un centru nou și-a creat cont pe <strong>FurEverHome</strong> și așteaptă verificarea și aprobarea echipei:</p>
                    <div style="background-color: #F6EFE6; padding: 14px 18px; border-radius: 12px; margin: 18px 0;">
                        <p style="margin: 4px 0;"><strong>Nume centru:</strong> %s</p>
                        <p style="margin: 4px 0;"><strong>CUI / CIF:</strong> %s</p>
                        <p style="margin: 4px 0;"><strong>E-mail:</strong> %s</p>
                    </div>
                    <p>Până la aprobare, centrul <strong>nu se poate autentifica</strong> pe platformă. Dacă datele sunt valide, apasă butonul de mai jos pentru a activa contul:</p>
                    <div style="text-align: center; margin: 28px 0;">
                        <a href="%s" style="background-color: #3F2C20; color: #ffffff; padding: 14px 28px; text-decoration: none; border-radius: 999px; font-weight: bold; font-size: 15px; display: inline-block;">
                            Aprobă centrul
                        </a>
                    </div>
                    <p style="font-size: 12px; color: #7a6b5f; margin-bottom: 0;">
                        Dacă butonul nu funcționează, copiază acest link în browser:<br>
                        <a href="%s" style="color: #b57c46; word-break: break-all;">%s</a>
                    </p>
                </div>
                """.formatted(
                escapeHtml(shelterName),
                escapeHtml(cui),
                escapeHtml(email),
                link,
                link,
                link
        );

        try {
            emailService.trimiteEmailHtml(
                    recipient,
                    "Echipa FurEverHome",
                    "Cerere aprobare centru: " + shelterName + " 🐾",
                    htmlContent
            );
        } catch (Exception exception) {
            LOG.warn("Shelter approval email could not be sent: {}", exception.getMessage());
            throw new NotificationUnavailable();
        }
    }

    public boolean canApprove(String token) {
        return matchingAccount(token).isPresent();
    }

    public boolean approve(String token) {
        return matchingAccount(token)
                .map(account -> {
                    boolean activated = users.activatePendingShelter(account.id(), account.passwordHash());
                    if (activated) {
                        sendApprovedConfirmationToShelter(account.id());
                    }
                    return activated;
                })
                .orElse(false);
    }

    private void sendApprovedConfirmationToShelter(long id) {
        users.findShelterContactById(id).ifPresent(shelter -> {
            String loginUrl = frontendUrl.replaceAll("/+$", "") + "/login";
            String html = """
                    <div style="font-family: Arial, sans-serif; color: #3F2C20; line-height: 1.6; max-width: 580px; margin: 0 auto; padding: 24px; background-color: #FFFDF8; border: 1px solid #DFCEB8; border-radius: 16px;">
                        <h2 style="margin-top: 0; color: #3F2C20;">Contul centrului a fost aprobat! 🎉</h2>
                        <p>Bună, <strong>%s</strong>,</p>
                        <p>Solicitarea voastră de colaborare cu <strong>FurEverHome</strong> a fost verificată și aprobată.</p>
                        <p>Acum vă puteți autentifica în cont pentru a adăuga animale și a gestiona cererile de adopție:</p>
                        <div style="text-align: center; margin: 28px 0;">
                            <a href="%s" style="background-color: #b57c46; color: #ffffff; padding: 13px 28px; text-decoration: none; border-radius: 999px; font-weight: bold; display: inline-block;">
                                Autentifică-te în cont
                            </a>
                        </div>
                        <p>Cu drag,<br><strong>Echipa FurEverHome</strong></p>
                    </div>
                    """.formatted(escapeHtml(shelter.shelterName()), loginUrl);
            try {
                emailService.trimiteEmailHtml(
                        shelter.email(),
                        shelter.shelterName(),
                        "Contul tău FurEverHome a fost aprobat! 🐾",
                        html
                );
            } catch (Exception e) {
                LOG.warn("Nu s-a putut trimite emailul de confirmare către centru: {}", e.getMessage());
            }
        });
    }

    private Optional<PendingAccount> matchingAccount(String token) {
        if (token == null || signingKey.isBlank() || signingKey.length() < 32) return Optional.empty();
        var matcher = TOKEN.matcher(token);
        if (!matcher.matches()) return Optional.empty();

        long id;
        try {
            id = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
        byte[] signature = matcher.group(2).getBytes(StandardCharsets.US_ASCII);
        return users.findPendingShelterPasswordHash(id)
                .filter(hash -> MessageDigest.isEqual(signature, sign(id, hash).getBytes(StandardCharsets.US_ASCII)))
                .map(hash -> new PendingAccount(id, hash));
    }

    private String approvalLink(long id, String passwordHash) {
        URI url = URI.create(baseUrl);
        String host = url.getHost();
        boolean loopback = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
        boolean allowedScheme = "https".equalsIgnoreCase(url.getScheme())
                || (loopback && "http".equalsIgnoreCase(url.getScheme()));
        if (host == null || !allowedScheme || url.getRawUserInfo() != null
                || url.getRawQuery() != null || url.getRawFragment() != null) {
            throw new IllegalArgumentException();
        }
        return baseUrl.replaceAll("/+$", "") + PATH + "?token=" + id + "." + sign(id, passwordHash);
    }

    private String sign(long id, String passwordHash) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(signingKey.getBytes(StandardCharsets.UTF_8), HMAC));
            byte[] message = ("shelter-approval:" + id + ":" + passwordHash).getBytes(StandardCharsets.UTF_8);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(message));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not sign a shelter approval link.", exception);
        }
    }

    private static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private record PendingAccount(long id, String passwordHash) {}

    static class NotificationUnavailable extends RuntimeException {}
}