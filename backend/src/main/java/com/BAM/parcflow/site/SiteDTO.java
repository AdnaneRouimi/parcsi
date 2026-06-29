package com.BAM.parcflow.site;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class SiteDTO {

    private Integer id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 50, message = "Le nom doit contenir entre 2 et 50 caractères")
    private String nom;

    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public SiteDTO() {}

    public SiteDTO(Integer id, String nom, LocalDateTime dateCreation, LocalDateTime dateModification) {
        this.id = id;
        this.nom = nom;
        this.dateCreation = dateCreation;
        this.dateModification = dateModification;
    }

    public static SiteDTO fromEntity(Site s) {
        if (s == null) return null;
        return new SiteDTO(s.getId(), s.getNom(), s.getDateCreation(), s.getDateModification());
    }

    public Site toEntity() {
        Site site = new Site();
        site.setId(this.id);
        site.setNom(this.nom);
        return site;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }
}