package com.BAM.parcflow.materiel;

public class ReceptionMaterielRequest {

    /** ID du Materiel sélectionné (obligatoire) */
    private Integer materielId;

    /** SerielId physique à assigner si l'instance n'en a pas encore */
    private String  serielId;

    /** Site de destination (auto si connu via commande) */
    private Integer siteDestinationId;

    private Integer utilisateurId;

    public ReceptionMaterielRequest() {}

    public Integer getMaterielId()                      { return materielId; }
    public void    setMaterielId(Integer materielId)    { this.materielId = materielId; }

    public String  getSerielId()                        { return serielId; }
    public void    setSerielId(String serielId)         { this.serielId = serielId; }

    public Integer getSiteDestinationId()               { return siteDestinationId; }
    public void    setSiteDestinationId(Integer id)     { this.siteDestinationId = id; }

    public Integer getUtilisateurId()                   { return utilisateurId; }
    public void    setUtilisateurId(Integer id)         { this.utilisateurId = id; }
}
