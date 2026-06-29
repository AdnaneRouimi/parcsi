package com.BAM.parcflow.stock;

import com.BAM.parcflow.materiel.MaterielDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class StockDTO {

    private Integer id;

    @NotNull(message = "Le modèle est obligatoire")
    private Integer modeleId;

    private String modeleNom;
    private String typeNom;

    @NotNull(message = "La quantité est obligatoire")
    @Min(value = 0, message = "La quantité ne peut pas être négative")
    private Integer qte;

    @JsonProperty("qteReservee")
    private Integer qteReservee;

    @JsonProperty("qteDisponible")
    private Integer qteDisponible;

    private List<MaterielDTO> materiels;

    private Integer sourceId;
    private String sourceNom;

    private Integer fournisseurId;
    private String fournisseurNom;

    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    /** SerielIds optionnels à saisir lors de la création du stock */
    private java.util.List<String> serielIds;

    public StockDTO() {}

    public StockDTO(Integer id, Integer modeleId, String modeleNom, String typeNom,
                    Integer qte, Integer qteReservee, Integer qteDisponible,
                    Integer sourceId, String sourceNom,
                    Integer fournisseurId, String fournisseurNom,
                    LocalDateTime dateCreation, LocalDateTime dateModification) {
        this.id = id;
        this.modeleId = modeleId;
        this.modeleNom = modeleNom;
        this.typeNom = typeNom;
        this.qte = qte;
        this.qteReservee = qteReservee;
        this.qteDisponible = qteDisponible;
        this.sourceId = sourceId;
        this.sourceNom = sourceNom;
        this.fournisseurId = fournisseurId;
        this.fournisseurNom = fournisseurNom;
        this.dateCreation = dateCreation;
        this.dateModification = dateModification;
    }

    public static StockDTO fromEntity(Stock s) {
        if (s == null) return null;

        Integer modeleId = s.getModele() != null ? s.getModele().getId() : null;
        String modeleNom = s.getModele() != null ? s.getModele().getNom() : null;
        String typeNom = (s.getModele() != null && s.getModele().getType() != null)
                ? s.getModele().getType().getNom() : null;

        Integer sourceId = s.getSite() != null ? s.getSite().getId() : null;
        String sourceNom = s.getSite() != null ? s.getSite().getNom() : null;

        Integer fournisseurId = s.getFournisseur() != null ? s.getFournisseur().getId() : null;
        String fournisseurNom = s.getFournisseur() != null ? s.getFournisseur().getNom() : null;

        StockDTO dto = new StockDTO(s.getId(), modeleId, modeleNom, typeNom, s.getQte(),
                s.getQteReservee(), s.getQteDisponible(),
                sourceId, sourceNom, fournisseurId, fournisseurNom,
                s.getDateCreation(), s.getDateModification());

        dto.setMateriels(
                s.getMateriels() != null
                        ? s.getMateriels().stream()
                        .map(MaterielDTO::fromEntity)
                        .collect(Collectors.toList())
                        : List.of()
        );

        return dto;
    }

    public Stock toEntity() {
        Stock stock = new Stock();
        stock.setId(this.id);
        stock.setQte(this.qte);
        return stock;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getModeleId() { return modeleId; }
    public void setModeleId(Integer modeleId) { this.modeleId = modeleId; }

    public String getModeleNom() { return modeleNom; }
    public void setModeleNom(String modeleNom) { this.modeleNom = modeleNom; }

    public String getTypeNom() { return typeNom; }
    public void setTypeNom(String typeNom) { this.typeNom = typeNom; }

    public Integer getQte() { return qte; }
    public void setQte(Integer qte) { this.qte = qte; }

    public Integer getQteReservee() { return qteReservee; }
    public void setQteReservee(Integer qteReservee) { this.qteReservee = qteReservee; }

    public Integer getQteDisponible() { return qteDisponible; }
    public void setQteDisponible(Integer qteDisponible) { this.qteDisponible = qteDisponible; }

    public List<MaterielDTO> getMateriels()               { return materiels; }
    public void setMateriels(List<MaterielDTO> materiels) { this.materiels = materiels; }

    public Integer getSourceId() { return sourceId; }
    public void setSourceId(Integer sourceId) { this.sourceId = sourceId; }

    public String getSourceNom() { return sourceNom; }
    public void setSourceNom(String sourceNom) { this.sourceNom = sourceNom; }

    public Integer getFournisseurId() { return fournisseurId; }
    public void setFournisseurId(Integer fournisseurId) { this.fournisseurId = fournisseurId; }

    public String getFournisseurNom() { return fournisseurNom; }
    public void setFournisseurNom(String fournisseurNom) { this.fournisseurNom = fournisseurNom; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }

    public java.util.List<String> getSerielIds()                    { return serielIds; }
    public void setSerielIds(java.util.List<String> serielIds)      { this.serielIds = serielIds; }
}