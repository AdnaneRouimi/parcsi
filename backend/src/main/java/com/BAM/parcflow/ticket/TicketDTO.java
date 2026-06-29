package com.BAM.parcflow.ticket;

import com.BAM.parcflow.recuperation.TypeRecuperation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class TicketDTO {

    private Integer id;
    private String numeroTicket;

    // Demandeur
    @NotNull(message = "L'id du demandeur est obligatoire")
    private Integer demandeurId;
    private String demandeurNom;
    private String demandeurPrenom;

    @NotNull(message = "Le type est obligatoire")
    private TypeTicket type;

    @NotBlank(message = "Le titre est obligatoire")
    @Size(min = 5, max = 100, message = "Le titre doit contenir entre 5 et 100 caractères")
    private String titre;

    @NotBlank(message = "La description est obligatoire")
    private String description;

    @NotNull(message = "La priorité est obligatoire")
    private PrioriteTicket priorite;

    private StatutTicket statut;

    // Correspondant assigné (type=incident uniquement)
    private Integer correspondantId;
    private String correspondantNom;
    private String correspondantPrenom;

    // Gestionnaire assigné
    private Integer gestionnaireId;
    private String gestionnaireNom;
    private String gestionnairePrenom;

    // Commentaire correspondant lors vérification
    private String commentaireCorrespondant;

    /*
     Sous-type de récupération — obligatoire si type=recuperation
      DEPLACEMENT  → siteDestination obligatoire
      RETOUR_STOCK → siteDestination null (destination automatique)
     */
    private TypeRecuperation typeRecuperation;

    /*
      Site destination — obligatoire pour commande, incident et récupération DEPLACEMENT.
      Null pour récupération RETOUR_STOCK.
     */
    private String siteDestination;

    private LocalDateTime dateCreation;
    private LocalDateTime dateTraitement;
    private LocalDateTime dateCloture;

    public TicketDTO() {}

    // ==================== fromEntity ====================

    public static TicketDTO fromEntity(TicketSM ticket) {
        if (ticket == null) return null;
        TicketDTO dto = new TicketDTO();
        dto.setId(ticket.getId());
        dto.setNumeroTicket(ticket.getNumeroTicket());
        dto.setType(ticket.getType());
        dto.setTitre(ticket.getTitre());
        dto.setDescription(ticket.getDescription());
        dto.setPriorite(ticket.getPriorite());
        dto.setStatut(ticket.getStatut());
        dto.setCommentaireCorrespondant(ticket.getCommentaireCorrespondant());
        dto.setTypeRecuperation(ticket.getTypeRecuperation());
        dto.setSiteDestination(ticket.getSiteDestination());
        dto.setDateCreation(ticket.getDateCreation());
        dto.setDateTraitement(ticket.getDateTraitement());
        dto.setDateCloture(ticket.getDateCloture());

        if (ticket.getDemandeur() != null) {
            dto.setDemandeurId(ticket.getDemandeur().getId());
            dto.setDemandeurNom(ticket.getDemandeur().getNom());
            dto.setDemandeurPrenom(ticket.getDemandeur().getPrenom());
        }
        if (ticket.getCorrespondant() != null) {
            dto.setCorrespondantId(ticket.getCorrespondant().getId());
            dto.setCorrespondantNom(ticket.getCorrespondant().getNom());
            dto.setCorrespondantPrenom(ticket.getCorrespondant().getPrenom());
        }
        if (ticket.getGestionnaire() != null) {
            dto.setGestionnaireId(ticket.getGestionnaire().getId());
            dto.setGestionnaireNom(ticket.getGestionnaire().getNom());
            dto.setGestionnairePrenom(ticket.getGestionnaire().getPrenom());
        }
        return dto;
    }

    // ==================== Getters / Setters ====================

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNumeroTicket() { return numeroTicket; }
    public void setNumeroTicket(String numeroTicket) { this.numeroTicket = numeroTicket; }

    public Integer getDemandeurId() { return demandeurId; }
    public void setDemandeurId(Integer demandeurId) { this.demandeurId = demandeurId; }

    public String getDemandeurNom() { return demandeurNom; }
    public void setDemandeurNom(String demandeurNom) { this.demandeurNom = demandeurNom; }

    public String getDemandeurPrenom() { return demandeurPrenom; }
    public void setDemandeurPrenom(String demandeurPrenom) { this.demandeurPrenom = demandeurPrenom; }

    public TypeTicket getType() { return type; }
    public void setType(TypeTicket type) { this.type = type; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public PrioriteTicket getPriorite() { return priorite; }
    public void setPriorite(PrioriteTicket priorite) { this.priorite = priorite; }

    public StatutTicket getStatut() { return statut; }
    public void setStatut(StatutTicket statut) { this.statut = statut; }

    public Integer getCorrespondantId() { return correspondantId; }
    public void setCorrespondantId(Integer correspondantId) { this.correspondantId = correspondantId; }

    public String getCorrespondantNom() { return correspondantNom; }
    public void setCorrespondantNom(String correspondantNom) { this.correspondantNom = correspondantNom; }

    public String getCorrespondantPrenom() { return correspondantPrenom; }
    public void setCorrespondantPrenom(String correspondantPrenom) { this.correspondantPrenom = correspondantPrenom; }

    public Integer getGestionnaireId() { return gestionnaireId; }
    public void setGestionnaireId(Integer gestionnaireId) { this.gestionnaireId = gestionnaireId; }

    public String getGestionnaireNom() { return gestionnaireNom; }
    public void setGestionnaireNom(String gestionnaireNom) { this.gestionnaireNom = gestionnaireNom; }

    public String getGestionnairePrenom() { return gestionnairePrenom; }
    public void setGestionnairePrenom(String gestionnairePrenom) { this.gestionnairePrenom = gestionnairePrenom; }

    public String getCommentaireCorrespondant() { return commentaireCorrespondant; }
    public void setCommentaireCorrespondant(String commentaireCorrespondant) { this.commentaireCorrespondant = commentaireCorrespondant; }

    public TypeRecuperation getTypeRecuperation() { return typeRecuperation; }
    public void setTypeRecuperation(TypeRecuperation typeRecuperation) { this.typeRecuperation = typeRecuperation; }

    public String getSiteDestination() { return siteDestination; }
    public void setSiteDestination(String siteDestination) { this.siteDestination = siteDestination; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateTraitement() { return dateTraitement; }
    public void setDateTraitement(LocalDateTime dateTraitement) { this.dateTraitement = dateTraitement; }

    public LocalDateTime getDateCloture() { return dateCloture; }
    public void setDateCloture(LocalDateTime dateCloture) { this.dateCloture = dateCloture; }
}