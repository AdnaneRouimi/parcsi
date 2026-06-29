package com.BAM.parcflow.recuperation;

import jakarta.validation.constraints.NotBlank;

public class LigneRecuperationDTO {

    private Integer id;


    @NotBlank(message = "Le numéro de série du matériel est obligatoire")
    private String serielId;

    // ── Champs enrichis automatiquement (lecture seule) ───────────

    private Integer materielId;

    private Integer modeleId;
    private String  modeleNom;
    private String  typeNom;


    private Integer siteSourceId;
    private String  siteSourceNom;

    /* Propriétaire actuel du matériel  */
    private Integer proprietaireId;
    private String  proprietaireNom;
    private String  proprietairePrenom;

    public LigneRecuperationDTO() {}

    public static LigneRecuperationDTO fromEntity(LigneRecuperation l) {
        LigneRecuperationDTO dto = new LigneRecuperationDTO();
        dto.setId(l.getId());

        if (l.getMateriel() != null) {
            dto.setMaterielId(l.getMateriel().getId());
            dto.setSerielId(l.getMateriel().getSerielId());

            if (l.getMateriel().getModele() != null) {
                dto.setModeleId(l.getMateriel().getModele().getId());
                dto.setModeleNom(l.getMateriel().getModele().getNom());
                dto.setTypeNom(l.getMateriel().getModele().getType() != null
                        ? l.getMateriel().getModele().getType().getNom() : null);
            }


            if (l.getMateriel().getSite() != null) {
                dto.setSiteSourceId(l.getMateriel().getSite().getId());
                dto.setSiteSourceNom(l.getMateriel().getSite().getNom());
            }

            if (l.getMateriel().getUtilisateur() != null) {
                dto.setProprietaireId(l.getMateriel().getUtilisateur().getId());
                dto.setProprietaireNom(l.getMateriel().getUtilisateur().getNom());
                dto.setProprietairePrenom(l.getMateriel().getUtilisateur().getPrenom());
            }
        }

        return dto;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                                          { return id; }
    public void setId(Integer id)                                   { this.id = id; }

    public String getSerielId()                                     { return serielId; }
    public void setSerielId(String serielId)                        { this.serielId = serielId; }

    public Integer getMaterielId()                                  { return materielId; }
    public void setMaterielId(Integer materielId)                   { this.materielId = materielId; }

    public Integer getModeleId()                                    { return modeleId; }
    public void setModeleId(Integer modeleId)                       { this.modeleId = modeleId; }

    public String getModeleNom()                                    { return modeleNom; }
    public void setModeleNom(String modeleNom)                      { this.modeleNom = modeleNom; }

    public String getTypeNom()                                      { return typeNom; }
    public void setTypeNom(String typeNom)                          { this.typeNom = typeNom; }

    public Integer getSiteSourceId()                                { return siteSourceId; }
    public void setSiteSourceId(Integer siteSourceId)               { this.siteSourceId = siteSourceId; }

    public String getSiteSourceNom()                                { return siteSourceNom; }
    public void setSiteSourceNom(String siteSourceNom)              { this.siteSourceNom = siteSourceNom; }

    public Integer getProprietaireId()                              { return proprietaireId; }
    public void setProprietaireId(Integer proprietaireId)           { this.proprietaireId = proprietaireId; }

    public String getProprietaireNom()                              { return proprietaireNom; }
    public void setProprietaireNom(String proprietaireNom)          { this.proprietaireNom = proprietaireNom; }

    public String getProprietairePrenom()                           { return proprietairePrenom; }
    public void setProprietairePrenom(String proprietairePrenom)    { this.proprietairePrenom = proprietairePrenom; }
}