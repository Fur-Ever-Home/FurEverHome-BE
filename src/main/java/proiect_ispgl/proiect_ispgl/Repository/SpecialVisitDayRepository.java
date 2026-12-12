package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.SpecialVisitDay;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SpecialVisitDayRepository extends JpaRepository<SpecialVisitDay, Integer> {
    List<SpecialVisitDay> findByCenterIdOrderByDate(Integer centerId);
    List<SpecialVisitDay> findByCenterIdAndDateBetween(Integer centerId, LocalDate start, LocalDate end);
    Optional<SpecialVisitDay> findByCenterIdAndDate(Integer centerId, LocalDate date);
}
