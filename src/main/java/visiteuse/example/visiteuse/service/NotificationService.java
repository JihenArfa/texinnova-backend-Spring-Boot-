package visiteuse.example.visiteuse.service;

import com.google.firebase.messaging.*;
import visiteuse.example.visiteuse.model.FcmToken;
import visiteuse.example.visiteuse.model.NotificationHistory;
import visiteuse.example.visiteuse.repository.FcmTokenRepository;
import visiteuse.example.visiteuse.repository.NotificationHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class NotificationService {

    @Autowired
    private FcmTokenRepository fcmTokenRepository;

    @Autowired
    private NotificationHistoryRepository historyRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    // ── TOKEN ──
    public void sauvegarderToken(String token) {
        fcmTokenRepository.deleteAll();
        fcmTokenRepository.save(new FcmToken(token, ""));
    }

    private String getToken() {
        return fcmTokenRepository.findFirstByOrderByIdDesc()
                .map(FcmToken::getToken).orElse("");
    }

    // ── COUNT léger pour badge ──
    public long countTotal()  { return historyRepository.count(); }
    public long countUnread() { return historyRepository.countByReadFalse(); }

    // ── PAGE (5 notifs) ──
    public Page<NotificationHistory> getHistoryPaged(int page, int size) {
        return historyRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(page, size));
    }

    // ── DELETE / CLEAR / MARK READ ──
    public void deleteHistoryById(String id) {
        historyRepository.deleteById(id);
    }

    // ✅ Ultra rapide : une seule commande MongoDB
    public void clearHistory() {
        mongoTemplate.remove(new Query(), NotificationHistory.class);
    }

    // ✅ Ultra rapide : updateMany sans charger en mémoire
    public void markAllRead() {
        mongoTemplate.updateMulti(
                new Query(),
                new Update().set("read", true),
                NotificationHistory.class
        );
    }

    // ── SAVE HISTORY ──
    private void saveToHistory(String type, String title, String message,
                               String time, Map<String, String> data,
                               String imageBase64, String imageMimeType) {
        NotificationHistory entry =
                new NotificationHistory(type, title, message, time, data);
        if (imageBase64 != null && !imageBase64.isEmpty()) {
            entry.setImageBase64(imageBase64);
            entry.setImageMimeType(imageMimeType != null ? imageMimeType : "image/jpeg");
        }
        historyRepository.save(entry);
    }

    // ── DEFAUT ──
    public void envoyerNotificationDefaut(String typeDefaut, double confiance,
                                          String position, String imageBase64,
                                          String imageMimeType) {
        envoyerDefaut(typeDefaut, confiance, position, imageBase64, imageMimeType);
    }

    public void envoyerNotificationDefaut(String typeDefaut, double confiance,
                                          String position) {
        envoyerDefaut(typeDefaut, confiance, position, null, null);
    }

    private void envoyerDefaut(String typeDefaut, double confiance, String position,
                               String imageBase64, String imageMimeType) {
        try {
            String token = getToken();
            String heure = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
            String titre = "Défaut détecté: " + typeDefaut;
            String corps = "Position: " + position
                    + "\nConfiance: " + (int)(confiance * 100) + "%"
                    + "\nHeure: " + heure;

            Map<String, String> data = new HashMap<>();
            data.put("typeDefaut", typeDefaut);
            data.put("confiance",  String.valueOf(confiance));
            data.put("position",   position);
            data.put("heure",      heure);

            saveToHistory("DEFAUT", titre, corps, heure, data, imageBase64, imageMimeType);

            if (token.isEmpty()) return;

            FirebaseMessaging.getInstance().send(
                    Message.builder().setToken(token)
                            .setNotification(Notification.builder()
                                    .setTitle(titre).setBody(corps).build())
                            .putAllData(data).build());
        } catch (Exception e) {
            System.out.println("❌ Erreur: " + e.getMessage());
        }
    }

    // ── CAPTURE ──
    public void envoyerNotifCapture(String imageId, String sessionId,
                                    String capturedAt, String imageBase64,
                                    String imageMimeType, String source) {
        try {
            String token = getToken();
            String titre = "📸 Capture";
            String corps = "Image: " + imageId + "\nSession: " + sessionId;

            Map<String, String> data = new HashMap<>();
            data.put("imageId",    imageId);
            data.put("sessionId",  sessionId);
            data.put("capturedAt", capturedAt);
            data.put("source",     source);

            saveToHistory("CAPTURE", titre, corps, capturedAt, data, imageBase64, imageMimeType);

            if (token.isEmpty()) return;

            FirebaseMessaging.getInstance().send(
                    Message.builder().setToken(token)
                            .setNotification(Notification.builder()
                                    .setTitle(titre).setBody(corps).build())
                            .putAllData(data).build());
        } catch (Exception e) {
            System.out.println("❌ Erreur capture: " + e.getMessage());
        }
    }

    public void envoyerNotifCapture(String imageId, String sessionId, String capturedAt) {
        envoyerNotifCapture(imageId, sessionId, capturedAt, null, null, "CAMERA");
    }
}