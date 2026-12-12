package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import proiect_ispgl.proiect_ispgl.Model.VisitBooking;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface VisitBookingRepository extends JpaRepository<VisitBooking, Integer> {
    @Query("""
            select b from VisitBooking b where b.date between :start and :end
            and (b.centerId = :centerId or (b.centerId is null and exists (
                select a.id from Animal a where a.id = b.animalId and a.centerId = :centerId
            )))
            """)
    List<VisitBooking> findForCenterBetween(Integer centerId, LocalDate start, LocalDate end);

    List<VisitBooking> findByAnimalId(Integer animalId);
    interface VisitState {
        Integer getAnimalId();
        Integer getCenterId();
        String getAction();
        String getStatus();
    }

    List<VisitState> findByAnimalIdIn(Collection<Integer> animalIds);
}
