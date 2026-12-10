package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;

import java.util.Optional;

public interface UtilizatorRepository extends JpaRepository<Utilizator,Integer> {
    Optional<Utilizator> findByEmail(String email);
}
