package visiteuse.example.visiteuse.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import visiteuse.example.visiteuse.service.ReportService;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Rapport session complète
    //  GET /api/reports/download?sessionId=xxx
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/download")
    public ResponseEntity<byte[]> downloadReport(
            @RequestParam String sessionId,
            @RequestParam(required = false) String defectIds) {
        try {
            byte[] pdf;
            String filename;

            if (defectIds != null && !defectIds.isBlank()) {
                // Rapport avec sélection de défauts
                List<String> ids = Arrays.stream(defectIds.split(","))
                        .map(String::trim).filter(s -> !s.isEmpty())
                        .collect(Collectors.toList());

                if (ids.size() == 1) {
                    pdf = reportService.generatePdf(sessionId, ids.get(0));
                    filename = "rapport_defaut_" + ids.get(0).substring(0, Math.min(8, ids.get(0).length())) + ".pdf";
                } else {
                    pdf = reportService.generatePdfForDefects(sessionId, ids);
                    filename = "rapport_selection_" + sessionId.substring(0, Math.min(8, sessionId.length())) + ".pdf";
                }
            } else {
                // Rapport session complète
                pdf = reportService.generatePdfForSession(sessionId);
                filename = "rapport_session_" + sessionId.substring(0, Math.min(8, sessionId.length())) + ".pdf";
            }

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  IMAGES — Télécharger UNE image (ZIP)
    //  GET /api/reports/images/download/one?imageId=xxx
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/images/download/one")
    public ResponseEntity<byte[]> downloadOneImage(@RequestParam String imageId) {
        try {
            byte[] zip = reportService.downloadImageZip(imageId);
            String filename = "image_" + imageId.substring(0, Math.min(8, imageId.length())) + ".zip";
            return zipResponse(zip, filename);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  IMAGES — Télécharger une SÉLECTION d'images (ZIP)
    //  POST /api/reports/images/download/batch
    //  Body: ["id1","id2","id3"]
    // ══════════════════════════════════════════════════════════════════════════
    @PostMapping("/images/download/batch")
    public ResponseEntity<byte[]> downloadBatchImages(@RequestBody List<String> imageIds) {
        try {
            byte[] zip = reportService.downloadImagesBatchZip(imageIds);
            String filename = "images_selection_" + imageIds.size() + ".zip";
            return zipResponse(zip, filename);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  IMAGES — Télécharger TOUTES les images d'une session (ZIP)
    //  GET /api/reports/images/download/all?sessionId=xxx
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/images/download/all")
    public ResponseEntity<byte[]> downloadAllImages(@RequestParam String sessionId) {
        try {
            byte[] zip = reportService.downloadAllImagesZip(sessionId);
            String filename = "images_toutes_" + sessionId.substring(0, Math.min(8, sessionId.length())) + ".zip";
            return zipResponse(zip, filename);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  IMAGES — Télécharger uniquement les images CAMERA (Raspberry Pi)
    //  GET /api/reports/images/download/camera?sessionId=xxx
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/images/download/camera")
    public ResponseEntity<byte[]> downloadCameraImages(@RequestParam String sessionId) {
        try {
            byte[] zip = reportService.downloadCameraImagesZip(sessionId);
            String filename = "images_camera_" + sessionId.substring(0, Math.min(8, sessionId.length())) + ".zip";
            return zipResponse(zip, filename);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  IMAGES — Télécharger uniquement les images MANUELLES (upload utilisateur)
    //  GET /api/reports/images/download/manual?sessionId=xxx
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/images/download/manual")
    public ResponseEntity<byte[]> downloadManualImages(@RequestParam String sessionId) {
        try {
            byte[] zip = reportService.downloadManualImagesZip(sessionId);
            String filename = "images_manuelles_" + sessionId.substring(0, Math.min(8, sessionId.length())) + ".zip";
            return zipResponse(zip, filename);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ── Helper ZIP response ───────────────────────────────────────────────────
    private ResponseEntity<byte[]> zipResponse(byte[] zip, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/zip"))
                .body(zip);
    }
    @PostMapping("/images/download/pdf")
    public ResponseEntity<byte[]> downloadImagesPdf(
            @RequestParam String sessionId,
            @RequestBody List<String> imageIds) {

        try {
            byte[] pdf = reportService.generatePdfForImages(sessionId, imageIds);

            String filename = "images_selection_" + imageIds.size() + ".pdf";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}