package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import proiect_ispgl.proiect_ispgl.dto.AdopterProfileDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "profil_adoptator")
public class ProfilAdoptator {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "utilizator_id")
    private Integer utilizatorId;

    @Column(name = "prefix_tara", length = 10)
    private String prefixTara;

    @Column(name = "oras", length = 100)
    private String oras;

    @Column(name = "judet", length = 100)
    private String judet;

    @Column(name = "adresa", length = 320)
    private String adresa;

    @Column(name = "max_pickup_km", precision = 10, scale = 2)
    private BigDecimal maxPickupKm;

    @Column(name = "tip_locuinta", length = 50)
    private String tipLocuinta;

    @Column(name = "suprafata_locuinta", precision = 10, scale = 4)
    private BigDecimal suprafataLocuinta;

    @Column(name = "are_curte", length = 10)
    private String areCurte;

    @Column(name = "suprafata_curte", precision = 10, scale = 4)
    private BigDecimal suprafataCurte;

    @Column(name = "proprietar_acord")
    private String proprietarAcord;

    @Column(name = "program_zilnic")
    private String programZilnic;

    @Column(name = "experienta_animale", columnDefinition = "text")
    private String experientaAnimale;

    @Column(name = "detalii_experienta", columnDefinition = "text")
    private String detaliiExperienta;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "specii_dorite", columnDefinition = "jsonb")
    private List<String> speciiDorite;

    @Column(name = "auto_completare")
    private String autoCompletare;

    @Column(name = "sincronizare_automata", length = 10)
    private String sincronizareAutomata;

    @Column(name = "are_alte_animale")
    private String areAlteAnimale;

    @Column(name = "primul_din_specie")
    private String primulDinSpecie;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "descrieri_animale", columnDefinition = "jsonb")
    private Object descrieriAnimale;

    @Column(name = "animale_sterilizate")
    private String animaleSterilizate;

    @Column(name = "ore_singur_zi", length = 20)
    private String oreSingurZi;

    @Column(name = "zile_singur_saptamana")
    private String zileSingurSaptamana;

    @Column(name = "unde_sta_singur")
    private String undeStaSingur;

    @Column(name = "acces_exterior")
    private String accesExterior;

    @Column(name = "unde_doarme")
    private String undeDoarme;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "animale_actuale", columnDefinition = "jsonb")
    private List<AdopterProfileDTO.CurrentPetDTO> animaleActuale;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "grupa_varsta", length = 30)
    private String grupaVarsta;

    @Column(name = "regim_locuinta", length = 50)
    private String regimLocuinta;

    @Column(name = "are_etaje", length = 10)
    private String areEtaje;

    @Column(name = "curte_imprejmuita")
    private String curteImprejmuita;

    @Column(name = "inaltime_gard", length = 30)
    private String inaltimeGard;

    @Column(name = "are_lift", length = 10)
    private String areLift;

    @Column(name = "balcon_securizat")
    private String balconSecurizat;

    @Column(name = "situatie_profesionala")
    private String situatieProfesionala;

    @Column(name = "ocupatie_domeniu")
    private String ocupatieDomeniu;

    @Column(name = "nr_persoane_locuinta")
    private String nrPersoaneLocuinta;

    @Column(name = "nr_copii_locuinta")
    private String nrCopiiLocuinta;

    @Column(name = "copii_in_vizita", length = 10)
    private String copiiInVizita;

    @Column(name = "varste_copii", length = 200)
    private String varsteCopii;

    @Column(name = "acord_membri_familie")
    private String acordMembriFamilie;

    @Column(name = "poate_prelua_personal")
    private String poatePreluaPersonal;

    @Column(name = "persoana_preluare")
    private String persoanaPrelua;

    @Column(name = "schimbare_program")
    private String schimbareProgram;

    @Column(name = "detalii_schimbare_program", columnDefinition = "text")
    private String detaliiSchimbareProgram;

    @Column(name = "mutare_in_curand")
    private String mutareInCurand;

    @Column(name = "detalii_mutare", columnDefinition = "text")
    private String detaliiMutare;

    @Column(name = "ingrijire_vacante", columnDefinition = "text")
    private String ingrijireVacante;

    @Column(name = "plan_ingrijire_adoptie", columnDefinition = "text")
    private String planIngrijireAdoptie;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "acord_monitorizare", columnDefinition = "jsonb")
    // Older rows use PostgreSQL's empty JSON array default.
    private Object acordMonitorizare;
}
