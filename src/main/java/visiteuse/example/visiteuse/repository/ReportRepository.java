package visiteuse.example.visiteuse.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import visiteuse.example.visiteuse.model.ReportDocument;

public interface ReportRepository extends MongoRepository<ReportDocument, String> {
}