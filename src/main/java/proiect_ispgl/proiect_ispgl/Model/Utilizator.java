package proiect_ispgl.proiect_ispgl.Model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "utilizatori")
public class Utilizator {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_utilizator")
    private Long idUtilizator;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "parola_hash", length = 255)
    private String parolaHash;

    @Column(name = "nume", length = 100)
    private String nume;

    @Column(name = "prenume", length = 100)
    private String prenume;

    @Column(name = "cod_tara", length = 5)
    private String codTara;

    @Column(name = "telefon", length = 20)
    private String telefon;

    @Column(name = "tip_utilizator", length = 20)
    private String tipUtilizator;

    @Column(name = "data_creare")
    private LocalDateTime dataCreare;

    @Column(name = "nume_centru", length = 150)
    private String numeCentru;

    @Column(name = "cui_cif", length = 30)
    private String cuiCif;

    @Column(name = "status_cont", length = 20)
    private String statusCont;
}
