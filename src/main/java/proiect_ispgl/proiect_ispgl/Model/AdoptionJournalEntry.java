package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "jurnal_adoptii")
public class AdoptionJournalEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_adoptie")
    private Integer id;

    @Column(name = "id_animal")
    private Integer animalId;

    @Column(name = "id_utilizator")
    private Integer adopterId;

    @Column(name = "id_centru")
    private Integer centerId;

    @Column(name = "data_finalizare_adoptie", secondPrecision = 6)
    private LocalDateTime completedAt;

    protected AdoptionJournalEntry() {}

    public AdoptionJournalEntry(int animalId, int adopterId, int centerId, LocalDateTime completedAt) {
        this.animalId = animalId;
        this.adopterId = adopterId;
        this.centerId = centerId;
        this.completedAt = completedAt;
    }
}
