
package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

@Repository
public class AdopterProfileRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public AdopterProfileRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> findByAdopterId(long adopterId) {
        return jdbc.query("""
                SELECT CAST(COALESCE(p.date_profil, jsonb_build_object(
                    'firstName', u.prenume, 'lastName', u.nume,
                    'phonePrefix', u.cod_tara, 'phone', u.telefon
                )) AS text) AS profil
                FROM utilizatori u
                LEFT JOIN profiluri_adoptatori p ON p.id_utilizator = u.id_utilizator
                WHERE u.id_utilizator = :id AND u.tip_utilizator = 'Adoptator' AND u.status_cont = 'ACTIV'
                """, Map.of("id", adopterId), (row, index) -> row.getString("profil")).stream().findFirst();
    }

    public boolean save(long adopterId, String profile) {
        return jdbc.update("""
                INSERT INTO profiluri_adoptatori (id_utilizator, date_profil)
                SELECT id_utilizator, CAST(:profile AS jsonb) FROM utilizatori
                WHERE id_utilizator = :id AND tip_utilizator = 'Adoptator' AND status_cont = 'ACTIV'
                ON CONFLICT (id_utilizator) DO UPDATE SET date_profil = EXCLUDED.date_profil
                """, Map.of("id", adopterId, "profile", profile)) == 1;
    }
}
