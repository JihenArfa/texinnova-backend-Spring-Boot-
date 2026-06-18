package visiteuse.example.visiteuse.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import visiteuse.example.visiteuse.model.CapturedImage;
import java.util.List;

public interface CapturedImageRepository extends MongoRepository<CapturedImage, String> {

    // Images actives (non supprimées) en attente d'utilisation
    List<CapturedImage> findBySessionIdAndUsedFalseAndDeletedFalse(String sessionId);

    // Toutes les images actives d'une session (used ou non)
    List<CapturedImage> findBySessionIdAndDeletedFalse(String sessionId);

    // Images supprimées (soft delete) d'une session — pour afficher la corbeille
    List<CapturedImage> findBySessionIdAndDeletedTrue(String sessionId);

    // Toutes les images d'une session (actives + supprimées)
    List<CapturedImage> findBySessionId(String sessionId);
}