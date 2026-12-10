package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.NotificareAnimal;

import java.util.List;

public interface NotificareAnimalRepository extends JpaRepository<NotificareAnimal, Long> {
    List<NotificareAnimal> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndCititaFalse(Long userId);
}
