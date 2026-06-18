package visiteuse.example.visiteuse.repository;

import visiteuse.example.visiteuse.model.FcmToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface FcmTokenRepository extends MongoRepository<FcmToken, String> {
    Optional<FcmToken> findFirstByOrderByIdDesc();
}