package visiteuse.example.visiteuse.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import visiteuse.example.visiteuse.model.DefectRequest;
import visiteuse.example.visiteuse.model.DefectResponse;
import visiteuse.example.visiteuse.model.Defect;
import visiteuse.example.visiteuse.model.CapturedImage;
import visiteuse.example.visiteuse.model.SessionMachine;
import visiteuse.example.visiteuse.repository.DefectRepository;
import visiteuse.example.visiteuse.repository.SessionMachineRepository;
import visiteuse.example.visiteuse.repository.CapturedImageRepository;
import visiteuse.example.visiteuse.service.DefectService;
import visiteuse.example.visiteuse.service.NotificationService;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/defects")
@CrossOrigin
public class DefectController {

    @Autowired private DefectService            defectService;
    @Autowired private DefectRepository         defectRepository;
    @Autowired private SessionMachineRepository sessionRepository;
    @Autowired private CapturedImageRepository  imageRepository;
    @Autowired private NotificationService      notificationService;

    @PostMapping("/calculate")
    public ResponseEntity<?> calculate(@RequestBody DefectRequest request) {
        try {
            if (request.getLongueur() <= 0 || request.getLargeur() < 0)
                return ResponseEntity.badRequest().body("❌ Longueur doit être > 0");
            if (request.getSessionId() == null || request.getSessionId().isBlank())
                return ResponseEntity.badRequest().body("❌ SessionId obligatoire");
            if (request.getType() == null || request.getType().isBlank())
                return ResponseEntity.badRequest().body("❌ Type de défaut obligatoire");

            DefectResponse response = defectService.calculateAndSave(request);
            System.out.println("✅ /calculate — type: " + response.getType()
                    + " | demerit: " + response.getDemeritPoint() + " pts"
                    + " | " + response.getMessageQualite());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.out.println("❌ Erreur /calculate: " + e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllDefects() {
        try {
            return ResponseEntity.ok(defectService.getAllDefects());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<?> getDefectsBySession(@PathVariable String sessionId) {
        try {
            return ResponseEntity.ok(defectService.getDefectsBySession(sessionId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getDefectById(@PathVariable String id) {
        try {
            Defect defect = defectRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Défaut introuvable: " + id));
            return ResponseEntity.ok(defect);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDefect(@PathVariable String id) {
        try {
            if (!defectRepository.existsById(id))
                return ResponseEntity.badRequest().body("❌ Défaut introuvable: " + id);
            defectRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "✅ Défaut supprimé", "id", id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @DeleteMapping("/session/{sessionId}/all")
    public ResponseEntity<?> deleteAllDefectsBySession(@PathVariable String sessionId) {
        try {
            List<Defect> defects = defectService.getDefectsBySession(sessionId);
            int count = defects.size();
            defectRepository.deleteAll(defects);
            return ResponseEntity.ok(Map.of(
                    "message", "✅ " + count + " défaut(s) supprimé(s)",
                    "sessionId", sessionId,
                    "count", count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @GetMapping("/session/{sessionId}/score")
    public ResponseEntity<?> getScoreSession(
            @PathVariable String sessionId,
            @RequestParam double longueurRouleau,
            @RequestParam double largeurRouleau) {
        try {
            if (longueurRouleau <= 0 || largeurRouleau <= 0)
                return ResponseEntity.badRequest().body("❌ Longueur et largeur > 0");

            double score     = defectService.calculerScoreSession(sessionId, longueurRouleau, largeurRouleau);
            String verdict   = defectService.evaluerScoreSession(score);
            double surfaceM2 = longueurRouleau * largeurRouleau;
            List<Defect> defects = defectService.getDefectsBySession(sessionId);
            int totalPoints  = defects.stream().mapToInt(Defect::getDemeritPoint).sum();

            return ResponseEntity.ok(Map.of(
                    "sessionId",        sessionId,
                    "longueurRouleau",  longueurRouleau,
                    "largeurRouleau",   largeurRouleau,
                    "surfaceM2",        surfaceM2,
                    "totalDefauts",     defects.size(),
                    "totalPoints",      totalPoints,
                    "scorePour100m2",   Math.round(score * 100.0) / 100.0,
                    "verdict",          verdict,
                    "seuilAcceptation", "40 pts / 100 m² (ASTM D5430)"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    // ── /from-camera : Raspberry Pi ──────────────────────────────────────
    @PostMapping("/from-camera")
    public ResponseEntity<?> fromCamera(
            @RequestParam("sessionId") String sessionId,
            @RequestParam("type")      String type,
            @RequestParam("longueur")  double longueur,
            @RequestParam("largeur")   double largeur,
            @RequestParam("unite")     String unite,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        try {
            if (longueur <= 0)
                return ResponseEntity.badRequest().body("❌ Longueur et largeur doivent être > 0");

            SessionMachine session = sessionRepository.findById(sessionId)
                    .orElseThrow(() -> new RuntimeException("Session introuvable: " + sessionId));
            if (session.getDateFin() != null)
                return ResponseEntity.badRequest().body("❌ Session déjà fermée");

            DefectRequest req = new DefectRequest();
            req.setSessionId(sessionId);
            req.setType(type.toUpperCase());
            req.setLongueur(longueur);
            req.setLargeur(largeur);
            req.setUnite(unite != null && !unite.isBlank() ? unite.toUpperCase() : "CM");

            DefectResponse calculated = defectService.calculateAndSaveWithoutNotif(req);

            Defect saved = defectRepository.findById(calculated.getId())
                    .orElseThrow(() -> new RuntimeException("Défaut non trouvé après calcul"));

            String base64   = null;
            String mimeType = null;

            if (image != null && !image.isEmpty()) {
                base64   = Base64.getEncoder().encodeToString(image.getBytes());
                mimeType = image.getContentType() != null ? image.getContentType() : "image/jpeg";
                saved.setImageBase64(base64);
                saved.setImageMimeType(mimeType);
            }
            saved.setCapturedAt(LocalDateTime.now());
            defectRepository.save(saved);

            // ── CORRECTION PRINCIPALE : sauvegarder dans CapturedImage ──
            // Sans ça, le polling du front ne voit pas l'image
            if (base64 != null) {
                CapturedImage capturedImage = new CapturedImage();
                capturedImage.setSessionId(sessionId);
                capturedImage.setImageBase64(base64);
                capturedImage.setImageMimeType(mimeType);
                capturedImage.setCapturedAt(LocalDateTime.now());
                capturedImage.setSource("CAMERA");
                capturedImage.setUsed(false);
                capturedImage.setDeleted(false);
                imageRepository.save(capturedImage);
                System.out.println("✅ Image sauvée dans CapturedImage | session: " + sessionId);
            }

            notificationService.envoyerNotificationDefaut(
                    saved.getType(),
                    saved.getDemeritPoint() / 4.0,
                    saved.getMessageQualite(),
                    base64,
                    mimeType
            );

            System.out.println("✅ Défaut caméra | id: " + saved.getId()
                    + " | type: " + type
                    + " | longueur: " + longueur + " cm"
                    + " | demerit: " + saved.getDemeritPoint() + " pts"
                    + " | " + saved.getMessageQualite());

            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            System.out.println("❌ Erreur /from-camera: " + e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }
}