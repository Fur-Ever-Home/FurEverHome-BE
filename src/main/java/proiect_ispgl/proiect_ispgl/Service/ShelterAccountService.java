package proiect_ispgl.proiect_ispgl.Service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import proiect_ispgl.proiect_ispgl.Model.CentruAnimale;
import proiect_ispgl.proiect_ispgl.Model.Utilizator;
import proiect_ispgl.proiect_ispgl.Repository.CentruAnimaleRepository;
import proiect_ispgl.proiect_ispgl.Repository.UtilizatorRepository;

@Service
public class ShelterAccountService {
    private final CentruAnimaleRepository centers;
    private final UtilizatorRepository users;

    public ShelterAccountService(CentruAnimaleRepository centers, UtilizatorRepository users) {
        this.centers = centers;
        this.users = users;
    }

    public Utilizator lockUser(long userId) {
        return users.findForUpdateByIdUtilizator(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public CentruAnimale findOrInitializeCenter(Utilizator user) {
        int userId = user.getIdUtilizator().intValue();
        return centers.findByIdUtilizator(userId).orElseGet(() -> {
            var center = new CentruAnimale();
            center.setIdUtilizator(userId);
            center.setNumeCentru(user.getNumeCentru() == null ? "" : user.getNumeCentru());
            // A new center can save its photo or visiting hours before its address.
            center.setAdresa("");
            center.setEmail(user.getEmail());
            center.setCodTara(user.getCodTara() == null ? "+40" : user.getCodTara());
            center.setNrTelefon(user.getTelefon() == null ? "" : user.getTelefon());
            return center;
        });
    }
}
