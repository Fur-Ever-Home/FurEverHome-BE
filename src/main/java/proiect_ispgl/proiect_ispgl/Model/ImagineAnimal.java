package proiect_ispgl.proiect_ispgl.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "imagini_animale")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImagineAnimal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_imagine")
    private Long id;

    @Column(name = "id_animal")
    private Long animalId;

    @Column(name = "url_imagine", nullable = false)
    private String imageUrl;

    @Column(name = "este_principala")
    private Boolean isMain;

    @Column(name = "ordine", nullable = false)
    private short position;

    @Column(name = "continut_imagine", columnDefinition = "bytea")
    private byte[] content;

    @Column(name = "tip_continut", length = 20)
    private String contentType;

}
