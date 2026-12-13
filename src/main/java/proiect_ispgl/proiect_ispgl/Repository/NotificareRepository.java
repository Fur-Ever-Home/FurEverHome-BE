package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.Notificare;

import java.util.List;
import java.util.Optional;

public interface NotificareRepository extends JpaRepository<Notificare, Integer> {
    List<Notificare> findByIdUtilizatorOrderByDataTrimitereDescIdNotificareDesc(Integer idUtilizator);
    long countByIdUtilizatorAndStatusCitireFalse(Integer idUtilizator);
    Optional<Notificare> findByIdNotificareAndIdUtilizator(Integer idNotificare, Integer idUtilizator);
}