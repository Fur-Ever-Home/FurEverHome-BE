package proiect_ispgl.proiect_ispgl.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import proiect_ispgl.proiect_ispgl.Service.ShelterApprovalService;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping(ShelterApprovalService.PATH)
public class ShelterApprovalController {
    private static final MediaType HTML = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    private final ShelterApprovalService approval;
    private final String frontendUrl;

    public ShelterApprovalController(ShelterApprovalService approval,
                                     @Value("${app.password-reset.frontend-url:https://fur-ever-home-fe.vercel.app}") String frontendUrl) {
        this.approval = approval;
        this.frontendUrl = frontendUrl.strip().replaceAll("/+$", "");
    }

    @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> confirmation(@RequestParam(name = "token", required = false) String token) {
        if (!approval.canApprove(token)) return unavailable();

        return page(HttpStatus.OK, "Aprobă contul centrului", """
                <p>Confirmă activarea contului de centru asociat acestui link. După aprobare, centrul se va putea autentifica pe platformă.</p>
                <form method="post" action="shelter-approval">
                  <input type="hidden" name="token" value="%s">
                  <button type="submit" class="btn">Aprobă centrul acum</button>
                </form>
                """.formatted(token));
    }

    @PostMapping(consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> approve(@RequestParam(name = "token", required = false) String token) {
        if (!approval.approve(token)) return unavailable();
        return page(HttpStatus.OK, "Centrul a fost aprobat ✅", """
                <p>Contul centrului este acum <strong>ACTIV</strong> și a primit un e-mail de confirmare.</p>
                <a href="%s" class="btn">Mergi la FurEverHome</a>
                """.formatted(frontendUrl));
    }

    private ResponseEntity<String> unavailable() {
        return page(HttpStatus.NOT_FOUND, "Link indisponibil",
                "<p>Linkul de aprobare este nevalid sau contul a fost deja aprobat.</p>");
    }

    private ResponseEntity<String> page(HttpStatus status, String title, String content) {
        return ResponseEntity.status(status)
                .contentType(HTML)
                .cacheControl(CacheControl.noStore())
                .header("Referrer-Policy", "no-referrer")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'")
                .body("""
                        <!doctype html>
                        <html lang="ro">
                        <head>
                          <meta charset="utf-8">
                          <meta name="viewport" content="width=device-width, initial-scale=1">
                          <title>%s · FurEverHome</title>
                          <style>
                            body { font-family: Arial, sans-serif; background: #EFECE4; color: #3F2C20; display: flex; align-items: center; justify-content: center; min-height: 100vh; margin: 0; padding: 16px; }
                            main { background: #FFFDF8; border: 1px solid #DFCEB8; border-radius: 20px; padding: 32px; max-width: 440px; width: 100%; text-align: center; box-shadow: 0 8px 24px rgba(63,44,32,0.08); }
                            h1 { font-family: Georgia, serif; font-size: 24px; margin: 0 0 12px; }
                            p { font-size: 15px; line-height: 1.5; color: #5c4e43; margin: 0 0 24px; }
                            .btn { display: inline-block; background: #3F2C20; color: #fff; border: none; border-radius: 999px; padding: 12px 28px; font-size: 15px; font-weight: bold; text-decoration: none; cursor: pointer; }
                            .btn:hover { background: #2b1d14; }
                          </style>
                        </head>
                        <body><main><h1>%s</h1>%s</main></body>
                        </html>
                        """.formatted(title, title, content));
    }
}