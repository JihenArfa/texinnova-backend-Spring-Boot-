package visiteuse.example.visiteuse.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import visiteuse.example.visiteuse.repository.UserRepository;
import visiteuse.example.visiteuse.dto.RegisterRequest;
import visiteuse.example.visiteuse.model.User;

import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;
    private final EmailService emailService; // injection du service email

    public AuthService(UserRepository userRepository, BCryptPasswordEncoder encoder, EmailService emailService) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.emailService = emailService;
    }

    // Vérifie si un admin existe
    public boolean firstAdminExists() {
        return !userRepository.findByRole("ADMIN").isEmpty();
    }

    // Création du premier admin
    public void createFirstAdmin(RegisterRequest request) {
        if (firstAdminExists()) throw new RuntimeException("Le premier ADMIN existe déjà !");
        if (!request.getPassword().equals(request.getConfirmPassword()))
            throw new RuntimeException("Mots de passe non identiques");
        if (userRepository.existsByEmail(request.getEmail()))
            throw new RuntimeException("Email déjà utilisé");

        User user = new User();
        user.setNom(request.getNom());
        user.setPrenom(request.getPrenom());
        user.setEmail(request.getEmail());
        user.setPassword(encoder.encode(request.getPassword()));
        user.setRole("ADMIN");
        user.setEnabled(true);
        user.setDeleted(false);

        userRepository.save(user);
    }

    // Enregistrement utilisateur classique
    public void register(RegisterRequest request, String role) {
        if (!request.getPassword().equals(request.getConfirmPassword()))
            throw new RuntimeException("Mots de passe non identiques");
        if (userRepository.existsByEmail(request.getEmail()))
            throw new RuntimeException("Email déjà utilisé");

        User user = new User();
        user.setNom(request.getNom());
        user.setPrenom(request.getPrenom());
        user.setEmail(request.getEmail());
        user.setPassword(encoder.encode(request.getPassword()));
        user.setRole(role != null ? role.toUpperCase() : "USER");
        user.setEnabled(true);
        user.setDeleted(false);

        userRepository.save(user);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<User> getAllUsers() {
        return userRepository.findAllByDeletedFalse();
    }

    public User getUserById(String id) {
        Optional<User> user = userRepository.findById(id);
        return user.filter(u -> !u.isDeleted()).orElse(null);
    }

    public void softDeleteUser(String id) {
        Optional<User> user = userRepository.findById(id);
        user.ifPresent(u -> {
            u.setDeleted(true);
            userRepository.save(u);
        });
    }

    public void softDeleteAllUsers() {
        List<User> users = userRepository.findAllByDeletedFalse();
        users.forEach(u -> u.setDeleted(true));
        userRepository.saveAll(users);
    }

    public List<User> getDeletedUsers() {
        return userRepository.findAllByDeletedTrue();
    }

    public void restoreUser(String id) {
        Optional<User> user = userRepository.findById(id);
        user.ifPresent(u -> {
            u.setDeleted(false);
            userRepository.save(u);
        });
    }

    // 🔹 Mot de passe oublié
    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email);
        if (user == null) throw new RuntimeException("Utilisateur non trouvé");

        String code = String.valueOf((int)(Math.random() * 900000) + 100000); // code 6 chiffres
        user.setResetPasswordCode(code);
        user.setResetPasswordExpire(System.currentTimeMillis() + 10 * 60 * 1000); // 10 min
        userRepository.save(user);

        emailService.sendCode(email, code); // envoi du code
    }

    // 🔹 Réinitialisation du mot de passe
    public void resetPassword(String email, String code, String newPassword) {
        User user = userRepository.findByEmail(email);
        if (user == null) throw new RuntimeException("Utilisateur non trouvé");
        if (!code.equals(user.getResetPasswordCode())) throw new RuntimeException("Code incorrect");
        if (System.currentTimeMillis() > user.getResetPasswordExpire()) throw new RuntimeException("Code expiré");

        user.setPassword(encoder.encode(newPassword));
        user.setResetPasswordCode(null);
        user.setResetPasswordExpire(0);
        userRepository.save(user);
    }
}
