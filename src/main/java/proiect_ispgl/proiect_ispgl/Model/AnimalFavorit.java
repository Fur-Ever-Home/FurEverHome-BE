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
@Table(
        name = "animale_favorite",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_utilizator", "id_animal"})
)
public class AnimalFavorit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_utilizator", nullable = false)
    private Long userId;

    @Column(name = "user_id", nullable = false)
    private Long legacyUserId;

    @Column(name = "id_animal", nullable = false)
    private Long animalId;

    @Column(name = "data_adaugare", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    @PreUpdate
    private void syncUserColumns() {
        if (this.userId == null && this.legacyUserId != null) {
            this.userId = this.legacyUserId;
        }
        if (this.userId != null) {
            this.legacyUserId = this.userId;
        }
    }
}