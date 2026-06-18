package visiteuse.example.visiteuse.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import visiteuse.example.visiteuse.model.Defect;
import java.util.List;

public interface DefectRepository extends MongoRepository<Defect, String> {
    List<Defect> findBySessionId(String sessionId);
}