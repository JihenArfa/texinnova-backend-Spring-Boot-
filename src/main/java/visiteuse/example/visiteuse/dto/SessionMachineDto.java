package visiteuse.example.visiteuse.dto;

import visiteuse.example.visiteuse.model.SessionMachine;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SessionMachineDto {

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
    private boolean archived;
    // ✅ champ String pour le frontend
    private String dateFinStr;
    private String dateDebutStr;

    public SessionMachine toModel() {
        SessionMachine model = new SessionMachine();
        model.setFournisseur(this.fournisseur);
        model.setTypeTissu(this.typeTissu);
        model.setReferenceTissu(this.referenceTissu);
        model.setCouleur(this.couleur);
        if (this.largeur != null) model.setLargeur(this.largeur);
        model.setRemarque(this.remarque);
        return model;
    }

    public static SessionMachineDto fromModel(SessionMachine model) {
        SessionMachineDto dto = new SessionMachineDto();
        dto.setId(model.getId());
        dto.setSessionId(model.getId());
        dto.setFournisseur(model.getFournisseur());
        dto.setTypeTissu(model.getTypeTissu());
        dto.setReferenceTissu(model.getReferenceTissu());
        dto.setCouleur(model.getCouleur());
        dto.setLargeur(model.getLargeur());
        dto.setRemarque(model.getRemarque());
        dto.setDateDebut(model.getDateDebut());
        dto.setDateFin(model.getDateFin());
        dto.setArchived(model.isArchived());

        // ✅ Convertir en String ISO pour le frontend
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
        dto.setDateDebutStr(model.getDateDebut() != null
                ? model.getDateDebut().format(fmt) : null);
        dto.setDateFinStr(model.getDateFin() != null
                ? model.getDateFin().format(fmt) : null);

        return dto;
    }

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

    public Double getLargeur() { return largeur; }
    public void setLargeur(Double largeur) { this.largeur = largeur; }

    public String getRemarque() { return remarque; }
    public void setRemarque(String remarque) { this.remarque = remarque; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }

    public String getDateFinStr() { return dateFinStr; }
    public void setDateFinStr(String dateFinStr) { this.dateFinStr = dateFinStr; }

    public String getDateDebutStr() { return dateDebutStr; }
    public void setDateDebutStr(String dateDebutStr) { this.dateDebutStr = dateDebutStr; }
}