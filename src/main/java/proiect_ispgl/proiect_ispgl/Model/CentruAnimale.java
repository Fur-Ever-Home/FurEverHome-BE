package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "centre_animale")
public class CentruAnimale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_centru")
    private Integer idCentru;

    @Column(name = "nume_centru", length = 255)
    private String numeCentru;

    @Column(name = "cod_tara", length = 5)
    private String codTara;

    @Column(name = "nr_telefon", length = 20)
    private String nrTelefon;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "adresa", length = 255)
    private String adresa;

    @Column(name = "program_lucru", length = 50)
    private String programLucru;

    @Column(name = "latitudine", precision = 9, scale = 6)
    private BigDecimal latitudine;

    @Column(name = "longitudine", precision = 9, scale = 6)
    private BigDecimal longitudine;

    @Column(name = "id_utilizator")
    private Integer idUtilizator;

    @Column(name = "url_poza_profil", columnDefinition = "text")
    private String urlPozaProfil;

    @Column(name = "descriere_ro", columnDefinition = "text")
    private String descriereRo;

    @Column(name = "descriere_en", columnDefinition = "text")
    private String descriereEn;

    @Column(name = "oras", length = 100)
    private String oras;

    @Column(name = "judet", length = 255)
    private String judet;

    @Column(name = "url_site_oficial", length = 255)
    private String urlSiteOficial;

    @Column(name = "nr_maxim_animale")
    private Integer nrMaximAnimale;

    @Column(name = "url_facebook", length = 255)
    private String urlFacebook;

    @Column(name = "url_instagram", length = 255)
    private String urlInstagram;

    @Column(name = "tip_organizatie", length = 30)
    private String tipOrganizatie;

    @Column(name = "persoana_contact", length = 150)
    private String persoanaContact;

    @Column(name = "titular_cont", length = 200)
    private String titularCont;

    @Column(name = "banca", length = 150)
    private String banca;

    @Column(name = "iban", length = 42)
    private String iban;

    @Column(name = "contributie_standard_ron", precision = 10, scale = 2)
    private BigDecimal contributieStandard;

    @Column(name = "accepta_donatii", nullable = false)
    private Boolean acceptaDonatii = false;

    public CentruAnimale(Integer idCentru, String numeCentru) {
        this.idCentru = idCentru;
        this.numeCentru = numeCentru;
    }
}
