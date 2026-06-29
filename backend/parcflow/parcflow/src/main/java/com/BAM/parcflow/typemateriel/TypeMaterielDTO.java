package com.BAM.parcflow.typemateriel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class TypeMaterielDTO {

    private Integer id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String nom;

    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public TypeMaterielDTO() {}

    public TypeMaterielDTO(Integer id, String nom, LocalDateTime dateCreation, LocalDateTime dateModification) {
        this.id = id;
        this.nom = nom;
        this.dateCreation = dateCreation;
        this.dateModification = dateModification;
    }

    public static TypeMaterielDTO fromEntity(TypeMateriel t) {
        if (t == null) return null;
        return new TypeMaterielDTO(t.getId(), t.getNom(), t.getDateCreation(), t.getDateModification());
    }

    public TypeMateriel toEntity() {
        TypeMateriel type = new TypeMateriel();
        type.setId(this.id);
        type.setNom(this.nom);
        return type;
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