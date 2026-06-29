package com.BAM.parcflow.commande;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class CommandeDTO {

    private Integer id;

    private String numeroCommande;

    // ── Ticket source ──────────────────────────────────────────────

    private Integer ticketSm;

    // ── Infos ticket ──────────────────────────────────────────────
    private String ticketNumero;
    private String ticketTitre;

    // ── Smax ticket ──────────────────────────────────────────────

    private String  numeroTicketExterne;
    private boolean modeSmax = false;

    // ── Gestionnaire de parc ──────────────────────────────────────
    @NotNull(message = "L'id du gestionnaire est obligatoire")
    private Integer gestionnaireId;
    private String  gestionnaireNom;
    private String  gestionnairePrenom;

    // ── Correspondant de reception ──────────────────────────────────────
    private Integer correspondantReceptionId;
    private String  correspondantReceptionNom;
    private String  correspondantReceptionPrenom;


    private Integer siteDestinationId;
    private String  siteDestinationNom;

    // ── Statut & dates ────────────────────────────────────────────
    private StatutCommande statut;
    private LocalDate      dateCommande;
    private LocalDate      dateReception;

    @NotEmpty(message = "La commande doit contenir au moins une ligne")
    @Valid
    private List<LigneCommandeDTO> lignes;

    public CommandeDTO() {}

    public static CommandeDTO fromEntity(Commande c) {
        return fromEntity(c, null, null);
    }

    public static CommandeDTO fromEntity(Commande c, Integer siteId, Integer fournisseurId) {
        CommandeDTO dto = new CommandeDTO();
        dto.setId(c.getId());
        dto.setNumeroCommande(c.getNumeroCommande());
        dto.setTicketSm(c.getTicket() != null ? c.getTicket().getId() : null);
        dto.setNumeroTicketExterne(c.getNumeroTicketExterne());
        dto.setModeSmax(c.getNumeroTicketExterne() != null);
        dto.setStatut(c.getStatut());
        dto.setDateCommande(c.getDateCommande());
        dto.setDateReception(c.getDateReception());

        if (c.getTicket() != null) {
            dto.setTicketNumero(c.getTicket().getNumeroTicket());
            dto.setTicketTitre(c.getTicket().getTitre());
        } else if (c.getNumeroTicketExterne() != null) {
            dto.setTicketNumero(c.getNumeroTicketExterne());
            dto.setTicketTitre("Ticket SMAX");
        }
        dto.setNumeroTicketExterne(c.getNumeroTicketExterne());
        dto.setModeSmax(c.getNumeroTicketExterne() != null);

        if (c.getGestionnaire() != null) {
            dto.setGestionnaireId(c.getGestionnaire().getId());
            dto.setGestionnaireNom(c.getGestionnaire().getNom());
            dto.setGestionnairePrenom(c.getGestionnaire().getPrenom());
        }

        if (c.getCorrespondantReception() != null) {
            dto.setCorrespondantReceptionId(c.getCorrespondantReception().getId());
            dto.setCorrespondantReceptionNom(c.getCorrespondantReception().getNom());
            dto.setCorrespondantReceptionPrenom(c.getCorrespondantReception().getPrenom());
        }

        // [NOUVEAU] Site destination
        if (c.getSiteDestination() != null) {
            dto.setSiteDestinationId(c.getSiteDestination().getId());
            dto.setSiteDestinationNom(c.getSiteDestination().getNom());
        }

        if (c.getLignes() != null) {
            List<LigneCommande> lignesSource = c.getLignes();

            // Filtrage selon le demandeur
            if (siteId != null) {
                lignesSource = lignesSource.stream()
                        .filter(l -> l.getSite() != null && l.getSite().getId().equals(siteId))
                        .collect(Collectors.toList());
            } else if (fournisseurId != null) {
                lignesSource = lignesSource.stream()
                        .filter(l -> l.getFournisseur() != null
                                && l.getFournisseur().getId().equals(fournisseurId))
                        .collect(Collectors.toList());
            }

            dto.setLignes(lignesSource.stream()
                    .map(LigneCommandeDTO::fromEntity)
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public String getNumeroCommande()                   { return numeroCommande; }
    public void setNumeroCommande(String n)             { this.numeroCommande = n; }

    public Integer getTicketSm()                            { return ticketSm; }
    public void setTicketSm(Integer ticketSm)               { this.ticketSm = ticketSm; }

    public String getTicketNumero()                         { return ticketNumero; }
    public void setTicketNumero(String ticketNumero)        { this.ticketNumero = ticketNumero; }

    public String getTicketTitre()                          { return ticketTitre; }
    public void setTicketTitre(String ticketTitre)          { this.ticketTitre = ticketTitre; }

    public String getNumeroTicketExterne()                              { return numeroTicketExterne; }
    public void setNumeroTicketExterne(String numeroTicketExterne)      { this.numeroTicketExterne = numeroTicketExterne; }

    public boolean isModeSmax()                             { return modeSmax; }
    public void setModeSmax(boolean modeSmax)               { this.modeSmax = modeSmax; }

    public Integer getGestionnaireId()                      { return gestionnaireId; }
    public void setGestionnaireId(Integer gestionnaireId)   { this.gestionnaireId = gestionnaireId; }

    public String getGestionnaireNom()                      { return gestionnaireNom; }
    public void setGestionnaireNom(String n)                { this.gestionnaireNom = n; }

    public String getGestionnairePrenom()                   { return gestionnairePrenom; }
    public void setGestionnairePrenom(String p)             { this.gestionnairePrenom = p; }

    public Integer getCorrespondantReceptionId() {return correspondantReceptionId;}
    public void setCorrespondantReceptionId(Integer correspondantReceptionId) {this.correspondantReceptionId = correspondantReceptionId;}

    public String getCorrespondantReceptionNom() {return correspondantReceptionNom;}
    public void setCorrespondantReceptionNom(String correspondantReceptionNom) {this.correspondantReceptionNom = correspondantReceptionNom;}

    public String getCorrespondantReceptionPrenom() {return correspondantReceptionPrenom;}
    public void setCorrespondantReceptionPrenom(String correspondantReceptionPrenom) {this.correspondantReceptionPrenom = correspondantReceptionPrenom;}

    public Integer getSiteDestinationId()                               { return siteDestinationId; }
    public void setSiteDestinationId(Integer siteDestinationId)         { this.siteDestinationId = siteDestinationId; }

    public String getSiteDestinationNom()                               { return siteDestinationNom; }
    public void setSiteDestinationNom(String siteDestinationNom)        { this.siteDestinationNom = siteDestinationNom; }

    public StatutCommande getStatut()                       { return statut; }
    public void setStatut(StatutCommande statut)            { this.statut = statut; }

    public LocalDate getDateCommande()                      { return dateCommande; }
    public void setDateCommande(LocalDate dateCommande)     { this.dateCommande = dateCommande; }

    public LocalDate getDateReception()                     { return dateReception; }
    public void setDateReception(LocalDate dateReception)   { this.dateReception = dateReception; }

    public List<LigneCommandeDTO> getLignes()               { return lignes; }
    public void setLignes(List<LigneCommandeDTO> lignes)    { this.lignes = lignes; }
}