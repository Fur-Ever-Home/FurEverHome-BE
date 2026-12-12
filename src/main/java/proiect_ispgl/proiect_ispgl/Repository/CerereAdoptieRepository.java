package proiect_ispgl.proiect_ispgl.Repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;

import java.util.List;
import java.util.Optional;
public interface CerereAdoptieRepository extends JpaRepository<CerereAdoptie,Integer> {
    List<CerereAdoptie> findByUtilizatorIdOrderByCreatedAtDesc(Integer utilizatorId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CerereAdoptie> findForUpdateByIdAndUtilizatorId(Integer id, Integer utilizatorId);

    @Query("select a.centerId from CerereAdoptie r, Animal a where r.animalId = a.id and r.id = :id and r.utilizatorId = :userId")
    Integer findCenterIdForAdopterRequest(Integer id, Integer userId);

    @Query("select r from CerereAdoptie r, Animal a where r.animalId = a.id and a.centerId = :centerId order by r.createdAt desc, r.id desc")
    List<CerereAdoptie> findForCenter(Integer centerId);

    @Query("select r from CerereAdoptie r, Animal a where r.animalId = a.id and a.centerId = :centerId and r.id = :requestId")
    Optional<CerereAdoptie> findForCenterById(Integer centerId, Integer requestId);

    List<CerereAdoptie> findByAnimalId(Integer animalId);

    @Query("""
            select r from CerereAdoptie r, Animal a where r.animalId = a.id and a.centerId = :centerId
            and r.programareId is null and r.oraVizita is not null and r.dataVizita between :start and :end
            """)
    List<CerereAdoptie> findUnlinkedVisits(Integer centerId, String start, String end);
}
