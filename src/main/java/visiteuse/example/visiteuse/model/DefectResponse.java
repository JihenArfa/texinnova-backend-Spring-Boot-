package visiteuse.example.visiteuse.model;

public class DefectResponse {

    private String id;
    private double longueurCm;
    private double largeurCm;
    private double longueurInch;
    private double largeurInch;
    private int    demeritPoint;
    private String type;
    private String messageQualite;   // ← message acceptation/refus

    public DefectResponse(String id,
                          double longueurCm, double largeurCm,
                          double longueurInch, double largeurInch,
                          int demeritPoint,
                          String type,
                          String messageQualite) {
        this.id             = id;
        this.longueurCm     = longueurCm;
        this.largeurCm      = largeurCm;
        this.longueurInch   = longueurInch;
        this.largeurInch    = largeurInch;
        this.demeritPoint   = demeritPoint;
        this.type           = type;
        this.messageQualite = messageQualite;
    }

    public String getId()             { return id; }
    public double getLongueurCm()     { return longueurCm; }
    public double getLargeurCm()      { return largeurCm; }
    public double getLongueurInch()   { return longueurInch; }
    public double getLargeurInch()    { return largeurInch; }
    public int    getDemeritPoint()   { return demeritPoint; }
    public String getType()           { return type; }
    public String getMessageQualite() { return messageQualite; }
}