package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificari")
public class Notificare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificare")
    private Integer idNotificare;

    @Column(name = "id_utilizator", nullable = false)
    private Integer idUtilizator;

    @Column(name = "titlu", length = 150, nullable = false)
    private String titlu;

    @Column(name = "mesaj", columnDefinition = "text", nullable = false)
    private String mesaj;

    @Column(name = "canal", length = 20)
    private String canal = "in_app";

    @Column(name = "status_citire", nullable = false)
    private Boolean statusCitire = false;

    @Column(name = "data_trimitere", nullable = false)
    private LocalDateTime dataTrimitere = LocalDateTime.now();

    public Notificare() {
    }

    public Integer getIdNotificare() {
        return idNotificare;
    }

    public void setIdNotificare(Integer idNotificare) {
        this.idNotificare = idNotificare;
    }

    public Integer getIdUtilizator() {
        return idUtilizator;
    }

    public void setIdUtilizator(Integer idUtilizator) {
        this.idUtilizator = idUtilizator;
    }

    public String getTitlu() {
        return titlu;
    }

    public void setTitlu(String titlu) {
        this.titlu = titlu;
    }

    public String getMesaj() {
        return mesaj;
    }

    public void setMesaj(String mesaj) {
        this.mesaj = mesaj;
    }

    public String getCanal() {
        return canal;
    }

    public void setCanal(String canal) {
        this.canal = canal;
    }

    public Boolean getStatusCitire() {
        return statusCitire;
    }

    public void setStatusCitire(Boolean statusCitire) {
        this.statusCitire = statusCitire;
    }

    public LocalDateTime getDataTrimitere() {
        return dataTrimitere;
    }

    public void setDataTrimitere(LocalDateTime dataTrimitere) {
        this.dataTrimitere = dataTrimitere;
    }
}