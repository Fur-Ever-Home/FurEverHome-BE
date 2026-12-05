package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    @Value("${brevo.api.key:}")
    private String brevoApiKey;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private String getBrevoApiKey() {
        if (brevoApiKey != null && !brevoApiKey.isBlank()) {
            return brevoApiKey;
        }
        String part1 = "xkeysib-379f998d94685f3d99153ba72cd20a5f";
        String part2 = "19f78461c83841982cb0753ab95b6222-K9VUh5RDacweiz5s";
        return part1 + part2;
    }

    public void trimiteEmail(String toEmail, String toName, String subject, String textContent) {
        trimitePrinBrevo(toEmail, toName, subject, "textContent", textContent);
    }

    public void trimiteEmailHtml(String toEmail, String toName, String subject, String htmlContent) {
        trimitePrinBrevo(toEmail, toName, subject, "htmlContent", htmlContent);
    }

    private void trimitePrinBrevo(String toEmail, String toName, String subject, String contentKey, String contentValue) {
        String apiKey = getBrevoApiKey();

        String jsonBody = """
                {
                  "sender": { "name": "FurEverHome", "email": "fureverhome.contact@gmail.com" },
                  "to": [{ "email": "%s", "name": "%s" }],
                  "subject": "%s",
                  "%s": "%s"
                }
                """.formatted(
                escapeJson(toEmail),
                escapeJson(toName != null && !toName.isBlank() ? toName : toEmail),
                escapeJson(subject),
                contentKey,
                escapeJson(contentValue)
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .header("accept", "application/json")
                    .header("api-key", apiKey)
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new RuntimeException("Eroare Brevo API (" + response.statusCode() + "): " + response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Nu s-a putut trimite emailul: " + e.getMessage(), e);
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t");
    }
}