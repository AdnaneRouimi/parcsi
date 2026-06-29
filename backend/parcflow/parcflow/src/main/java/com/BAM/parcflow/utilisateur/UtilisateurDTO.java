package com.BAM.parcflow.utilisateur;

import com.BAM.parcflow.site.Site;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class UtilisateurDTO {

    private Integer id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 50)
    private String nom;

    @NotBlank(message = "Le prenom est obligatoire")
    @Size(min = 2, max = 50)
    private String prenom;

    @NotBlank(message = "L'email est obligatoire")
    @Email
    @Size(max = 100)
    private String email;

    @NotNull(message = "Le rôle est obligatoire")
    private Role role;



    private CompteStatut statut = CompteStatut.INACTIF;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Size(min = 6, message = "6 caractères minimum")
    private String password;

    // ── Fournisseur (Prestataire) ─────────────────────────────────
    private Integer fournisseurId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String fournisseurNom;

    // ── Site unique (Demandeur) ───────────────────────────────────
    private Integer siteId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String siteNom;



    private MiniRole miniRole = MiniRole.Standard;


    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public UtilisateurDTO() {}

    // ── fromEntity ────────────────────────────────────────────────

    public static UtilisateurDTO fromEntity(Utilisateur u) {
        if (u == null) return null;

        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setId(u.getId());
        dto.setNom(u.getNom());
        dto.setPrenom(u.getPrenom());
        dto.setEmail(u.getEmail());
        dto.setRole(u.getRole());
        dto.setStatut(u.getStatut());
        dto.setMiniRole(u.getMiniRole() != null ? u.getMiniRole() : MiniRole.Standard);
        dto.setDateCreation(u.getDateCreation());
        dto.setDateModification(u.getDateModification());

        // Fournisseur
        if (u.getFournisseur() != null) {
            dto.setFournisseurId(u.getFournisseur().getId());
            dto.setFournisseurNom(u.getFournisseur().getNom());
        }

        // Site unique (Demandeur/correspondant)
        if (u.getSite() != null) {
            dto.setSiteId(u.getSite().getId());
            dto.setSiteNom(u.getSite().getNom());
        }


        return dto;
    }

    // ── toEntity ─────────────────────────────────────────────────

    public Utilisateur toEntity() {
        Utilisateur u = new Utilisateur();
        u.setId(this.id);
        u.setNom(this.nom);
        u.setPrenom(this.prenom);
        u.setEmail(this.email);
        u.setPassword(this.password);
        u.setRole(this.role);
        u.setStatut(this.statut != null ? this.statut : CompteStatut.INACTIF);
        u.setMiniRole(this.miniRole != null ? this.miniRole : MiniRole.Standard);

        if (this.role == Role.Gestionnaire_parc) {
            u.setMiniRole(this.miniRole != null ? this.miniRole : MiniRole.Standard);
        } else {
            u.setMiniRole(MiniRole.Standard);
        }
        return u;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public String getNom()                              { return nom; }
    public void setNom(String nom)                      { this.nom = nom; }

    public String getPrenom()                           { return prenom; }
    public void setPrenom(String prenom)                { this.prenom = prenom; }

    public String getEmail()                            { return email; }
    public void setEmail(String email)                  { this.email = email; }

    public Role getRole()                               { return role; }
    public void setRole(Role role)                      { this.role = role; }

    public CompteStatut getStatut()                     { return statut; }
    public void setStatut(CompteStatut statut)          { this.statut = statut; }

    public String getPassword()                         { return password; }
    public void setPassword(String password)            { this.password = password; }

    public Integer getFournisseurId()                   { return fournisseurId; }
    public void setFournisseurId(Integer fournisseurId) { this.fournisseurId = fournisseurId; }

    public String getFournisseurNom()                   { return fournisseurNom; }
    public void setFournisseurNom(String n)             { this.fournisseurNom = n; }

    public Integer getSiteId()                          { return siteId; }
    public void setSiteId(Integer siteId)               { this.siteId = siteId; }

    public String getSiteNom()                          { return siteNom; }
    public void setSiteNom(String siteNom)              { this.siteNom = siteNom; }


    public MiniRole getMiniRole() {
        return miniRole;
    }

    public void setMiniRole(MiniRole miniRole) {
        this.miniRole = miniRole;
    }

    public LocalDateTime getDateCreation()              { return dateCreation; }
    public void setDateCreation(LocalDateTime d)        { this.dateCreation = d; }

    public LocalDateTime getDateModification()          { return dateModification; }
    public void setDateModification(LocalDateTime d)    { this.dateModification = d; }

    @Override
    public String toString() {
        return "UtilisateurDTO{id=" + id + ", email='" + email + "', role=" + role + "}";
    }
}