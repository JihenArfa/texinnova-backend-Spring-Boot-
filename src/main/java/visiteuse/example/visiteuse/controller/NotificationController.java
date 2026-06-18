package visiteuse.example.visiteuse.controller;

import visiteuse.example.visiteuse.model.NotificationHistory;
import visiteuse.example.visiteuse.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @PostMapping("/token")
    public ResponseEntity<?> sauvegarderToken(@RequestBody Map<String, String> body,
                                              HttpServletRequest request) {
        notificationService.sauvegarderToken(body.get("token"));
        return ResponseEntity.ok("Token sauvegardé");
    }

    @PostMapping("/test")
    public ResponseEntity<?> testerNotification() {
        notificationService.envoyerNotificationDefaut("TROU", 0.95, "Ligne 1");
        return ResponseEntity.ok("Notification envoyée");
    }

    // ✅ COUNT seulement — ultra léger pour le badge
    @GetMapping("/history/count")
    public ResponseEntity<Map<String, Long>> getCount() {
        Map<String, Long> result = new HashMap<>();
        result.put("total",  notificationService.countTotal());
        result.put("unread", notificationService.countUnread());
        return ResponseEntity.ok(result);
    }

    // ✅ PAGE — 5 notifs seulement
    @GetMapping("/history/paged")
    public ResponseEntity<Page<NotificationHistory>> getHistoryPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.ok(notificationService.getHistoryPaged(page, size));
    }

    @DeleteMapping("/history/{id}")
    public ResponseEntity<?> deleteOne(@PathVariable String id) {
        notificationService.deleteHistoryById(id);
        return ResponseEntity.ok("Supprimée");
    }

    // ✅ Ultra rapide MongoTemplate
    @DeleteMapping("/history")
    public ResponseEntity<?> clearHistory() {
        notificationService.clearHistory();
        return ResponseEntity.ok("Effacé");
    }

    // ✅ Ultra rapide updateMulti
    @PatchMapping("/history/read-all")
    public ResponseEntity<?> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.ok("Lu");
    }
}