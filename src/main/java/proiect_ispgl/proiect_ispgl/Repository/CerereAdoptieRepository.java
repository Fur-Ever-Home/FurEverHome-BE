package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.CerereAdoptie;

import java.util.List;
import java.util.Optional;
public interface CerereAdoptieRepository extends JpaRepository<CerereAdoptie,Integer> {
    List<CerereAdoptie> findByUtilizatorIdOrderByCreatedAtDesc(Integer utilizatorId);
    Optional<CerereAdoptie> findByIdAndUtilizatorId(Integer id, Integer utilizatorId);
}
