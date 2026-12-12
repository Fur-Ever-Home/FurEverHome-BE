package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(name = "programari")
public class VisitBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_programare")
    private Integer id;

    @Column(name = "id_utilizator")
    private Integer userId;

    @Column(name = "id_animal")
    private Integer animalId;

    @Column(name = "id_centru")
    private Integer centerId;

    @Column(name = "tip_actiune", length = 50, nullable = false)
    private String action;

    @Column(name = "data_programare", nullable = false)
    private LocalDate date;

    @Column(name = "ora_programare", secondPrecision = 6, nullable = false)
    private LocalTime time;

    @Column(name = "status", length = 30)
    private String status;

    @Column(name = "durata_vizita_min")
    private Integer duration;
}
