package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "colaborari")
public class Colaborare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nume;

    @Column(name = "tip_entitate", nullable = false, length = 40)
    private String tipEntitate;

    @Column(name = "categorie_ghid", length = 40)
    private String categorieGhid;

    @Column(name = "descriere_scurta", nullable = false, length = 180)
    private String descriereScurta;

    @Column(name = "produse_recomandate", length = 220)
    private String produseRecomandate;

    @Column(name = "beneficiu_ghid", length = 220)
    private String beneficiuGhid;

    @Column(name = "logo_url", nullable = false, columnDefinition = "TEXT")
    private String logoUrl;

    @Column(name = "website_url", columnDefinition = "TEXT")
    private String websiteUrl;

    @Column(name = "show_in_guide", nullable = false)
    private boolean showInGuide = false;

    @Column(nullable = false)
    private Integer ordine = 0;

    @Column(nullable = false)
    private boolean activ = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getNume() { return nume; }
    public void setNume(String nume) { this.nume = nume; }
    public String getTipEntitate() { return tipEntitate; }
    public void setTipEntitate(String tipEntitate) { this.tipEntitate = tipEntitate; }
    public String getCategorieGhid() { return categorieGhid; }
    public void setCategorieGhid(String categorieGhid) { this.categorieGhid = categorieGhid; }
    public String getDescriereScurta() { return descriereScurta; }
    public void setDescriereScurta(String descriereScurta) { this.descriereScurta = descriereScurta; }
    public String getProduseRecomandate() { return produseRecomandate; }
    public void setProduseRecomandate(String produseRecomandate) { this.produseRecomandate = produseRecomandate; }
    public String getBeneficiuGhid() { return beneficiuGhid; }
    public void setBeneficiuGhid(String beneficiuGhid) { this.beneficiuGhid = beneficiuGhid; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getWebsiteUrl() { return websiteUrl; }
    public void setWebsiteUrl(String websiteUrl) { this.websiteUrl = websiteUrl; }
    public boolean isShowInGuide() { return showInGuide; }
    public void setShowInGuide(boolean showInGuide) { this.showInGuide = showInGuide; }
    public Integer getOrdine() { return ordine; }
    public void setOrdine(Integer ordine) { this.ordine = ordine; }
    public boolean isActiv() { return activ; }
    public void setActiv(boolean activ) { this.activ = activ; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}