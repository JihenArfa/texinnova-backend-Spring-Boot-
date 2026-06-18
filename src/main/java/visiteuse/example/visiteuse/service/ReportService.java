package visiteuse.example.visiteuse.service;

import java.util.stream.Collectors;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.events.*;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import org.springframework.stereotype.Service;
import visiteuse.example.visiteuse.repository.*;
import visiteuse.example.visiteuse.model.*;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ReportService {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final DeviceRgb C_NAVY        = new DeviceRgb(14,  38,  80);
    private static final DeviceRgb C_NAVY_SOFT   = new DeviceRgb(28,  58, 105);
    private static final DeviceRgb C_BLUE        = new DeviceRgb(35,  95, 175);
    private static final DeviceRgb C_BLUE_PALE   = new DeviceRgb(225, 235, 255);
    private static final DeviceRgb C_TEAL        = new DeviceRgb(0,   175, 155);
    private static final DeviceRgb C_TEAL_PALE   = new DeviceRgb(225, 248, 245);
    private static final DeviceRgb C_ORANGE      = new DeviceRgb(215,  90,  20);
    private static final DeviceRgb C_RED         = new DeviceRgb(200,  30,  30);
    private static final DeviceRgb C_RED_PALE    = new DeviceRgb(255, 230, 230);
    private static final DeviceRgb C_GREEN       = new DeviceRgb(30,  160,  80);
    private static final DeviceRgb C_GREEN_PALE  = new DeviceRgb(225, 248, 235);
    private static final DeviceRgb C_GOLD        = new DeviceRgb(195, 150,  25);
    private static final DeviceRgb C_GOLD_PALE   = new DeviceRgb(255, 248, 220);
    private static final DeviceRgb C_WHITE       = new DeviceRgb(255, 255, 255);
    private static final DeviceRgb C_BG_ROW      = new DeviceRgb(248, 250, 253);
    private static final DeviceRgb C_BORDER      = new DeviceRgb(210, 220, 235);
    private static final DeviceRgb C_TEXT_DARK   = new DeviceRgb(20,  32,  52);
    private static final DeviceRgb C_TEXT_MUTED  = new DeviceRgb(120, 138, 162);

    // ── Seuils ASTM D5430 ─────────────────────────────────────────────────────
    private static final double SEUIL_GRADE_A = 20.0;
    private static final double SEUIL_GRADE_B = 28.0;
    private static final double SEUIL_GRADE_C = 40.0;
    private static final float IMG_WIDTH  = 110f;
    private static final float IMG_HEIGHT = 82f;
    private static final int   IMG_COLS   = 3;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm");
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private static final List<String> TYPES_TROU = List.of(
            "TROU", "HOLE", "OUVERTURE", "OPEN", "PERCAGE", "CROCHET");

    private final SessionMachineRepository sessionRepository;
    private final DefectRepository         defectRepository;
    private final ReportRepository         reportRepository;
    private final CapturedImageRepository  imageRepository;

    public ReportService(SessionMachineRepository s, DefectRepository d,
                         ReportRepository r, CapturedImageRepository i) {
        this.sessionRepository = s;
        this.defectRepository  = d;
        this.reportRepository  = r;
        this.imageRepository   = i;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FONTS — chargement centralisé (évite la répétition dans chaque méthode)
    // ══════════════════════════════════════════════════════════════════════════
    private PdfFont bold()    throws Exception { return PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD); }
    private PdfFont normal()  throws Exception { return PdfFontFactory.createFont(StandardFonts.HELVETICA); }
    private PdfFont italic()  throws Exception { return PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE); }

    // ══════════════════════════════════════════════════════════════════════════
    //  UTILITAIRES DEMERIT POINT
    // ══════════════════════════════════════════════════════════════════════════
    private boolean estUnTrou(String type) {
        return type != null && TYPES_TROU.contains(type.toUpperCase());
    }

    private String getDemeritLabel(int dp, String type) {
        if (estUnTrou(type)) return "Trou / Ouverture — 4 pts automatiques (quelle que soit la taille)";
        return switch (dp) {
            case 1 -> "Defaut mineur  -  Longueur <= 7.62 cm  (<= 3\")";
            case 2 -> "Defaut moyen   -  Longueur 7.63-15.24 cm  (3.01\"-6\")";
            case 3 -> "Defaut important  -  Longueur 15.25-22.86 cm  (6.01\"-9\")";
            case 4 -> "Defaut critique  -  Longueur > 22.86 cm  (> 9\")";
            default -> "Points non definis";
        };
    }

    private String getDemeritStatut(int dp) {
        return switch (dp) {
            case 1, 2 -> "ACCEPTE";
            case 3    -> "ATTENTION";
            case 4    -> "REFUSE";
            default   -> "INCONNU";
        };
    }

    private DeviceRgb getDemeritColor(int dp) {
        return switch (dp) {
            case 1  -> C_GREEN;
            case 2  -> C_TEAL;
            case 3  -> C_GOLD;
            case 4  -> C_RED;
            default -> C_TEXT_MUTED;
        };
    }

    private DeviceRgb getDemeritBg(int dp) {
        return switch (dp) {
            case 1  -> C_GREEN_PALE;
            case 2  -> C_TEAL_PALE;
            case 3  -> C_GOLD_PALE;
            case 4  -> C_RED_PALE;
            default -> C_BG_ROW;
        };
    }

    private String getDemeritNote(int dp, boolean isTrou) {
        return switch (dp) {
            case 1 -> "Note : Defaut mineur, aucune action immediate requise. Surveiller l'accumulation.";
            case 2 -> "Note : Defaut moyen acceptable. Surveiller le cumul total. Seuil : 40 pts/100m2.";
            case 3 -> "ATTENTION : Defaut important. Un defaut supplementaire peut faire depasser le seuil.";
            case 4 -> isTrou
                    ? "REFUSE : Trou detecte. 4 pts automatiques (ASTM D5430). Lot non conforme."
                    : "REFUSE : Defaut > 22.86 cm (9\"). Lot non conforme. Action corrective obligatoire.";
            default -> "";
        };
    }

    private String getVerdictGlobal(double score) {
        if (score <= SEUIL_GRADE_A) return "GRADE A  -  QUALITE EXCELLENTE  -  LOT ACCEPTE";
        if (score <= SEUIL_GRADE_B) return "GRADE B  -  QUALITE ACCEPTABLE  -  LOT ACCEPTE";
        if (score <= SEUIL_GRADE_C) return "GRADE C  -  QUALITE LIMITE  -  LOT ACCEPTE AVEC RESERVE";
        return "HORS GRADE  -  QUALITE INSUFFISANTE  -  LOT REFUSE";
    }

    private DeviceRgb getVerdictColor(double score) {
        if (score <= SEUIL_GRADE_A) return C_GREEN;
        if (score <= SEUIL_GRADE_B) return C_TEAL;
        if (score <= SEUIL_GRADE_C) return C_GOLD;
        return C_RED;
    }

    private DeviceRgb getVerdictBg(double score) {
        if (score <= SEUIL_GRADE_A) return C_GREEN_PALE;
        if (score <= SEUIL_GRADE_B) return C_TEAL_PALE;
        if (score <= SEUIL_GRADE_C) return C_GOLD_PALE;
        return C_RED_PALE;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  UTILITAIRES PDF — cellules réutilisables
    // ══════════════════════════════════════════════════════════════════════════

    // Cellule basique avec fond coloré
    private Cell colorCell(DeviceRgb bg, DeviceRgb borderColor, float borderWidth,
                           String side, int padV, int padH) {
        Cell c = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(bg)
                .setPaddingTop(padV).setPaddingBottom(padV)
                .setPaddingLeft(padH).setPaddingRight(padH);
        if (borderColor != null) {
            SolidBorder b = new SolidBorder(borderColor, borderWidth);
            switch (side) {
                case "left"   -> c.setBorderLeft(b);
                case "right"  -> c.setBorderRight(b);
                case "top"    -> c.setBorderTop(b);
                case "bottom" -> c.setBorderBottom(b);
            }
        }
        return c;
    }

    // Cellule résumé (bande statistiques)
    private Cell summaryCell(String label, String value, DeviceRgb accent) throws Exception {
        Cell c = new Cell().setBorder(Border.NO_BORDER)
                .setBorderRight(new SolidBorder(C_BORDER, 0.5f))
                .setBorderTop(new SolidBorder(accent, 3f))
                .setBackgroundColor(C_BG_ROW)
                .setPaddingTop(12).setPaddingBottom(12).setPaddingLeft(10).setPaddingRight(10);
        c.add(new Paragraph(label).setFont(normal()).setFontSize(7.5f)
                .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.CENTER));
        c.add(new Paragraph(value).setFont(bold()).setFontSize(17)
                .setFontColor(accent).setTextAlignment(TextAlignment.CENTER));
        return c;
    }

    // Cellule répartition (verdict global)
    private Cell repartCell(String label, String value, DeviceRgb col) throws Exception {
        Cell c = new Cell().setBorder(Border.NO_BORDER)
                .setBorderRight(new SolidBorder(C_BORDER, 0.5f))
                .setBackgroundColor(C_WHITE)
                .setPaddingTop(10).setPaddingBottom(10).setPaddingLeft(8).setPaddingRight(8);
        c.add(new Paragraph(label).setFont(normal()).setFontSize(7f)
                .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.CENTER));
        c.add(new Paragraph(value).setFont(bold()).setFontSize(20)
                .setFontColor(col).setTextAlignment(TextAlignment.CENTER));
        return c;
    }

    // Ligne colorée avec bordure gauche (note/remarque)
    private void addNoteBlock(Document doc, String text, DeviceRgb color, DeviceRgb bg) throws Exception {
        Table t = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginBottom(4);
        Cell c = new Cell().setBorder(Border.NO_BORDER)
                .setBorderLeft(new SolidBorder(color, 3f))
                .setBackgroundColor(bg)
                .setPaddingTop(6).setPaddingBottom(6).setPaddingLeft(12).setPaddingRight(10);
        c.add(new Paragraph(text).setFont(italic()).setFontSize(7.5f).setFontColor(C_TEXT_DARK));
        t.addCell(c);
        doc.add(t);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ZIP
    // ══════════════════════════════════════════════════════════════════════════
    public byte[] downloadImageZip(String imageId) throws Exception {
        return buildZip(List.of(imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image introuvable: " + imageId))), "image");
    }

    public byte[] downloadImagesBatchZip(List<String> ids) throws Exception {
        List<CapturedImage> imgs = ids.stream()
                .map(id -> imageRepository.findById(id).orElse(null))
                .filter(i -> i != null && !i.isDeleted()).collect(Collectors.toList());
        if (imgs.isEmpty()) throw new RuntimeException("Aucune image valide.");
        return buildZip(imgs, "selection_images");
    }

    public byte[] downloadAllImagesZip(String sid) throws Exception {
        List<CapturedImage> imgs = imageRepository.findBySessionIdAndDeletedFalse(sid);
        if (imgs.isEmpty()) throw new RuntimeException("Aucune image pour cette session.");
        return buildZip(imgs, "toutes_images_" + sid.substring(0, Math.min(8, sid.length())));
    }

    public byte[] downloadCameraImagesZip(String sid) throws Exception {
        List<CapturedImage> imgs = imageRepository.findBySessionIdAndDeletedFalse(sid)
                .stream().filter(i -> "CAMERA".equalsIgnoreCase(i.getSource())).collect(Collectors.toList());
        if (imgs.isEmpty()) throw new RuntimeException("Aucune image camera.");
        return buildZip(imgs, "images_camera_" + sid.substring(0, Math.min(8, sid.length())));
    }

    public byte[] downloadManualImagesZip(String sid) throws Exception {
        List<CapturedImage> imgs = imageRepository.findBySessionIdAndDeletedFalse(sid)
                .stream().filter(i -> "MANUAL".equalsIgnoreCase(i.getSource())).collect(Collectors.toList());
        if (imgs.isEmpty()) throw new RuntimeException("Aucune image manuelle.");
        return buildZip(imgs, "images_manuelles_" + sid.substring(0, Math.min(8, sid.length())));
    }

    private byte[] buildZip(List<CapturedImage> images, String prefix) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            String ts = LocalDateTime.now().format(FILE_FMT);
            int idx = 1;
            for (CapturedImage img : images) {
                try {
                    byte[] bytes = java.util.Base64.getDecoder().decode(img.getImageBase64().trim());
                    String mime = img.getImageMimeType() != null ? img.getImageMimeType() : "";
                    String ext  = mime.contains("png") ? "png" : mime.contains("gif") ? "gif"
                            : mime.contains("webp") ? "webp" : "jpg";
                    String src  = img.getSource() != null ? img.getSource().toLowerCase() : "camera";
                    zos.putNextEntry(new ZipEntry(String.format("%s_%s_%03d_%s.%s", prefix, ts, idx, src, ext)));
                    zos.write(bytes);
                    zos.closeEntry();
                    idx++;
                } catch (Exception e) { System.out.println("Image ignoree: " + img.getId()); }
            }
        }
        return baos.toByteArray();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Initialisation document
    // ══════════════════════════════════════════════════════════════════════════
    private Document createDocument(ByteArrayOutputStream baos) throws Exception {
        PdfDocument pdf = new PdfDocument(new PdfWriter(baos));
        Document doc = new Document(pdf);
        doc.setMargins(32, 42, 72, 42);
        pdf.addEventHandler(PdfDocumentEvent.END_PAGE, new HeaderFooterHandler(normal(), pdf));
        return doc;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Bannière
    // ══════════════════════════════════════════════════════════════════════════
    private void addBanner(Document doc, String title, String subtitle,
                           int count, String sessionId) throws Exception {
        Image logo = null;
        try {
            var res = getClass().getResource("/static/logo.png");
            if (res != null) logo = new Image(ImageDataFactory.create(res)).scaleToFit(60, 60);
        } catch (Exception ignored) {}

        float[] cols = logo != null ? new float[]{0.9f, 4f, 1.5f} : new float[]{4f, 1.5f};
        Table banner = new Table(UnitValue.createPercentArray(cols)).useAllAvailableWidth().setBorder(Border.NO_BORDER);

        if (logo != null) {
            Cell lc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY)
                    .setPadding(14).setVerticalAlignment(VerticalAlignment.MIDDLE);
            lc.add(logo); banner.addCell(lc);
        }

        Cell tc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY)
                .setPaddingTop(14).setPaddingBottom(14)
                .setPaddingLeft(logo != null ? 8 : 18).setPaddingRight(10)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        tc.add(new Paragraph(title).setFont(bold()).setFontSize(18).setFontColor(C_WHITE).setMarginBottom(4));
        tc.add(new Paragraph(subtitle).setFont(normal()).setFontSize(9)
                .setFontColor(new DeviceRgb(160, 200, 255)));
        if (sessionId != null)
            tc.add(new Paragraph("Session  -  " + sessionId).setFont(normal()).setFontSize(7.5f)
                    .setFontColor(C_TEXT_MUTED).setMarginTop(4));
        banner.addCell(tc);

        Cell rc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                .setPadding(14).setVerticalAlignment(VerticalAlignment.MIDDLE);
        rc.add(new Paragraph("Genere le").setFont(normal()).setFontSize(7.5f)
                .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.RIGHT));
        rc.add(new Paragraph(LocalDateTime.now().format(DATE_FMT)).setFont(bold()).setFontSize(8f)
                .setFontColor(new DeviceRgb(160, 200, 255)).setTextAlignment(TextAlignment.RIGHT).setMarginBottom(8));
        if (count >= 0) {
            rc.add(new Paragraph(String.valueOf(count)).setFont(bold()).setFontSize(26)
                    .setFontColor(C_TEAL).setTextAlignment(TextAlignment.RIGHT));
            rc.add(new Paragraph("element(s)").setFont(normal()).setFontSize(7f)
                    .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.RIGHT));
        }
        banner.addCell(rc);
        doc.add(banner);

        Table stripe = new Table(UnitValue.createPercentArray(new float[]{1, 5}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);
        stripe.addCell(new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_GOLD).setHeight(5));
        stripe.addCell(new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_TEAL).setHeight(5));
        doc.add(stripe);
        doc.add(new Paragraph(" ").setFontSize(4));
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — En-tête de section
    // ══════════════════════════════════════════════════════════════════════════
    private void addSectionHeader(Document doc, String label, String num) throws Exception {
        Table row = new Table(UnitValue.createPercentArray(new float[]{0.65f, 7.35f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginTop(16).setMarginBottom(6);
        Cell nc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_BLUE)
                .setPadding(8).setPaddingLeft(10).setVerticalAlignment(VerticalAlignment.MIDDLE);
        nc.add(new Paragraph(num).setFont(bold()).setFontSize(10)
                .setFontColor(C_WHITE).setTextAlignment(TextAlignment.CENTER));
        row.addCell(nc);
        Cell lc = new Cell().setBorder(Border.NO_BORDER)
                .setBorderLeft(new SolidBorder(C_TEAL, 3f))
                .setBorderBottom(new SolidBorder(C_NAVY, 1.5f))
                .setBackgroundColor(C_BLUE_PALE).setPadding(8).setPaddingLeft(14)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        lc.add(new Paragraph(label).setFont(bold()).setFontSize(12).setFontColor(C_NAVY));
        row.addCell(lc);
        doc.add(row);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Tableau info session
    // ══════════════════════════════════════════════════════════════════════════
    private Table buildInfoTable(String[][] rows) throws Exception {
        Table table = new Table(UnitValue.createPercentArray(new float[]{2f, 4f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginBottom(10);
        for (int i = 0; i < rows.length; i++) {
            DeviceRgb bg = (i % 2 == 0) ? C_BG_ROW : C_WHITE;
            Cell kc = new Cell().setBackgroundColor(bg).setBorder(Border.NO_BORDER)
                    .setBorderLeft(new SolidBorder(C_BLUE, 3f))
                    .setBorderBottom(new SolidBorder(C_BORDER, 0.4f))
                    .setPaddingTop(9).setPaddingBottom(9).setPaddingLeft(14).setPaddingRight(8);
            kc.add(new Paragraph(rows[i][0]).setFont(bold()).setFontSize(8.5f).setFontColor(C_TEXT_MUTED));
            table.addCell(kc);
            Cell vc = new Cell().setBackgroundColor(bg).setBorder(Border.NO_BORDER)
                    .setBorderBottom(new SolidBorder(C_BORDER, 0.4f))
                    .setPaddingTop(9).setPaddingBottom(9).setPaddingLeft(14).setPaddingRight(10);
            vc.add(new Paragraph(rows[i][1]).setFont(normal()).setFontSize(10).setFontColor(C_TEXT_DARK));
            table.addCell(vc);
        }
        return table;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Barème demerit (ASTM D5430)
    // ══════════════════════════════════════════════════════════════════════════
    private void addDemeritLegend(Document doc) throws Exception {
        Table titleRow = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginTop(14).setMarginBottom(4);
        Cell tc = new Cell().setBorder(Border.NO_BORDER)
                .setBorderLeft(new SolidBorder(C_GOLD, 4f)).setBackgroundColor(C_GOLD_PALE)
                .setPaddingTop(6).setPaddingBottom(6).setPaddingLeft(12);
        tc.add(new Paragraph("BAREME DEMERIT POINT  -  Systeme 4 Points (ASTM D5430)  |  1 inch = 2.54 cm")
                .setFont(bold()).setFontSize(8f).setFontColor(C_NAVY));
        titleRow.addCell(tc);
        doc.add(titleRow);

        Table legend = new Table(UnitValue.createPercentArray(new float[]{1f, 2.2f, 2.2f, 2f, 2.6f}))
                .useAllAvailableWidth().setBorder(new SolidBorder(C_BORDER, 0.5f)).setMarginBottom(6);

        for (String h : new String[]{"Points", "Longueur (cm)", "Longueur (inch)", "Statut", "Remarque"}) {
            Cell hc = new Cell().setBackgroundColor(C_NAVY).setBorder(Border.NO_BORDER)
                    .setBorderRight(new SolidBorder(C_NAVY_SOFT, 0.5f))
                    .setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(8);
            hc.add(new Paragraph(h).setFont(bold()).setFontSize(7.5f)
                    .setFontColor(C_WHITE).setTextAlignment(TextAlignment.CENTER));
            legend.addCell(hc);
        }

        Object[][] barem = {
                {1, "<= 7.62 cm",        "<= 3\"",       C_GREEN, C_GREEN_PALE, "Defaut mineur — sans consequence immediate"},
                {2, "7.63-15.24 cm",     "3.01\"-6\"",   C_TEAL,  C_TEAL_PALE,  "Defaut moyen — surveiller l'accumulation"},
                {3, "15.25-22.86 cm",    "6.01\"-9\"",   C_GOLD,  C_GOLD_PALE,  "Defaut important — risque de depassement"},
                {4, "> 22.86 cm ou TROU","> 9\" ou TROU",C_RED,   C_RED_PALE,   "Defaut critique / Trou = 4 pts auto"},
        };

        for (Object[] r : barem) {
            int       pts    = (int)       r[0];
            String    cm     = (String)    r[1];
            String    inch   = (String)    r[2];
            DeviceRgb col    = (DeviceRgb) r[3];
            DeviceRgb bg     = (DeviceRgb) r[4];
            String    remark = (String)    r[5];
            String    statut = getDemeritStatut(pts);

            SolidBorder sep = new SolidBorder(C_BORDER, 0.3f);

            Cell pc = new Cell().setBorder(Border.NO_BORDER).setBorderBottom(sep)
                    .setBorderRight(sep).setBackgroundColor(bg)
                    .setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(8);
            pc.add(new Paragraph(pts + " pt" + (pts > 1 ? "s" : ""))
                    .setFont(bold()).setFontSize(11).setFontColor(col).setTextAlignment(TextAlignment.CENTER));
            legend.addCell(pc);

            for (String val : new String[]{cm, inch}) {
                Cell vc = new Cell().setBorder(Border.NO_BORDER).setBorderBottom(sep).setBorderRight(sep)
                        .setBackgroundColor(C_BG_ROW).setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(8);
                vc.add(new Paragraph(val).setFont(normal()).setFontSize(8.5f).setFontColor(C_TEXT_DARK));
                legend.addCell(vc);
            }

            Cell sc = new Cell().setBorder(Border.NO_BORDER).setBorderBottom(sep).setBorderRight(sep)
                    .setBackgroundColor(bg).setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(8);
            sc.add(new Paragraph(statut).setFont(bold()).setFontSize(8f)
                    .setFontColor(col).setTextAlignment(TextAlignment.CENTER));
            legend.addCell(sc);

            Cell rc2 = new Cell().setBorder(Border.NO_BORDER).setBorderBottom(sep)
                    .setBackgroundColor(C_BG_ROW).setPaddingTop(7).setPaddingBottom(7)
                    .setPaddingLeft(8).setPaddingRight(6);
            rc2.add(new Paragraph(remark).setFont(italic()).setFontSize(7.5f).setFontColor(C_TEXT_MUTED));
            legend.addCell(rc2);
        }
        doc.add(legend);

        Table seuilBox = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginBottom(10);
        Cell sc = new Cell().setBorder(new SolidBorder(C_BORDER, 0.5f))
                .setBorderLeft(new SolidBorder(C_BLUE, 4f)).setBackgroundColor(C_BLUE_PALE)
                .setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(12).setPaddingRight(12);
        sc.add(new Paragraph(
                "SEUIL GLOBAL (/100 m²) : Grade A <=20 pts ACCEPTE  |  " +
                        "Grade B <=28 pts ACCEPTE  |  Grade C <=40 pts RESERVE  |  >40 pts REFUSE  (ASTM D5430)"
        ).setFont(bold()).setFontSize(7.5f).setFontColor(C_NAVY));
        seuilBox.addCell(sc);
        doc.add(seuilBox);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Bande résumé
    // ══════════════════════════════════════════════════════════════════════════
    private void addSummaryBand(Document doc, List<Defect> defects) throws Exception {
        int   total  = defects.stream().mapToInt(Defect::getDemeritPoint).sum();
        long  withImg= defects.stream().filter(d -> d.getImageBase64() != null && !d.getImageBase64().isBlank()).count();
        long  nb4    = defects.stream().filter(d -> d.getDemeritPoint() == 4).count();
        long  nb3    = defects.stream().filter(d -> d.getDemeritPoint() == 3).count();

        String verdict; DeviceRgb vColor;
        if      (nb4 > 0)       { verdict = "REFUSE";    vColor = C_RED; }
        else if (nb3 > 0)       { verdict = "ATTENTION"; vColor = C_GOLD; }
        else if (total <= 10)   { verdict = "ACCEPTABLE";vColor = C_GREEN; }
        else                    { verdict = "A EVALUER"; vColor = C_ORANGE; }

        Table band = new Table(UnitValue.createPercentArray(new float[]{1,1,1,1,1}))
                .useAllAvailableWidth().setBorder(new SolidBorder(C_BORDER, 1f))
                .setMarginTop(10).setMarginBottom(8);
        band.addCell(summaryCell("Nb Defauts",   String.valueOf(defects.size()), C_BLUE));
        band.addCell(summaryCell("Total Pts DP", String.valueOf(total),          vColor));
        band.addCell(summaryCell("Defauts 4pts", String.valueOf(nb4),            nb4 > 0 ? C_RED : C_TEXT_MUTED));
        band.addCell(summaryCell("Avec Image",   withImg + "/" + defects.size(), C_TEAL));
        band.addCell(summaryCell("Verdict",      verdict,                        vColor));
        doc.add(band);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Verdict global session
    // ══════════════════════════════════════════════════════════════════════════
    private void addVerdictGlobalBlock(Document doc, List<Defect> defects,
                                       double longueur, double largeur) throws Exception {
        int       total   = defects.stream().mapToInt(Defect::getDemeritPoint).sum();
        double    surface = longueur * largeur;
        double    score   = surface > 0 ? (total * 100.0) / surface : 0;
        String    verdict = getVerdictGlobal(score);
        DeviceRgb col     = getVerdictColor(score);
        DeviceRgb bg      = getVerdictBg(score);

        long nb1 = defects.stream().filter(d -> d.getDemeritPoint() == 1).count();
        long nb2 = defects.stream().filter(d -> d.getDemeritPoint() == 2).count();
        long nb3 = defects.stream().filter(d -> d.getDemeritPoint() == 3).count();
        long nb4 = defects.stream().filter(d -> d.getDemeritPoint() == 4).count();

        Table block = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(new SolidBorder(col, 2f))
                .setMarginTop(12).setMarginBottom(8);

        Cell title = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(col)
                .setPaddingTop(10).setPaddingBottom(10).setPaddingLeft(16).setPaddingRight(16);
        title.add(new Paragraph("VERDICT GLOBAL  -  SCORE DEMERIT POINT SESSION")
                .setFont(bold()).setFontSize(11).setFontColor(C_WHITE).setTextAlignment(TextAlignment.CENTER));
        block.addCell(title);

        Cell calc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(bg)
                .setPaddingTop(10).setPaddingBottom(6).setPaddingLeft(16).setPaddingRight(16);
        calc.add(new Paragraph("Longueur : " + fmt(longueur) + " m   |   Largeur : " +
                fmt(largeur) + " m   |   Surface : " + fmt(surface) + " m2")
                .setFont(normal()).setFontSize(8f).setFontColor(C_TEXT_DARK).setTextAlignment(TextAlignment.CENTER));
        calc.add(new Paragraph("Total defauts : " + defects.size() + "   |   Total pts : " + total +
                "   |   Score : (" + total + " x 100) / " + fmt(surface) + " = " +
                String.format("%.2f", score) + " pts/100m2")
                .setFont(bold()).setFontSize(9f).setFontColor(C_TEXT_DARK)
                .setTextAlignment(TextAlignment.CENTER).setMarginTop(4));
        block.addCell(calc);

        Cell verdictCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(bg)
                .setPaddingTop(6).setPaddingBottom(10).setPaddingLeft(16).setPaddingRight(16);
        verdictCell.add(new Paragraph(verdict).setFont(bold()).setFontSize(14)
                .setFontColor(col).setTextAlignment(TextAlignment.CENTER));
        block.addCell(verdictCell);

        Table rep = new Table(UnitValue.createPercentArray(new float[]{1,1,1,1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);
        rep.addCell(repartCell("1 pt - ACCEPTE",    String.valueOf(nb1), C_GREEN));
        rep.addCell(repartCell("2 pts - ACCEPTE",   String.valueOf(nb2), C_TEAL));
        rep.addCell(repartCell("3 pts - ATTENTION", String.valueOf(nb3), C_GOLD));
        rep.addCell(repartCell("4 pts - REFUSE",    String.valueOf(nb4), C_RED));
        Cell repWrap = new Cell().setBorder(Border.NO_BORDER)
                .setBorderTop(new SolidBorder(C_BORDER, 0.5f))
                .setBackgroundColor(C_WHITE).setPadding(0);
        repWrap.add(rep);
        block.addCell(repWrap);
        doc.add(block);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Carte défaut
    // ══════════════════════════════════════════════════════════════════════════
    private void addDefectCard(Document doc, Defect defect, int index) throws Exception {
        String    defType = defect.getType() != null
                ? defect.getType().toUpperCase().replace("_", " ") : "DEFAUT NON CLASSIFIE";
        int       dp      = defect.getDemeritPoint();
        boolean   isTrou  = estUnTrou(defect.getType());
        String    statut  = getDemeritStatut(dp);
        DeviceRgb dpCol   = getDemeritColor(dp);
        DeviceRgb dpBg    = getDemeritBg(dp);

        // Barre titre
        Table titleBar = new Table(UnitValue.createPercentArray(new float[]{0.55f, 5.7f, 1.25f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginTop(16);

        Cell numCel = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY)
                .setPadding(10).setVerticalAlignment(VerticalAlignment.MIDDLE);
        numCel.add(new Paragraph(String.format("#%02d", index)).setFont(bold()).setFontSize(11)
                .setFontColor(C_GOLD).setTextAlignment(TextAlignment.CENTER));
        titleBar.addCell(numCel);

        Cell typeCel = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                .setBorderLeft(new SolidBorder(dpCol, 3.5f))
                .setPaddingLeft(16).setPaddingRight(12).setPaddingTop(4).setPaddingBottom(4)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        typeCel.add(new Paragraph("TYPE DE DEFAUT").setFont(normal()).setFontSize(7f)
                .setFontColor(new DeviceRgb(160, 185, 225)));
        typeCel.add(new Paragraph(defType + (isTrou ? "  [TROU - 4 pts auto]" : ""))
                .setFont(bold()).setFontSize(13).setFontColor(C_WHITE));
        titleBar.addCell(typeCel);

        Cell dpCel = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(dpBg)
                .setBorderLeft(new SolidBorder(dpCol, 2f))
                .setPadding(8).setVerticalAlignment(VerticalAlignment.MIDDLE);
        dpCel.add(new Paragraph("DEMERIT").setFont(bold()).setFontSize(6.5f)
                .setFontColor(dpCol).setTextAlignment(TextAlignment.CENTER));
        dpCel.add(new Paragraph(String.valueOf(dp)).setFont(bold()).setFontSize(26)
                .setFontColor(dpCol).setTextAlignment(TextAlignment.CENTER));
        dpCel.add(new Paragraph("POINT").setFont(normal()).setFontSize(6.5f)
                .setFontColor(dpCol).setTextAlignment(TextAlignment.CENTER));
        titleBar.addCell(dpCel);
        doc.add(titleBar);

        // Mesures
        String[] headers = {"Longueur (cm)", "Largeur (cm)", "Longueur (inch)", "Largeur (inch)"};
        String[] values  = {fmt(defect.getLongueurCm()), fmt(defect.getLargeurCm()),
                fmt(defect.getLongueurInch()), fmt(defect.getLargeurInch())};
        Table measures = new Table(UnitValue.createPercentArray(new float[]{1,1,1,1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(C_BORDER, 0.5f));
        SolidBorder colSep = new SolidBorder(C_NAVY_SOFT, 1f);
        for (int i = 0; i < headers.length; i++) {
            Cell hc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_BLUE)
                    .setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(12)
                    .setBorderRight(i < headers.length - 1 ? colSep : Border.NO_BORDER);
            hc.add(new Paragraph(headers[i]).setFont(bold()).setFontSize(7.5f).setFontColor(C_WHITE));
            measures.addCell(hc);
        }
        SolidBorder valSep = new SolidBorder(C_BORDER, 0.5f);
        for (int i = 0; i < values.length; i++) {
            Cell vc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_BG_ROW)
                    .setPaddingTop(10).setPaddingBottom(10).setPaddingLeft(12)
                    .setBorderRight(i < values.length - 1 ? valSep : Border.NO_BORDER);
            vc.add(new Paragraph(values[i]).setFont(bold()).setFontSize(13).setFontColor(C_TEXT_DARK));
            measures.addCell(vc);
        }
        doc.add(measures);

        // Bandeau statut + remarque
        Table statusRow = new Table(UnitValue.createPercentArray(new float[]{1.2f, 4.8f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(C_BORDER, 0.5f));
        Cell statCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(dpBg)
                .setBorderRight(new SolidBorder(dpCol, 1.5f))
                .setPadding(8).setVerticalAlignment(VerticalAlignment.MIDDLE);
        statCell.add(new Paragraph(statut).setFont(bold()).setFontSize(10)
                .setFontColor(dpCol).setTextAlignment(TextAlignment.CENTER));
        statusRow.addCell(statCell);

        Cell remarkCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_BG_ROW)
                .setPaddingTop(7).setPaddingBottom(7).setPaddingLeft(14).setPaddingRight(10)
                .setVerticalAlignment(VerticalAlignment.MIDDLE);
        remarkCell.add(new Paragraph("Bareme : " + getDemeritLabel(dp, defect.getType()))
                .setFont(normal()).setFontSize(8f).setFontColor(C_TEXT_DARK));
        if (defect.getMessageQualite() != null && !defect.getMessageQualite().isBlank()) {
            String clean = defect.getMessageQualite()
                    .replace("✅", "[OK]").replace("⚠️", "[ATTENTION]")
                    .replace("❌", "[REFUSE]").replace("❓", "[?]");
            remarkCell.add(new Paragraph(clean).setFont(italic()).setFontSize(7.5f)
                    .setFontColor(C_TEXT_MUTED).setMarginTop(3));
        }
        statusRow.addCell(remarkCell);
        doc.add(statusRow);

        // Note selon niveau
        String note = getDemeritNote(dp, isTrou);
        if (!note.isEmpty()) addNoteBlock(doc, note, dpCol, dpBg);

        // Image
        if (defect.getImageBase64() != null && !defect.getImageBase64().isBlank()) {
            try {
                byte[] imgBytes = java.util.Base64.getDecoder().decode(defect.getImageBase64().trim());
                Image img = new Image(ImageDataFactory.create(imgBytes));

                Table imgFrame = new Table(UnitValue.createPercentArray(new float[]{1}))
                        .useAllAvailableWidth().setBorder(new SolidBorder(C_NAVY, 1f))
                        .setMarginTop(10).setMarginBottom(6);

                // En-tête image
                Table ihRow = new Table(UnitValue.createPercentArray(new float[]{1,1}))
                        .useAllAvailableWidth().setBorder(Border.NO_BORDER);
                Cell ihL = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                        .setPaddingTop(5).setPaddingBottom(5).setPaddingLeft(14);
                ihL.add(new Paragraph("CAPTURE  -  Defaut #" + String.format("%02d", index))
                        .setFont(bold()).setFontSize(7.5f).setFontColor(C_TEAL));
                Cell ihR = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                        .setPaddingTop(5).setPaddingBottom(5).setPaddingRight(14);
                ihR.add(new Paragraph(defType + "  |  " + dp + " pt" + (dp > 1 ? "s" : "") + "  -  " + statut)
                        .setFont(bold()).setFontSize(7.5f).setFontColor(dpCol)
                        .setTextAlignment(TextAlignment.RIGHT));
                ihRow.addCell(ihL); ihRow.addCell(ihR);
                Cell ih = new Cell().setBorder(Border.NO_BORDER)
                        .setBackgroundColor(C_NAVY_SOFT).setPadding(0);
                ih.add(ihRow); imgFrame.addCell(ih);

                // Image
                img.setMaxWidth(UnitValue.createPercentValue(75))
                        .setMaxHeight(160f)
                        .setHorizontalAlignment(HorizontalAlignment.CENTER);                Cell ic = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_WHITE)
                        .setPaddingTop(14).setPaddingBottom(14).setPaddingLeft(20).setPaddingRight(20);
                ic.add(img); imgFrame.addCell(ic);

                // Pied image
                String ts = defect.getCapturedAt() != null
                        ? defect.getCapturedAt().format(DATE_FMT) : LocalDateTime.now().format(DATE_FMT);
                Cell ifoot = new Cell().setBorder(Border.NO_BORDER)
                        .setBorderTop(new SolidBorder(C_BORDER, 0.5f)).setBackgroundColor(C_BG_ROW)
                        .setPaddingTop(5).setPaddingBottom(5).setPaddingLeft(14).setPaddingRight(14);
                ifoot.add(new Paragraph("Horodatage : " + ts + "   |   Statut : " + statut +
                        "   |   Longueur : " + fmt(defect.getLongueurCm()) + " cm (" + fmt(defect.getLongueurInch()) + "\")")
                        .setFont(italic()).setFontSize(7.5f).setFontColor(C_TEXT_MUTED));
                imgFrame.addCell(ifoot);
                doc.add(imgFrame);
            } catch (Exception e) {
                Table ph = new Table(UnitValue.createPercentArray(new float[]{1}))
                        .useAllAvailableWidth().setBorder(new SolidBorder(C_BORDER, 1f))
                        .setMarginTop(8).setMarginBottom(6);
                Cell pc = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_BG_ROW).setPadding(14);
                pc.add(new Paragraph("Image non disponible").setFont(italic()).setFontSize(9)
                        .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.CENTER));
                ph.addCell(pc); doc.add(ph);
            }
        }

        doc.add(new Paragraph(" ").setFontSize(3));
        Table sep = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);
        sep.addCell(new Cell().setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(C_BORDER, 0.5f)).setHeight(1));
        doc.add(sep);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Signature
    // ══════════════════════════════════════════════════════════════════════════
    private void addSignatureBlock(Document doc) throws Exception {
        doc.add(new Paragraph(" ").setFontSize(16));
        Table divider = new Table(UnitValue.createPercentArray(new float[]{1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginBottom(12);
        divider.addCell(new Cell().setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(C_BORDER, 1f)).setHeight(1));
        doc.add(divider);
        doc.add(new Paragraph("VALIDATION DU RAPPORT").setFont(bold()).setFontSize(8.5f)
                .setFontColor(C_TEXT_MUTED).setMarginBottom(18));

        Table sig = new Table(UnitValue.createPercentArray(new float[]{1, 0.4f, 1}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER);

        Cell left = new Cell().setBorder(Border.NO_BORDER).setPaddingRight(20);
        left.add(new Paragraph("Cachet de l'entreprise").setFont(bold()).setFontSize(8.5f).setFontColor(C_TEXT_MUTED));
        left.add(new Paragraph("\n\n\n\n"));
        left.add(new Paragraph("__________________________________").setFont(normal()).setFontSize(10).setFontColor(C_BORDER));
        sig.addCell(left);
        sig.addCell(new Cell().setBorder(Border.NO_BORDER));

        Cell right = new Cell().setBorder(Border.NO_BORDER).setPaddingLeft(20);
        right.add(new Paragraph("Signature de l'inspecteur").setFont(bold()).setFontSize(8.5f)
                .setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.RIGHT));
        right.add(new Paragraph("\n\n\n\n"));
        right.add(new Paragraph("__________________________________").setFont(normal()).setFontSize(10)
                .setFontColor(C_NAVY).setTextAlignment(TextAlignment.RIGHT));
        sig.addCell(right);
        doc.add(sig);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF — Footer
    // ══════════════════════════════════════════════════════════════════════════
    private static class HeaderFooterHandler implements IEventHandler {
        private final PdfFont font;
        private final PdfDocument pdfDoc;

        HeaderFooterHandler(PdfFont f, PdfDocument p) {
            font = f;
            pdfDoc = p;
        }

        @Override
        public void handleEvent(Event event) {
            PdfDocumentEvent de     = (PdfDocumentEvent) event;
            PdfPage          page   = de.getPage();
            Rectangle        sz     = page.getPageSize();
            PdfCanvas        cv     = new PdfCanvas(page);

            float left  = 42f;
            float right = sz.getWidth() - 42f;
            float w     = right - left;
            int   num   = pdfDoc.getPageNumber(page);
            int   tot   = pdfDoc.getNumberOfPages();

            cv.saveState();

            // ── Barre décorative (2 couleurs) ──
            cv.setFillColor(new DeviceRgb(14, 38, 80));
            cv.rectangle(left, 62, w * 0.20f, 2);
            cv.fill();
            cv.setFillColor(new DeviceRgb(0, 175, 155));
            cv.rectangle(left + w * 0.20f, 62, w * 0.80f, 2);
            cv.fill();

            DeviceRgb fg = new DeviceRgb(90, 110, 140);

            // ── Ligne 1 : Confidentialité (gauche) ──
            cv.beginText()
                    .setFontAndSize(font, 7f)
                    .setColor(fg, true)
                    .moveText(left, 52)
                    .showText("CONFIDENTIEL  -  Controle Qualite Textile  -  ASTM D5430")
                    .endText();

            // ── Ligne 1 : Page (droite) ──
            float pageBoxW = 70f;
            float pageBoxX = right - pageBoxW;
            cv.setFillColor(new DeviceRgb(14, 38, 80));
            cv.rectangle(pageBoxX, 40, pageBoxW, 18);
            cv.fill();
            cv.beginText()
                    .setFontAndSize(font, 7.5f)
                    .setColor(new DeviceRgb(0, 175, 155), true)
                    .moveText(pageBoxX + 10, 46)
                    .showText("Page " + num + " / " + tot)
                    .endText();

            // ── Ligne 2 : Contact centré ──
            String contact = "contact@textile.com   |   +216 00 000 000   |   Tunisie";
            // Calcul approximatif largeur texte pour centrer (7pt ~ 4px/char)
            float textWidth = contact.length() * 3.8f;
            float centerX   = (sz.getWidth() / 2f) - (textWidth / 2f);
            cv.beginText()
                    .setFontAndSize(font, 7f)
                    .setColor(fg, true)
                    .moveText(centerX, 42)
                    .showText(contact)
                    .endText();

            cv.restoreState();
            cv.release();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  HELPERS — infos session communes
    // ══════════════════════════════════════════════════════════════════════════
    private String[][] sessionInfoRows(SessionMachine s, boolean full) {
        if (full) return new String[][]{
                {"Session ID",  orDash(s.getSessionId())},
                {"Fournisseur", orDash(s.getFournisseur())},
                {"Type Tissu",  orDash(s.getTypeTissu())},
                {"Couleur",     orDash(s.getCouleur())},
                {"Largeur",     String.valueOf(s.getLargeur())},
                {"Debut",       s.getDateDebut() != null ? s.getDateDebut().format(DATE_FMT) : "-"},
                {"Fin",         s.getDateFin()   != null ? s.getDateFin().format(DATE_FMT)   : "En cours"},
                {"Remarque",    orDash(s.getRemarque())}
        };
        return new String[][]{
                {"Fournisseur", orDash(s.getFournisseur())},
                {"Type Tissu",  orDash(s.getTypeTissu())},
                {"Couleur",     orDash(s.getCouleur())},
                {"Largeur",     String.valueOf(s.getLargeur())},
                {"Debut",       s.getDateDebut() != null ? s.getDateDebut().format(DATE_FMT) : "-"},
                {"Fin",         s.getDateFin()   != null ? s.getDateFin().format(DATE_FMT)   : "En cours"},
                {"Remarque",    orDash(s.getRemarque())}
        };
    }

    private byte[] finalizePdf(Document doc, ByteArrayOutputStream baos,
                               String sessionId) throws Exception {
        doc.close();
        byte[] pdf = baos.toByteArray();
        reportRepository.save(new ReportDocument(sessionId, pdf));
        return pdf;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF PUBLIC — Un défaut
    // ══════════════════════════════════════════════════════════════════════════
    public byte[] generatePdf(String sessionId, String defectId) throws Exception {
        SessionMachine session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session introuvable: " + sessionId));
        Defect defect = defectRepository.findById(defectId)
                .orElseThrow(() -> new RuntimeException("Defaut introuvable: " + defectId));
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = createDocument(baos);
        addBanner(doc, "RAPPORT D'INSPECTION", "Controle Qualite  -  Defaut individuel", 1, sessionId);
        addDemeritLegend(doc);
        addSectionHeader(doc, "Informations de la Session", "01");
        doc.add(buildInfoTable(sessionInfoRows(session, false)));
        addSectionHeader(doc, "Detail du Defaut", "02");
        addSummaryBand(doc, List.of(defect));
        addDefectCard(doc, defect, 1);
        addSignatureBlock(doc);
        return finalizePdf(doc, baos, sessionId);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF PUBLIC — Sélection de défauts
    // ══════════════════════════════════════════════════════════════════════════
    public byte[] generatePdfForDefects(String sessionId, List<String> defectIds) throws Exception {
        SessionMachine session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session introuvable: " + sessionId));
        List<Defect> defects = defectIds.stream()
                .map(id -> defectRepository.findById(id).orElse(null))
                .filter(d -> d != null).collect(Collectors.toList());
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = createDocument(baos);
        addBanner(doc, "RAPPORT D'INSPECTION", "Controle Qualite  -  Selection personnalisee",
                defects.size(), sessionId);
        addDemeritLegend(doc);
        addSectionHeader(doc, "Informations de la Session", "01");
        doc.add(buildInfoTable(sessionInfoRows(session, false)));
        addSectionHeader(doc, "Defauts Selectionnes  (" + defects.size() + ")", "02");
        if (defects.isEmpty()) {
            doc.add(new Paragraph("Aucun defaut selectionne.").setFont(italic())
                    .setFontSize(10).setFontColor(C_TEXT_MUTED).setMarginTop(10));
        } else {
            addSummaryBand(doc, defects);
            int idx = 1; for (Defect d : defects) addDefectCard(doc, d, idx++);
        }
        addSignatureBlock(doc);
        return finalizePdf(doc, baos, sessionId);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF PUBLIC — Session complète
    // ══════════════════════════════════════════════════════════════════════════
    public byte[] generatePdfForSession(String sessionId) throws Exception {
        SessionMachine session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session introuvable: " + sessionId));
        List<Defect> defects = defectRepository.findBySessionId(sessionId);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = createDocument(baos);
        addBanner(doc, "RAPPORT D'INSPECTION  -  SESSION COMPLETE", "Controle Qualite Textile",
                defects.size(), sessionId);
        addDemeritLegend(doc);
        addSectionHeader(doc, "Informations de la Session", "01");
        doc.add(buildInfoTable(sessionInfoRows(session, true)));
        if (!defects.isEmpty() && session.getLargeur() > 0) {
            double largeurM = session.getLargeur() / 100.0;
            addVerdictGlobalBlock(doc, defects, 100.0, largeurM);
        }
        addSectionHeader(doc, "Defauts Detectes  (" + defects.size() + ")", "02");
        if (defects.isEmpty()) {
            doc.add(new Paragraph("Aucun defaut enregistre pour cette session.").setFont(italic())
                    .setFontSize(10).setFontColor(C_TEXT_MUTED).setMarginTop(10));
        } else {
            addSummaryBand(doc, defects);
            int idx = 1; for (Defect d : defects) addDefectCard(doc, d, idx++);
        }
        addSignatureBlock(doc);
        return finalizePdf(doc, baos, sessionId);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PDF PUBLIC — Galerie d'images
    // ══════════════════════════════════════════════════════════════════════════
    public byte[] generatePdfForImages(String sessionId, List<String> imageIds) throws Exception {
        SessionMachine session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session introuvable: " + sessionId));
        List<CapturedImage> images = imageIds.stream()
                .map(id -> imageRepository.findById(id).orElse(null))
                .filter(img -> img != null && !img.isDeleted()).collect(Collectors.toList());
        if (images.isEmpty()) throw new RuntimeException("Aucune image valide.");

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = createDocument(baos);
        addBanner(doc, "RAPPORT IMAGES", "Controle Qualite  -  Galerie des captures",
                images.size(), sessionId);
        addSectionHeader(doc, "Informations Session", "01");
        doc.add(buildInfoTable(new String[][]{
                {"Session ID",  orDash(session.getSessionId())},
                {"Fournisseur", orDash(session.getFournisseur())},
                {"Type Tissu",  orDash(session.getTypeTissu())},
                {"Couleur",     orDash(session.getCouleur())}
        }));
        addSectionHeader(doc, "Images (" + images.size() + ")", "02");

        Table grid = new Table(UnitValue.createPercentArray(new float[]{1f, 1f, 1f}))
                .useAllAvailableWidth().setBorder(Border.NO_BORDER).setMarginTop(10);

        int index = 1;
        for (CapturedImage img : images) {
            Cell cell = new Cell().setBorder(Border.NO_BORDER).setPadding(4);
            try {
                byte[] imgBytes = java.util.Base64.getDecoder().decode(img.getImageBase64().trim());
                Image image = new Image(ImageDataFactory.create(imgBytes))
                        .setWidth(IMG_WIDTH).setHeight(IMG_HEIGHT);
                Table frame = new Table(UnitValue.createPercentArray(new float[]{1f}))
                        .useAllAvailableWidth().setBorder(new SolidBorder(C_NAVY, 1.5f));

                Table ihRow = new Table(UnitValue.createPercentArray(new float[]{1f, 1f}))
                        .useAllAvailableWidth().setBorder(Border.NO_BORDER);
                Cell ihL = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                        .setPaddingTop(4).setPaddingBottom(4).setPaddingLeft(8);
                ihL.add(new Paragraph("Image #" + String.format("%02d", index))
                        .setFont(bold()).setFontSize(7.5f).setFontColor(C_TEAL));
                Cell ihR = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT)
                        .setPaddingTop(4).setPaddingBottom(4).setPaddingRight(8);
                ihR.add(new Paragraph(img.getSource() != null ? img.getSource() : "CAMERA")
                        .setFont(bold()).setFontSize(7.5f).setFontColor(new DeviceRgb(160, 200, 255))
                        .setTextAlignment(TextAlignment.RIGHT));
                ihRow.addCell(ihL); ihRow.addCell(ihR);
                Cell header = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_NAVY_SOFT).setPadding(0);
                header.add(ihRow); frame.addCell(header);

                Cell imgCell = new Cell().setBorder(Border.NO_BORDER).setBackgroundColor(C_WHITE).setPadding(0);
                imgCell.add(image); frame.addCell(imgCell);

                String ts = img.getCapturedAt() != null
                        ? img.getCapturedAt().format(DATE_FMT) : LocalDateTime.now().format(DATE_FMT);
                Cell footer = new Cell().setBorder(Border.NO_BORDER)
                        .setBorderTop(new SolidBorder(C_BORDER, 0.5f)).setBackgroundColor(C_BG_ROW)
                        .setPaddingTop(4).setPaddingBottom(4).setPaddingLeft(8).setPaddingRight(8);
                footer.add(new Paragraph(ts).setFont(italic()).setFontSize(7f).setFontColor(C_TEXT_MUTED));
                frame.addCell(footer);
                cell.add(frame);
            } catch (Exception e) {
                Cell ph = new Cell().setBorder(new SolidBorder(C_BORDER, 1f)).setBackgroundColor(C_BG_ROW)
                        .setHeight(IMG_HEIGHT).setVerticalAlignment(VerticalAlignment.MIDDLE);
                ph.add(new Paragraph("Image #" + index + " non disponible").setFont(italic())
                        .setFontSize(9f).setFontColor(C_TEXT_MUTED).setTextAlignment(TextAlignment.CENTER));
                cell.add(ph);
            }
            grid.addCell(cell);
            if (index == images.size() && images.size() % IMG_COLS != 0)
                grid.addCell(new Cell().setBorder(Border.NO_BORDER).setPadding(5));
            index++;
        }
        doc.add(grid);
        addSignatureBlock(doc);
        doc.close();
        return baos.toByteArray();
    }

    // ── Utilitaires ───────────────────────────────────────────────────────────
    private String orDash(String v) { return (v != null && !v.isBlank()) ? v : "-"; }
    private String fmt(double v) { return v == (long) v ? String.valueOf((long) v) : String.format("%.2f", v); }
}