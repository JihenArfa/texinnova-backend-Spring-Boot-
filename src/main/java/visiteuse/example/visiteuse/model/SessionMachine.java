package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

// ✅ NOM FIXÉ une fois pour toutes : "sessions"
// Supprimer les collections "sessionMachine" et "sessions_machine" dans MongoDB
@Document(collection = "sessions")
public class SessionMachine {

    @Id
    private String id;

    private String sessionId;
    private String fournisseur;
    private String typeTissu;
    private String referenceTissu;
    private String couleur;
    private Double largeur;
    private String remarque;

    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;

    @Indexed
    private boolean archived = false;

    // ── Getters / Setters ──────────────────────────────────────────────
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getFournisseur() { return fournisseur; }
    public void setFournisseur(String fournisseur) { this.fournisseur = fournisseur; }

    public String getTypeTissu() { return typeTissu; }
    public void setTypeTissu(String typeTissu) { this.typeTissu = typeTissu; }

    public String getReferenceTissu() { return referenceTissu; }
    public void setReferenceTissu(String referenceTissu) { this.referenceTissu = referenceTissu; }

    public String getCouleur() { return couleur; }
    public void setCouleur(String couleur) { this.couleur = couleur; }

    public double getLargeur() { return largeur; }
    public void setLargeur(double largeur) { this.largeur = largeur; }

    public String getRemarque() { return remarque; }
    public void setRemarque(String remarque) { this.remarque = remarque; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
}