package visiteuse.example.visiteuse.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/api/pi")
@CrossOrigin(origins = "*")
public class PiSessionController {

    // ─── Session active stockée en mémoire (pas en BD) ───
    private static final AtomicReference<String> activeSessionId = new AtomicReference<>(null);

    /**
     * L'app appelle cet endpoint quand elle ouvre une session.
     * Le Pi saura quelle session utiliser.
     */
    @PostMapping("/session-active/{sessionId}")
    public ResponseEntity<String> setActiveSession(@PathVariable String sessionId) {
        activeSessionId.set(sessionId);
        System.out.println("[PI] ✅ Session active définie : " + sessionId);
        return ResponseEntity.ok("Session active : " + sessionId);
    }

    /**
     * Le Pi appelle cet endpoint toutes les X secondes.
     * Retourne l'ID de session ou "null" si pas de session.
     */
    @GetMapping("/session-active")
    public ResponseEntity<String> getActiveSession() {
        String sid = activeSessionId.get();
        if (sid == null) {
            return ResponseEntity.ok("null");
        }
        return ResponseEntity.ok(sid);
    }

    /**
     * L'app appelle cet endpoint quand elle arrête la session.
     * Le Pi arrêtera de capturer.
     */
    @DeleteMapping("/session-active")
    public ResponseEntity<String> clearActiveSession() {
        String old = activeSessionId.getAndSet(null);
        System.out.println("[PI] 🔴 Session effacée : " + old);
        return ResponseEntity.ok("Session effacée");
    }
}