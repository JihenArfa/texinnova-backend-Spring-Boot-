package visiteuse.example.visiteuse.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import visiteuse.example.visiteuse.model.SessionMachine;
import java.time.LocalDateTime;
import java.util.List;

public interface SessionMachineRepository
        extends MongoRepository<SessionMachine, String> {

    long countByArchivedTrue();
    long countByArchivedFalse();

    // ✅ Session active récente (moins de 24h)
    SessionMachine findTopByDateFinIsNullAndArchivedFalseAndDateDebutAfterOrderByDateDebutDesc(
            LocalDateTime after
    );

    // ✅ Vieilles sessions jamais arrêtées
    List<SessionMachine> findByDateFinIsNullAndArchivedFalseAndDateDebutBefore(
            LocalDateTime before
    );
}