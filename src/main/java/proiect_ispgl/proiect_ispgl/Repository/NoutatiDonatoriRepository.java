package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import proiect_ispgl.proiect_ispgl.Model.NoutateDonator;
import java.util.Optional;
import java.util.List;

public interface NoutatiDonatoriRepository
        extends JpaRepository<NoutateDonator, Integer> {

    List<NoutateDonator>
    findByIdAnimalOrderByDataActualizareDescIdNoutateDesc(Long idAnimal);

    List<NoutateDonator>
    findByIdCentruOrderByDataActualizareDescIdNoutateDesc(Integer idCentru);

    Optional<NoutateDonator> findByIdCentruAndIdAnimal(
            Integer idCentru,
            Long idAnimal
    );
    @Query("""
            SELECT n
            FROM NoutateDonator n
            WHERE n.idAnimal IN (
                SELECT DISTINCT d.idAnimal
                FROM DonatieBani d
                WHERE d.idUtilizator = :idUtilizator
                  AND d.idAnimal IS NOT NULL
                  AND d.statusPlata = 'FINALIZATA'
                  AND d.suma > 0
            )
            ORDER BY n.dataActualizare DESC, n.idNoutate DESC
            """)
    List<NoutateDonator> findNoutatiPentruDonator(
            @Param("idUtilizator") Integer idUtilizator);
}