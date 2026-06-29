package com.BAM.parcflow.commande;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class LigneCommandeDTO {

    private Integer id;

    @NotNull(message = "L'id du modèle est obligatoire")
    private Integer modeleId;
    private String  modeleNom;
    private String  typeNom;

    @NotNull(message = "La quantité est obligatoire")
    @Min(value = 1, message = "La quantité doit être au moins 1")
    private Integer qte;

    @NotNull(message = "Le type de source est obligatoire")
    private SourceType sourceType;

    private Integer siteId;
    private String  siteNom;

    private Integer fournisseurId;
    private String  fournisseurNom;

    /*
     Numéros de série affectés à cette ligne (chargés depuis materiel).
     */
    private List<String> serielIds;

    /*IDs des instances Materiel explicitement choisies par le gestionnaire
    lors de la création de la commande. Optionnel : si null ou vide, le stock
     */
    private List<Integer> materielIds;

    public LigneCommandeDTO() {}

    public static LigneCommandeDTO fromEntity(LigneCommande l) {
        LigneCommandeDTO dto = new LigneCommandeDTO();
        dto.setId(l.getId());
        dto.setQte(l.getQte());
        dto.setSourceType(l.getSourceType());

        if (l.getModele() != null) {
            dto.setModeleId(l.getModele().getId());
            dto.setModeleNom(l.getModele().getNom());
            if (l.getModele().getType() != null) {
                dto.setTypeNom(l.getModele().getType().getNom());
            }
        }
        if (l.getSite() != null) {
            dto.setSiteId(l.getSite().getId());
            dto.setSiteNom(l.getSite().getNom());
        }
        if (l.getFournisseur() != null) {
            dto.setFournisseurId(l.getFournisseur().getId());
            dto.setFournisseurNom(l.getFournisseur().getNom());
        }
        return dto;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                                  { return id; }
    public void setId(Integer id)                           { this.id = id; }

    public Integer getModeleId()                            { return modeleId; }
    public void setModeleId(Integer modeleId)               { this.modeleId = modeleId; }

    public String getModeleNom()                            { return modeleNom; }
    public void setModeleNom(String modeleNom)              { this.modeleNom = modeleNom; }

    public String getTypeNom()                              { return typeNom; }
    public void setTypeNom(String typeNom)                  { this.typeNom = typeNom; }

    public Integer getQte()                                 { return qte; }
    public void setQte(Integer qte)                         { this.qte = qte; }

    public SourceType getSourceType()                       { return sourceType; }
    public void setSourceType(SourceType sourceType)        { this.sourceType = sourceType; }

    public Integer getSiteId()                              { return siteId; }
    public void setSiteId(Integer siteId)                   { this.siteId = siteId; }

    public String getSiteNom()                              { return siteNom; }
    public void setSiteNom(String siteNom)                  { this.siteNom = siteNom; }

    public Integer getFournisseurId()                       { return fournisseurId; }
    public void setFournisseurId(Integer fournisseurId)     { this.fournisseurId = fournisseurId; }

    public String getFournisseurNom()                       { return fournisseurNom; }
    public void setFournisseurNom(String fournisseurNom)    { this.fournisseurNom = fournisseurNom; }

    public List<String> getSerielIds()                      { return serielIds; }
    public void setSerielIds(List<String> serielIds)        { this.serielIds = serielIds; }

    public List<Integer> getMaterielIds()                   { return materielIds; }
    public void setMaterielIds(List<Integer> materielIds)   { this.materielIds = materielIds; }
}