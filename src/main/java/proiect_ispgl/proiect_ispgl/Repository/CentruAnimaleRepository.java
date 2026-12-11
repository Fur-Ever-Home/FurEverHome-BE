package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;

import java.util.Optional;

public interface CentruAnimaleRepository extends JpaRepository<CentruAnimale, Integer> {
    Optional<CentruAnimale> findByIdUtilizator(Integer idUtilizator);
}