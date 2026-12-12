package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.LinkedHashMap;

@Entity
@Table(name = "cereri_adoptie")
public class CerereAdoptie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "utilizator_id", nullable = false)
    private Integer utilizatorId;

    @Column(name = "animal_id", nullable = false)
    private Integer animalId;

    @Column(name = "animal_nume", length = 120)
    private String animalNume;

    @Column(name = "animal_imagine", columnDefinition = "text")
    private String animalImagine;

    @Column(name = "adapost_nume", length = 180)
    private String adapostNume;

    @Column(name = "locatie_adapost", length = 320)
    private String locatieAdapost;

    @Column(name = "status", length = 30)
    private String status;

    @Column(name = "etapa")
    private Integer etapa;

    @Column(name = "data_trimitere", length = 100)
    private String dataTrimitere;

    @Column(name = "data_finalizare", length = 100)
    private String dataFinalizare;

    @Column(name = "data_vizita", length = 20)
    private String dataVizita;

    @Column(name = "ora_vizita", length = 20)
    private String oraVizita;

    @Column(name = "id_programare")
    private Integer programareId;

    @Column(name = "interval_preferat", length = 150)
    private String intervalPreferat;

    @Column(name = "mesaj_adapost", columnDefinition = "text")
    private String mesajAdapost;

    @Column(name = "observatii_status", columnDefinition = "text")
    private String observatiiStatus;

    @Column(name = "detalii_aplicant", columnDefinition = "text")
    private String detaliiAplicant;

    @Column(name = "nume_semnatura", length = 200)
    private String numeSemnatura;

    @Column(name = "semnatura_imagine", columnDefinition = "text")
    private String semnaturaImagine;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "conditii_acceptate", columnDefinition = "jsonb")
    private Object conditiiAcceptate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Generează getters și setters (sau folosește Lombok dacă îl ai în proiect)
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getUtilizatorId() { return utilizatorId; }
    public void setUtilizatorId(Integer utilizatorId) { this.utilizatorId = utilizatorId; }

    public Integer getAnimalId() { return animalId; }
    public void setAnimalId(Integer animalId) { this.animalId = animalId; }

    public String getAnimalNume() { return animalNume; }
    public void setAnimalNume(String animalNume) { this.animalNume = animalNume; }

    public String getAnimalImagine() { return animalImagine; }
    public void setAnimalImagine(String animalImagine) { this.animalImagine = animalImagine; }

    public String getAdapostNume() { return adapostNume; }
    public void setAdapostNume(String adapostNume) { this.adapostNume = adapostNume; }

    public String getLocatieAdapost() { return locatieAdapost; }
    public void setLocatieAdapost(String locatieAdapost) { this.locatieAdapost = locatieAdapost; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getEtapa() { return etapa; }
    public void setEtapa(Integer etapa) { this.etapa = etapa; }

    public String getDataTrimitere() { return dataTrimitere; }
    public void setDataTrimitere(String dataTrimitere) { this.dataTrimitere = dataTrimitere; }

    public String getDataFinalizare() { return dataFinalizare; }
    public void setDataFinalizare(String dataFinalizare) { this.dataFinalizare = dataFinalizare; }

    public String getDataVizita() { return dataVizita; }
    public void setDataVizita(String dataVizita) { this.dataVizita = dataVizita; }

    public String getOraVizita() { return oraVizita; }
    public void setOraVizita(String oraVizita) { this.oraVizita = oraVizita; }

    public Integer getProgramareId() { return programareId; }
    public void setProgramareId(Integer programareId) { this.programareId = programareId; }

    public String getIntervalPreferat() { return intervalPreferat; }
    public void setIntervalPreferat(String intervalPreferat) { this.intervalPreferat = intervalPreferat; }

    public String getMesajAdapost() { return mesajAdapost; }
    public void setMesajAdapost(String mesajAdapost) { this.mesajAdapost = mesajAdapost; }

    public String getObservatiiStatus() { return observatiiStatus; }
    public void setObservatiiStatus(String observatiiStatus) { this.observatiiStatus = observatiiStatus; }

    public String getDetaliiAplicant() { return detaliiAplicant; }
    public void setDetaliiAplicant(String detaliiAplicant) { this.detaliiAplicant = detaliiAplicant; }

    public String getNumeSemnatura() { return numeSemnatura; }
    public void setNumeSemnatura(String numeSemnatura) { this.numeSemnatura = numeSemnatura; }

    public String getSemnaturaImagine() { return semnaturaImagine; }
    public void setSemnaturaImagine(String semnaturaImagine) { this.semnaturaImagine = semnaturaImagine; }

    public Map<String, Object> getConditiiAcceptate() {
        if (!(conditiiAcceptate instanceof Map<?, ?> stored)) return Map.of();
        Map<String, Object> conditions = new LinkedHashMap<>();
        stored.forEach((key, value) -> {
            if (key instanceof String condition) conditions.put(condition, value);
        });
        return conditions;
    }
    public void setConditiiAcceptate(Map<String, Object> conditiiAcceptate) { this.conditiiAcceptate = conditiiAcceptate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
