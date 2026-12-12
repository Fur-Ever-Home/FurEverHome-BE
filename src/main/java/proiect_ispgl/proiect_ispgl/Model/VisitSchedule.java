package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "program_vizite_centru", uniqueConstraints =
        @UniqueConstraint(name = "program_vizite_centru_id_centru_key", columnNames = "id_centru"))
public class VisitSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_program")
    private Integer id;

    @Column(name = "id_centru", nullable = false)
    private Integer centerId;

    @Column(name = "ora_deschidere", secondPrecision = 6, nullable = false)
    private LocalTime opens;

    @Column(name = "ora_inchidere", secondPrecision = 6, nullable = false)
    private LocalTime closes;

    @Column(name = "durata_vizita_min", nullable = false)
    private int duration;

    @Column(name = "limita_vizite_zi", nullable = false)
    private int limit;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "zile_lucratoare", columnDefinition = "jsonb", nullable = false)
    private List<Integer> weekdays;
}
