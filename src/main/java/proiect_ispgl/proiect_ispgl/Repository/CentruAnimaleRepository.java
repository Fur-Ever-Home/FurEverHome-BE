package proiect_ispgl.proiect_ispgl.Repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;

import java.util.Optional;

public interface CentruAnimaleRepository extends JpaRepository<CentruAnimale, Integer> {
    Optional<CentruAnimale> findByIdUtilizator(Integer idUtilizator);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CentruAnimale> findForUpdateByIdCentru(Integer idCentru);
}
