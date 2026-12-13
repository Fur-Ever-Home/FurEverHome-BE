package proiect_ispgl.proiect_ispgl.Model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "noutati_donatori")
public class NoutateDonator {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_noutate")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer idNoutate;

    @Column(name = "id_centru")
    private Integer idCentru;

    @Column(name = "id_animal")
    private Long idAnimal;

    @Column(name = "mesaj", columnDefinition = "text")
    private String mesaj;

    @Column(name = "data_actualizare")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime dataActualizare = LocalDateTime.now();

    public Integer getIdNoutate() {
        return idNoutate;
    }

    public void setIdNoutate(Integer idNoutate) {
        this.idNoutate = idNoutate;
    }

    public Integer getIdCentru() {
        return idCentru;
    }

    public void setIdCentru(Integer idCentru) {
        this.idCentru = idCentru;
    }

    public Long getIdAnimal() {
        return idAnimal;
    }

    public void setIdAnimal(Long idAnimal) {
        this.idAnimal = idAnimal;
    }

    public String getMesaj() {
        return mesaj;
    }

    public void setMesaj(String mesaj) {
        this.mesaj = mesaj;
    }

    public LocalDateTime getDataActualizare() {
        return dataActualizare;
    }

    public void setDataActualizare(LocalDateTime dataActualizare) {
        this.dataActualizare = dataActualizare;
    }
}
