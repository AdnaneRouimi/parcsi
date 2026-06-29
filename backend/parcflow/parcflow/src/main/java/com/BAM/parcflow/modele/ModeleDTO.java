package com.BAM.parcflow.modele;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class ModeleDTO {

    private Integer id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String nom;

    @NotNull(message = "Le type de matériel est obligatoire")
    private Integer typeId;

    private String typeNom;

    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public ModeleDTO() {}

    public ModeleDTO(Integer id, String nom, Integer typeId, String typeNom,
                     LocalDateTime dateCreation, LocalDateTime dateModification) {
        this.id = id;
        this.nom = nom;
        this.typeId = typeId;
        this.typeNom = typeNom;
        this.dateCreation = dateCreation;
        this.dateModification = dateModification;
    }

    public static ModeleDTO fromEntity(Modele m) {
        if (m == null) return null;
        Integer typeId = m.getType() != null ? m.getType().getId() : null;
        String typeNom = m.getType() != null ? m.getType().getNom() : null;
        return new ModeleDTO(m.getId(), m.getNom(), typeId, typeNom,
                m.getDateCreation(), m.getDateModification());
    }

    public Modele toEntity() {
        Modele modele = new Modele();
        modele.setId(this.id);
        modele.setNom(this.nom);
        return modele;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public Integer getTypeId() { return typeId; }
    public void setTypeId(Integer typeId) { this.typeId = typeId; }

    public String getTypeNom() { return typeNom; }
    public void setTypeNom(String typeNom) { this.typeNom = typeNom; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }
}