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
@Table(name = "notificari_animale")
public class NotificareAnimal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "id_animal", nullable = false)
    private Long animalId;

    @Column(name = "tip", nullable = false)
    private String tip;

    @Column(name = "mesaj", nullable = false)
    private String mesaj;

    @Column(name = "citita", nullable = false)
    private boolean citita = false;

    @Column(name = "data_creare", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
