package visiteuse.example.visiteuse.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import visiteuse.example.visiteuse.model.CapturedImage;
import visiteuse.example.visiteuse.model.SessionMachine;
import visiteuse.example.visiteuse.repository.CapturedImageRepository;
import visiteuse.example.visiteuse.repository.SessionMachineRepository;
import visiteuse.example.visiteuse.service.NotificationService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/images")

public class ImageCameraController {

    @Autowired
    private CapturedImageRepository imageRepository;

    @Autowired
    private SessionMachineRepository sessionRepository;

    @Autowired
    private NotificationService notificationService; // ← ICI en haut avec les autres

    // ══════════════════════════════════════════════════════════════════════════
    //  UPLOAD AUTOMATIQUE — Raspberry Pi envoie la photo (source = CAMERA)
    // ══════════════════════════════════════════════════════════════════════════
    @PostMapping("/upload")
    public ResponseEntity<?> upload(
            @RequestParam("sessionId") String sessionId,
            @RequestParam("image") MultipartFile image) {
        try {
            SessionMachine session = sessionRepository.findById(sessionId)
                    .orElseThrow(() -> new RuntimeException("Session introuvable"));
            if (session.getDateFin() != null)
                return ResponseEntity.badRequest().body("Session déjà fermée");

            String base64   = Base64.getEncoder().encodeToString(image.getBytes());
            String mimeType = image.getContentType() != null ? image.getContentType() : "image/jpeg";

            CapturedImage img = new CapturedImage();
            img.setSessionId(sessionId);
            img.setImageBase64(base64);
            img.setImageMimeType(mimeType);
            img.setCapturedAt(LocalDateTime.now());
            img.setUsed(false);
            img.setDeleted(false);
            img.setSource("CAMERA");

            CapturedImage saved = imageRepository.save(img);
            System.out.println("✅ [CAMERA] Image reçue: " + saved.getId() + " | session: " + sessionId);

            // ← Passe l'image base64 pour l'afficher dans l'historique
            notificationService.envoyerNotifCapture(
                    saved.getId(), sessionId,
                    saved.getCapturedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")),
                    base64, mimeType,
                    "CAMERA"   // ← source
            );

            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            System.out.println("❌ Erreur upload camera: " + e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @PostMapping("/upload/manual")
    public ResponseEntity<?> uploadManual(
            @RequestParam("image") MultipartFile image,
            @RequestParam(value = "sessionId", required = false) String sessionId) {
        try {
            if (sessionId != null && !sessionId.isBlank()) {
                SessionMachine session = sessionRepository.findById(sessionId)
                        .orElseThrow(() -> new RuntimeException("Session introuvable"));
                if (session.getDateFin() != null)
                    return ResponseEntity.badRequest().body("Session déjà fermée");
            }
            if (image.isEmpty())
                return ResponseEntity.badRequest().body("Fichier image vide.");

            String mime = image.getContentType() != null ? image.getContentType() : "image/jpeg";
            if (!mime.startsWith("image/"))
                return ResponseEntity.badRequest().body("Seules les images sont acceptées.");

            String base64 = Base64.getEncoder().encodeToString(image.getBytes());

            CapturedImage img = new CapturedImage();
            img.setSessionId(sessionId != null && !sessionId.isBlank() ? sessionId : null);
            img.setImageBase64(base64);
            img.setImageMimeType(mime);
            img.setCapturedAt(LocalDateTime.now());
            img.setUsed(false);
            img.setDeleted(false);
            img.setSource("MANUAL");

            CapturedImage saved = imageRepository.save(img);
            System.out.println("✅ [MANUAL] Image uploadée: " + saved.getId()
                    + " | session: " + (sessionId != null ? sessionId : "aucune"));

            // ← Notification avec image base64 (même logique que CAMERA)
            notificationService.envoyerNotifCapture(
                    saved.getId(),
                    sessionId != null ? sessionId : "—",
                    saved.getCapturedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")),
                    base64, mime,
                    "MANUAL"   // ← source
            );

            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            System.out.println("❌ Erreur upload manuel: " + e.getMessage());
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }

    @GetMapping("/pending/{sessionId}")
    public ResponseEntity<?> getPending(@PathVariable String sessionId) {
        try {
            List<CapturedImage> images = imageRepository.findBySessionIdAndUsedFalseAndDeletedFalse(sessionId);
            return ResponseEntity.ok(images);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<?> getAllActive(@PathVariable String sessionId) {
        try {
            List<CapturedImage> images = imageRepository.findBySessionIdAndDeletedFalse(sessionId);
            return ResponseEntity.ok(images);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @GetMapping("/deleted/{sessionId}")
    public ResponseEntity<?> getDeleted(@PathVariable String sessionId) {
        try {
            List<CapturedImage> images = imageRepository.findBySessionIdAndDeletedTrue(sessionId);
            return ResponseEntity.ok(images);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<?> softDelete(@PathVariable String imageId) {
        try {
            CapturedImage img = imageRepository.findById(imageId)
                    .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId));
            img.setDeleted(true);
            img.setDeletedAt(LocalDateTime.now());
            imageRepository.save(img);
            return ResponseEntity.ok("Image supprimée. Restauration possible.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @DeleteMapping("/batch")
    public ResponseEntity<?> softDeleteBatch(@RequestBody List<String> imageIds) {
        try {
            if (imageIds == null || imageIds.isEmpty())
                return ResponseEntity.badRequest().body("Aucun identifiant fourni.");
            int count = 0;
            LocalDateTime now = LocalDateTime.now();
            for (String id : imageIds) {
                Optional<CapturedImage> opt = imageRepository.findById(id);
                if (opt.isPresent()) {
                    CapturedImage img = opt.get();
                    img.setDeleted(true);
                    img.setDeletedAt(now);
                    imageRepository.save(img);
                    count++;
                }
            }
            return ResponseEntity.ok(count + " image(s) supprimée(s). Restauration possible.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @DeleteMapping("/session/{sessionId}/all")
    public ResponseEntity<?> softDeleteAll(@PathVariable String sessionId) {
        try {
            List<CapturedImage> images = imageRepository.findBySessionIdAndDeletedFalse(sessionId);
            if (images.isEmpty()) return ResponseEntity.ok("Aucune image active à supprimer.");
            LocalDateTime now = LocalDateTime.now();
            for (CapturedImage img : images) { img.setDeleted(true); img.setDeletedAt(now); imageRepository.save(img); }
            return ResponseEntity.ok(images.size() + " image(s) supprimée(s). Restauration possible.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @PutMapping("/restore/{imageId}")
    public ResponseEntity<?> restore(@PathVariable String imageId) {
        try {
            CapturedImage img = imageRepository.findById(imageId)
                    .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId));
            if (!img.isDeleted()) return ResponseEntity.badRequest().body("L'image n'est pas supprimée.");
            img.setDeleted(false); img.setDeletedAt(null);
            imageRepository.save(img);
            return ResponseEntity.ok("Image restaurée.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @PutMapping("/restore/batch")
    public ResponseEntity<?> restoreBatch(@RequestBody List<String> imageIds) {
        try {
            if (imageIds == null || imageIds.isEmpty())
                return ResponseEntity.badRequest().body("Aucun identifiant fourni.");
            int count = 0;
            for (String id : imageIds) {
                Optional<CapturedImage> opt = imageRepository.findById(id);
                if (opt.isPresent() && opt.get().isDeleted()) {
                    CapturedImage img = opt.get();
                    img.setDeleted(false); img.setDeletedAt(null);
                    imageRepository.save(img); count++;
                }
            }
            return ResponseEntity.ok(count + " image(s) restaurée(s).");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @PutMapping("/restore/session/{sessionId}/all")
    public ResponseEntity<?> restoreAll(@PathVariable String sessionId) {
        try {
            List<CapturedImage> deleted = imageRepository.findBySessionIdAndDeletedTrue(sessionId);
            if (deleted.isEmpty()) return ResponseEntity.ok("Aucune image supprimée à restaurer.");
            for (CapturedImage img : deleted) { img.setDeleted(false); img.setDeletedAt(null); imageRepository.save(img); }
            return ResponseEntity.ok(deleted.size() + " image(s) restaurée(s).");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @DeleteMapping("/purge/{imageId}")
    public ResponseEntity<?> purge(@PathVariable String imageId) {
        try {
            CapturedImage img = imageRepository.findById(imageId)
                    .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId));
            if (!img.isDeleted())
                return ResponseEntity.badRequest().body("L'image doit être dans la corbeille avant la purge définitive.");
            imageRepository.deleteById(imageId);
            return ResponseEntity.ok("Image supprimée définitivement.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @DeleteMapping("/purge/session/{sessionId}/trash")
    public ResponseEntity<?> purgeTrash(@PathVariable String sessionId) {
        try {
            List<CapturedImage> trash = imageRepository.findBySessionIdAndDeletedTrue(sessionId);
            if (trash.isEmpty()) return ResponseEntity.ok("La corbeille est déjà vide.");
            int count = trash.size();
            imageRepository.deleteAll(trash);
            return ResponseEntity.ok(count + " image(s) supprimée(s) définitivement.");
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @GetMapping("/download/{imageId}")
    public ResponseEntity<?> downloadOne(@PathVariable String imageId) {
        try {
            CapturedImage img = imageRepository.findById(imageId)
                    .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId));
            return ResponseEntity.ok(img);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @PostMapping("/download/batch")
    public ResponseEntity<?> downloadBatch(@RequestBody List<String> imageIds) {
        try {
            if (imageIds == null || imageIds.isEmpty())
                return ResponseEntity.badRequest().body("Aucun identifiant fourni.");
            List<CapturedImage> images = imageIds.stream()
                    .map(id -> imageRepository.findById(id).orElse(null))
                    .filter(img -> img != null && !img.isDeleted())
                    .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(images);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }

    @GetMapping("/download/session/{sessionId}/all")
    public ResponseEntity<?> downloadAll(@PathVariable String sessionId) {
        try {
            List<CapturedImage> images = imageRepository.findBySessionIdAndDeletedFalse(sessionId);
            return ResponseEntity.ok(images);
        } catch (Exception e) { return ResponseEntity.badRequest().body("Erreur: " + e.getMessage()); }
    }
    // ✅ Ajouter ce endpoint après @DeleteMapping("/{imageId}")
    @GetMapping("/{imageId}")
    public ResponseEntity<?> getOne(@PathVariable String imageId) {
        try {
            CapturedImage img = imageRepository.findById(imageId)
                    .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId));
            if (img.isDeleted())
                return ResponseEntity.status(410).body("Image supprimée.");
            return ResponseEntity.ok(img);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erreur: " + e.getMessage());
        }
    }
}