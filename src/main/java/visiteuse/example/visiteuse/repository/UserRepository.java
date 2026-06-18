package visiteuse.example.visiteuse.repository;

import visiteuse.example.visiteuse.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface UserRepository extends MongoRepository<User, String> {

    User findByEmail(String email);

    // Retourne une liste d'utilisateurs pour éviter l'erreur "non unique result"
    List<User> findByRole(String role);
    List<User> findAllByDeletedFalse(); // utilisateurs actifs
    List<User> findAllByDeletedTrue();
    boolean existsByEmail(String email);// Utilisateurs supprimés (archives)
}
