package visiteuse.example.visiteuse.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import visiteuse.example.visiteuse.model.Defect;
import visiteuse.example.visiteuse.model.DefectRequest;
import visiteuse.example.visiteuse.model.DefectResponse;
import visiteuse.example.visiteuse.repository.CapturedImageRepository;
import visiteuse.example.visiteuse.repository.DefectRepository;

import java.util.List;

@Service
public class DefectService {

    private static final double INCH_TO_CM        = 2.54;
    private static final double SEUIL_ACCEPTATION = 40.0;
    private static final List<String> TYPES_TROU  = List.of(
            "TROU", "HOLE", "OUVERTURE", "OPEN", "PERCAGE", "CROCHET"
    );

    @Autowired private DefectRepository      defectRepository;
    @Autowired private CapturedImageRepository imageRepository;
    @Autowired private NotificationService   notificationService;

    // ── calculateAndSave : calcule + sauvegarde + notification AVEC image ──
    public DefectResponse calculateAndSave(DefectRequest request) {
        return calculateInternal(request, true);
    }

    // ── calculateAndSaveWithoutNotif : utilisé par /from-camera ──────────
    // La notification est envoyée manuellement dans le contrôleur avec l'image
    public DefectResponse calculateAndSaveWithoutNotif(DefectRequest request) {
        return calculateInternal(request, false);
    }

    // ── Logique interne commune ───────────────────────────────────────────
    private DefectResponse calculateInternal(DefectRequest request, boolean sendNotif) {

        // 1. Conversion unités
        double longueurCm, largeurCm, longueurInch, largeurInch;
        if (request.getUnite() != null && request.getUnite().equalsIgnoreCase("INCH")) {
            longueurInch = request.getLongueur();
            largeurInch  = request.getLargeur();
            longueurCm   = longueurInch * INCH_TO_CM;
            largeurCm    = largeurInch  * INCH_TO_CM;
        } else {
            longueurCm   = request.getLongueur();
            largeurCm    = request.getLargeur();
            longueurInch = longueurCm / INCH_TO_CM;
            largeurInch  = largeurCm  / INCH_TO_CM;
        }

        String type = (request.getType() != null && !request.getType().isBlank())
                ? request.getType().toUpperCase() : "INCONNU";

        // 2. Calcul demerit point
        int demeritPoint = estUnTrou(type) ? 4 : calculate4PointSystem(longueurInch);

        // 3. Message qualité
        String messageQualite = buildQualityMessage(
                demeritPoint, longueurCm, largeurCm, longueurInch, largeurInch, type);

        // 4. Sauvegarde
        Defect defect = new Defect(longueurCm, largeurCm, longueurInch, largeurInch,
                demeritPoint, type);
        defect.setSessionId(request.getSessionId());
        defect.setMessageQualite(messageQualite);

        // Attacher image depuis imageId si fourni
        if (request.getImageId() != null && !request.getImageId().isBlank()) {
            imageRepository.findById(request.getImageId()).ifPresent(img -> {
                defect.setImageBase64(img.getImageBase64());
                defect.setImageMimeType(img.getImageMimeType());
                defect.setCapturedAt(img.getCapturedAt());
                img.setUsed(true);
                imageRepository.save(img);
            });
        }

        Defect saved = defectRepository.save(defect);

        // 5. Notification avec image (si autorisé)
        if (sendNotif) {
            notificationService.envoyerNotificationDefaut(
                    type,
                    demeritPoint / 4.0,          // confiance
                    messageQualite,
                    saved.getImageBase64(),       // ← image du défaut
                    saved.getImageMimeType()
            );
        }

        System.out.println("✅ Défaut enregistré | type: " + type
                + " | " + String.format("%.2f", longueurCm) + " cm"
                + " | demerit: " + demeritPoint + " pts | " + messageQualite);

        return new DefectResponse(saved.getId(), longueurCm, largeurCm,
                longueurInch, largeurInch, demeritPoint, type, messageQualite);
    }

    // ── Système 4 points ASTM D5430 ──────────────────────────────────────
    private int calculate4PointSystem(double longueurInch) {
        if (longueurInch <= 3.0)      return 1;
        else if (longueurInch <= 6.0) return 2;
        else if (longueurInch <= 9.0) return 3;
        else                          return 4;
    }

    private boolean estUnTrou(String type) {
        return TYPES_TROU.contains(type.toUpperCase());
    }

    private String buildQualityMessage(int demeritPoint,
                                       double longueurCm, double largeurCm,
                                       double longueurInch, double largeurInch,
                                       String type) {
        String details = String.format(
                "Défaut [%s] — Longueur: %.2f cm (%.2f\") | Largeur: %.2f cm (%.2f\") — %d point(s)",
                type, longueurCm, longueurInch, largeurCm, largeurInch, demeritPoint);

        String statut, niveau;
        switch (demeritPoint) {
            case 1 -> { statut = "✅ ACCEPTÉ";  niveau = "Défaut mineur (≤ 7.62 cm / ≤ 3\"). Qualité conforme."; }
            case 2 -> { statut = "✅ ACCEPTÉ";  niveau = "Défaut moyen (7.63–15.24 cm / 3.01–6\"). Qualité acceptable."; }
            case 3 -> { statut = "⚠️ ATTENTION"; niveau = "Défaut important (15.25–22.86 cm / 6.01–9\"). Surveiller."; }
            case 4 -> {
                statut = "❌ REFUSÉ";
                niveau = estUnTrou(type)
                        ? "Trou / ouverture détecté — 4 points automatiques. Lot non conforme."
                        : "Défaut critique (> 22.86 cm / > 9\"). Lot non conforme.";
            }
            default -> { statut = "❓ INCONNU"; niveau = "Points non reconnus."; }
        }
        return statut + " | " + niveau + " | " + details;
    }

    // ── Score global session ──────────────────────────────────────────────
    public double calculerScoreSession(String sessionId,
                                       double longueurRouleau, double largeurRouleau) {
        List<Defect> defects = defectRepository.findBySessionId(sessionId);
        int totalPoints = defects.stream().mapToInt(Defect::getDemeritPoint).sum();
        double surfaceM2 = longueurRouleau * largeurRouleau;
        if (surfaceM2 <= 0) return 0;
        return (totalPoints * 100.0) / surfaceM2;
    }

    public String evaluerScoreSession(double score) {
        if (score <= 20.0)
            return "✅ QUALITÉ EXCELLENTE — Score: " + String.format("%.1f", score)
                    + " pts/100m² — Lot ACCEPTÉ (Grade A)";
        else if (score <= 28.0)
            return "✅ QUALITÉ ACCEPTABLE — Score: " + String.format("%.1f", score)
                    + " pts/100m² — Lot ACCEPTÉ (Grade B)";
        else if (score <= 40.0)
            return "⚠️ QUALITÉ LIMITE — Score: " + String.format("%.1f", score)
                    + " pts/100m² — Lot ACCEPTÉ AVEC RÉSERVE (Grade C)";
        else
            return "❌ QUALITÉ INSUFFISANTE — Score: " + String.format("%.1f", score)
                    + " pts/100m² — Lot REFUSÉ (Hors Grade)";
    }

    public List<Defect> getAllDefects() {
        try { return defectRepository.findAll(); }
        catch (Exception e) { return List.of(); }
    }

    public List<Defect> getDefectsBySession(String sessionId) {
        try { return defectRepository.findBySessionId(sessionId); }
        catch (Exception e) { return List.of(); }
    }
}