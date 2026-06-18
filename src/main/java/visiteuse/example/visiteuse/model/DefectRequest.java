package visiteuse.example.visiteuse.model;

public class DefectRequest {

    private double longueur;
    private double largeur;
    private String unite;     // "CM" ou "INCH"
    private String type;
    private String sessionId;
    private String imageId;

    public double getLongueur()  { return longueur; }
    public double getLargeur()   { return largeur; }
    public String getUnite()     { return unite; }
    public String getType()      { return type; }
    public String getSessionId() { return sessionId; }
    public String getImageId()   { return imageId; }

    public void setLongueur(double v)  { this.longueur  = v; }
    public void setLargeur(double v)   { this.largeur   = v; }
    public void setUnite(String v)     { this.unite     = v; }
    public void setType(String v)      { this.type      = v; }
    public void setSessionId(String v) { this.sessionId = v; }
    public void setImageId(String v)   { this.imageId   = v; }
}