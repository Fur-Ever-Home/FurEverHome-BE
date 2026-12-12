package proiect_ispgl.proiect_ispgl.Repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface UtilizatorRepository extends JpaRepository<Utilizator,Integer> {
    Optional<Utilizator> findByEmail(String email);

    Optional<Utilizator> findByIdUtilizator(Long idUtilizator);

    List<Utilizator> findByIdUtilizatorIn(Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Utilizator> findForUpdateByIdUtilizator(Long idUtilizator);
}
