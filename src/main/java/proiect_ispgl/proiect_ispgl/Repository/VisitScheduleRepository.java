package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.VisitSchedule;

import java.util.Optional;

public interface VisitScheduleRepository extends JpaRepository<VisitSchedule, Integer> {
    Optional<VisitSchedule> findByCenterId(Integer centerId);
}
