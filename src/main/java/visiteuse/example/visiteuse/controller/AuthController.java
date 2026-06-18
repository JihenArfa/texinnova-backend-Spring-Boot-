package visiteuse.example.visiteuse.controller;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import visiteuse.example.visiteuse.repository.UserRepository;
import java.util.Collections;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import visiteuse.example.visiteuse.dto.LoginRequest;
import visiteuse.example.visiteuse.dto.RegisterRequest;
import visiteuse.example.visiteuse.model.User;
import visiteuse.example.visiteuse.service.AuthService;
import visiteuse.example.visiteuse.security.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import visiteuse.example.visiteuse.repository.UserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final BCryptPasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository ;
    // REMPLACE le constructeur actuel par :
    public AuthController(AuthService authService, BCryptPasswordEncoder encoder,
                          JwtUtil jwtUtil, UserRepository userRepository) {
        this.authService = authService;
        this.encoder = encoder;
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }
    @PostMapping("/google")
    public ResponseEntity<?> loginWithGoogle(@RequestBody Map<String, String> body) {
        String idToken = body.get("idToken");
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), new GsonFactory()
            )
                    .setAudience(Collections.singletonList(
                            "565228945294-vl0tn9e1n74103o13j01fhn9b6l81sdk.apps.googleusercontent.com"
                    ))
                    .build();

            GoogleIdToken googleIdToken = verifier.verify(idToken);
            if (googleIdToken == null) {
                return ResponseEntity.status(401).body("Token Google invalide");
            }

            GoogleIdToken.Payload payload = googleIdToken.getPayload();
            String email = payload.getEmail();

            // ✅ VÉRIFICATION — l'email doit exister dans la base
            User user = userRepository.findByEmail(email);
            if (user == null) {
                return ResponseEntity.status(403).body(
                        "Compte non trouvé. Contactez l'administrateur."
                );
            }

            // ✅ Vérifie que le compte est actif
            if (user.isDeleted()) {
                return ResponseEntity.status(403).body(
                        "Votre compte a été désactivé."
                );
            }

            // ✅ Met à jour googleUser si premier login Google
            if (!user.isGoogleUser()) {
                user.setGoogleUser(true);
                String picture = (String) payload.get("picture");
                if (picture != null) user.setPicture(picture);
                userRepository.save(user);
            }

            String jwt = jwtUtil.generateToken(user.getEmail(), user.getRole());
            return ResponseEntity.ok(Map.of("token", jwt));

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Erreur Google: " + e.getMessage());
        }
    }
    @PostMapping("/init-admin")
    public ResponseEntity<?> initAdmin(@Valid @RequestBody RegisterRequest request) {
        try {
            System.out.println("[AuthController] initAdmin: Vérification premier ADMIN...");
            if (authService.firstAdminExists()) {
                System.out.println("[AuthController] initAdmin: ADMIN existe déjà !");
                return ResponseEntity.badRequest().body("Premier ADMIN existe déjà !");
            }
            authService.createFirstAdmin(request);
            System.out.println("[AuthController] initAdmin: Premier ADMIN créé avec succès !");
            return ResponseEntity.ok("Premier ADMIN créé avec succès !");
        } catch (Exception e) {
            System.out.println("[AuthController] initAdmin ERREUR: " + e.getMessage());
            return ResponseEntity.status(500).body("Erreur serveur : " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            System.out.println("[AuthController] login: Tentative login pour " + request.getEmail());
            User user = authService.getUserByEmail(request.getEmail());
            if (user == null) {
                System.out.println("[AuthController] login: Utilisateur non trouvé");
                return ResponseEntity.status(401).body("Utilisateur non trouvé");
            }

            if (!encoder.matches(request.getPassword(), user.getPassword())) {
                System.out.println("[AuthController] login: Mot de passe incorrect");
                return ResponseEntity.status(401).body("Mot de passe incorrect");
            }

            String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
            System.out.println("[AuthController] login: Login réussi, token généré : " + token);
            return ResponseEntity.ok(token);

        } catch (Exception e) {
            System.out.println("[AuthController] login ERREUR: " + e.getMessage());
            return ResponseEntity.status(500).body("Erreur serveur : " + e.getMessage());
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            System.out.println("[AuthController] register: Tentative d'enregistrement " + request.getEmail());
            authService.register(request, request.getRole());
            System.out.println("[AuthController] register: Utilisateur créé avec succès");
            return ResponseEntity.ok("Utilisateur créé avec succès !");
        } catch (Exception e) {
            System.out.println("[AuthController] register ERREUR: " + e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 🔹 Gestion des utilisateurs
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(HttpServletRequest request) {
        System.out.println("[AuthController] getAllUsers: Récupération de tous les utilisateurs actifs");
        List<User> users = authService.getAllUsers();
        System.out.println("[AuthController] getAllUsers: " + users.size() + " utilisateurs trouvés");
        return ResponseEntity.ok(users);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable String id) {
        System.out.println("[AuthController] deleteUser: Suppression soft de l'utilisateur " + id);
        authService.softDeleteUser(id);
        return ResponseEntity.ok("Utilisateur supprimé (soft delete)");
    }

    @GetMapping("/users/deleted")
    public ResponseEntity<?> getDeletedUsers() {
        System.out.println("[AuthController] getDeletedUsers: Récupération utilisateurs supprimés");
        return ResponseEntity.ok(authService.getDeletedUsers());
    }

    @PostMapping("/users/restore/{id}")
    public ResponseEntity<?> restoreUser(@PathVariable String id) {
        System.out.println("[AuthController] restoreUser: Restauration utilisateur " + id);
        authService.restoreUser(id);
        return ResponseEntity.ok("Utilisateur restauré depuis archive");
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            System.out.println("[AuthController] Requête forgot-password reçue pour : " + email);
            if (email == null || email.isEmpty()) {
                System.out.println("[AuthController] Email manquant !");
                return ResponseEntity.badRequest().body("Email requis");
            }
            authService.forgotPassword(email);
            return ResponseEntity.ok("Code de réinitialisation envoyé par email");
        } catch (Exception e) {
            System.out.println("[AuthController] ERREUR forgot-password : " + e.getMessage());
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }


    // 🔹 Réinitialisation du mot de passe
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            String code = request.get("code");
            String newPassword = request.get("newPassword");
            System.out.println("[AuthController] resetPassword: Réinitialisation pour " + email);

            if (email == null || code == null || newPassword == null) {
                System.out.println("[AuthController] resetPassword: Données manquantes");
                return ResponseEntity.badRequest().body("Email, code et nouveau mot de passe requis");
            }

            authService.resetPassword(email, code, newPassword);
            System.out.println("[AuthController] resetPassword: Mot de passe réinitialisé avec succès");
            return ResponseEntity.ok("Mot de passe réinitialisé avec succès");
        } catch (Exception e) {
            System.out.println("[AuthController] resetPassword ERREUR: " + e.getMessage());
            return ResponseEntity.status(400).body(e.getMessage());
        }
    }

}
