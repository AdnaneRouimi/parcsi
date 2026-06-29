package com.BAM.parcflow.materiel;

import java.time.LocalDateTime;

public class MaterielDTO {

    private Integer id;
    private String  serielId;           

    private Integer modeleId;
    private String  modeleNom;
    private String  typeNom;

    private StatutMateriel statut;

    private Integer stockId;

    private Integer siteId;
    private String  siteNom;

    private String stockFournisseurNom;

    private Integer utilisateurId;
    private String  utilisateurNom;
    private String  utilisateurPrenom;

    private Integer ligneCommandeId;

    private LocalDateTime dateCreation;
    private LocalDateTime dateMiseEnService;
    private LocalDateTime dateReforme;

    public MaterielDTO() {}

    // ── fromEntity ────────────────────────────────────────────────

    public static MaterielDTO fromEntity(Materiel m) {
        if (m == null) return null;
        MaterielDTO dto = new MaterielDTO();
        dto.setId(m.getId());
        dto.setSerielId(m.getSerielId());
        dto.setStatut(m.getStatut());
        dto.setDateCreation(m.getDateCreation());
        dto.setDateMiseEnService(m.getDateMiseEnService());
        dto.setDateReforme(m.getDateReforme());

        if (m.getModele() != null) {
            dto.setModeleId(m.getModele().getId());
            dto.setModeleNom(m.getModele().getNom());
            dto.setTypeNom(m.getModele().getType() != null
                    ? m.getModele().getType().getNom() : null);
        }
        if (m.getStock() != null) {
            dto.setStockId(m.getStock().getId());
        }
        if (m.getSite() != null) {
            dto.setSiteId(m.getSite().getId());
            dto.setSiteNom(m.getSite().getNom());
        }
        if (m.getStock() != null && m.getStock().getFournisseur() != null) {
            dto.setStockFournisseurNom(m.getStock().getFournisseur().getNom());
        }
        if (m.getUtilisateur() != null) {
            dto.setUtilisateurId(m.getUtilisateur().getId());
            dto.setUtilisateurNom(m.getUtilisateur().getNom());
            dto.setUtilisateurPrenom(m.getUtilisateur().getPrenom());
        }
        if (m.getLigneCommande() != null) {
            dto.setLigneCommandeId(m.getLigneCommande().getId());
        }
        return dto;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                                  { return id; }
    public void setId(Integer id)                           { this.id = id; }

    public String getSerielId()                             { return serielId; }
    public void setSerielId(String serielId)                { this.serielId = serielId; }

    public Integer getModeleId()                            { return modeleId; }
    public void setModeleId(Integer modeleId)               { this.modeleId = modeleId; }

    public String getModeleNom()                            { return modeleNom; }
    public void setModeleNom(String modeleNom)              { this.modeleNom = modeleNom; }

    public String getTypeNom()                              { return typeNom; }
    public void setTypeNom(String typeNom)                  { this.typeNom = typeNom; }

    public StatutMateriel getStatut()                       { return statut; }
    public void setStatut(StatutMateriel statut)            { this.statut = statut; }

    public Integer getStockId()                             { return stockId; }
    public void setStockId(Integer stockId)                 { this.stockId = stockId; }

    public Integer getSiteId()                              { return siteId; }
    public void setSiteId(Integer siteId)                   { this.siteId = siteId; }

    public String getSiteNom()                              { return siteNom; }
    public void setSiteNom(String siteNom)                  { this.siteNom = siteNom; }

    public String getStockFournisseurNom() {
        return stockFournisseurNom;
    }

    public void setStockFournisseurNom(String stockFournisseurNom) {
        this.stockFournisseurNom = stockFournisseurNom;
    }

    public Integer getUtilisateurId()                       { return utilisateurId; }
    public void setUtilisateurId(Integer utilisateurId)     { this.utilisateurId = utilisateurId; }

    public String getUtilisateurNom()                       { return utilisateurNom; }
    public void setUtilisateurNom(String utilisateurNom)    { this.utilisateurNom = utilisateurNom; }

    public String getUtilisateurPrenom()                    { return utilisateurPrenom; }
    public void setUtilisateurPrenom(String p)              { this.utilisateurPrenom = p; }

    public Integer getLigneCommandeId()                     { return ligneCommandeId; }
    public void setLigneCommandeId(Integer ligneCommandeId) { this.ligneCommandeId = ligneCommandeId; }

    public LocalDateTime getDateCreation()                  { return dateCreation; }
    public void setDateCreation(LocalDateTime d)            { this.dateCreation = d; }

    public LocalDateTime getDateMiseEnService()             { return dateMiseEnService; }
    public void setDateMiseEnService(LocalDateTime d)       { this.dateMiseEnService = d; }

    public LocalDateTime getDateReforme()                   { return dateReforme; }
    public void setDateReforme(LocalDateTime d)             { this.dateReforme = d; }
}