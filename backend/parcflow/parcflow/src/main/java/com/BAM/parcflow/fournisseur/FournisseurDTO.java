package com.BAM.parcflow.fournisseur;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class FournisseurDTO {

    private Integer id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 50, message = "Le nom doit contenir entre 2 et 50 caractères")
    private String nom;

    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public FournisseurDTO() {}

    public FournisseurDTO(Integer id, String nom, LocalDateTime dateCreation, LocalDateTime dateModification) {
        this.id = id;
        this.nom = nom;
        this.dateCreation = dateCreation;
        this.dateModification = dateModification;
    }

    public static FournisseurDTO fromEntity(Fournisseur f) {
        if (f == null) return null;
        return new FournisseurDTO(f.getId(), f.getNom(), f.getDateCreation(), f.getDateModification());
    }

    public Fournisseur toEntity() {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(this.id);
        fournisseur.setNom(this.nom);
        return fournisseur;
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