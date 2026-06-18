package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "defects")
public class Defect {

    @Id
    private String id;
    private String sessionId;
    private double longueurCm;
    private double largeurCm;
    private double longueurInch;
    private double largeurInch;
    private int    demeritPoint;
    private String type;
    private String messageQualite;   // ← message acceptation/refus

    // Champs caméra
    private String        imageBase64;
    private String        imageMimeType;
    private LocalDateTime capturedAt;

    public Defect() {}

    public Defect(double longueurCm, double largeurCm,
                  double longueurInch, double largeurInch,
                  int demeritPoint, String type) {
        this.longueurCm   = longueurCm;
        this.largeurCm    = largeurCm;
        this.longueurInch = longueurInch;
        this.largeurInch  = largeurInch;
        this.demeritPoint = demeritPoint;
        this.type         = type;
    }

    public String getId()              { return id; }
    public String getSessionId()       { return sessionId; }
    public double getLongueurCm()      { return longueurCm; }
    public double getLargeurCm()       { return largeurCm; }
    public double getLongueurInch()    { return longueurInch; }
    public double getLargeurInch()     { return largeurInch; }
    public int    getDemeritPoint()    { return demeritPoint; }
    public String getType()            { return type; }
    public String getMessageQualite()  { return messageQualite; }

    public void setSessionId(String v)      { this.sessionId      = v; }
    public void setLongueurCm(double v)     { this.longueurCm     = v; }
    public void setLargeurCm(double v)      { this.largeurCm      = v; }
    public void setLongueurInch(double v)   { this.longueurInch   = v; }
    public void setLargeurInch(double v)    { this.largeurInch    = v; }
    public void setDemeritPoint(int v)      { this.demeritPoint   = v; }
    public void setType(String v)           { this.type           = v; }
    public void setMessageQualite(String v) { this.messageQualite = v; }

    public String        getImageBase64()               { return imageBase64; }
    public void          setImageBase64(String v)       { this.imageBase64   = v; }
    public String        getImageMimeType()             { return imageMimeType; }
    public void          setImageMimeType(String v)     { this.imageMimeType = v; }
    public LocalDateTime getCapturedAt()                { return capturedAt; }
    public void          setCapturedAt(LocalDateTime v) { this.capturedAt    = v; }
}