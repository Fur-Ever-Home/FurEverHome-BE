package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.AnimalFavorit;

import java.util.List;
import java.util.Optional;

public interface AnimalFavoritRepository extends JpaRepository<AnimalFavorit, Long> {
    List<AnimalFavorit> findByUserId(Long userId);
    List<AnimalFavorit> findByAnimalId(Long animalId);
    Optional<AnimalFavorit> findByUserIdAndAnimalId(Long userId, Long animalId);
}
