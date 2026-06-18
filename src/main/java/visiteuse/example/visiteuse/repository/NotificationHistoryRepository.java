package visiteuse.example.visiteuse.repository;

import visiteuse.example.visiteuse.model.NotificationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationHistoryRepository
        extends MongoRepository<NotificationHistory, String> {

    Page<NotificationHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByReadFalse();
}