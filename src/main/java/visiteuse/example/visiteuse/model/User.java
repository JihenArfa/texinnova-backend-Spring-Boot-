package visiteuse.example.visiteuse.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public class User {

    @Id
    private String id;
    private boolean googleUser = false;
    private String picture;
    private String nom;
    private String prenom;
    private String email;
    private String password;

    private String pays;
    private String numero;
    private String adresse;

    private String role;

    private boolean enabled;
    private boolean deleted = false;

    private String resetPasswordCode;
    private long resetPasswordExpire;

    // ===================== GETTERS =====================
    public boolean isGoogleUser() {
        return googleUser;
    }

    public void setGoogleUser(boolean googleUser) {
        this.googleUser = googleUser;
    }

    public String getPicture() {
        return picture;
    }

    public void setPicture(String picture) {
        this.picture = picture;
    }
    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getPays() {
        return pays;
    }

    public String getNumero() {
        return numero;
    }

    public String getAdresse() {
        return adresse;
    }

    public String getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public String getResetPasswordCode() {
        return resetPasswordCode;
    }

    public long getResetPasswordExpire() {
        return resetPasswordExpire;
    }

    // ===================== SETTERS =====================

    public void setId(String id) {
        this.id = id;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setPays(String pays) {
        this.pays = pays;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public void setRole(String role) {
        this.role = role;
    }


    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public void setResetPasswordCode(String resetPasswordCode) {
        this.resetPasswordCode = resetPasswordCode;
    }

    public void setResetPasswordExpire(long resetPasswordExpire) {
        this.resetPasswordExpire = resetPasswordExpire;
    }
}