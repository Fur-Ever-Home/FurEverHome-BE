package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(name = "zile_speciale_centru", uniqueConstraints =
        @UniqueConstraint(name = "zile_speciale_centru_id_centru_data_vizita_key", columnNames = {"id_centru", "data_vizita"}))
public class SpecialVisitDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_zi_speciala")
    private Integer id;

    @Column(name = "id_centru", nullable = false)
    private Integer centerId;

    @Column(name = "data_vizita", nullable = false)
    private LocalDate date;

    @Column(name = "blocata", nullable = false)
    private boolean blocked;

    @Column(name = "ora_deschidere", secondPrecision = 6)
    private LocalTime opens;

    @Column(name = "ora_inchidere", secondPrecision = 6)
    private LocalTime closes;

    @Column(name = "durata_vizita_min")
    private Integer duration;

    @Column(name = "limita_vizite_zi")
    private Integer limit;
}
