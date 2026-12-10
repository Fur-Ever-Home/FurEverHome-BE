package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.ProfilAdoptator;

import java.util.Optional;

public interface ProfilAdoptatorRepository extends JpaRepository<ProfilAdoptator, Integer> {
    Optional<ProfilAdoptator> findByUtilizatorId(Integer utilizatorId);
}
