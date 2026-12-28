package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.Colaborare;

import java.util.List;

public interface ColaborareRepository extends JpaRepository<Colaborare, Long> {
    List<Colaborare> findAllByActivTrueOrderByOrdineAscIdAsc();
    List<Colaborare> findAllByActivTrueAndShowInGuideTrueOrderByOrdineAscIdAsc();
}