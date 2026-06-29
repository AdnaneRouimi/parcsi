package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.materiel.Materiel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class RecuperationDTO {

    private Integer id;
    private String  numeroRecuperation;



    // ── Type ──────────────────────────────────────────────────────

    private TypeRecuperation typeRecuperation = TypeRecuperation.DEPLACEMENT;

    // ── Ticket source ─────────────────────────────────────────────

    private Integer ticketSm;
    private String  ticketNumero;
    private String  ticketTitre;
    private String  numeroTicketExterne;
    private boolean modeSmax = false;

    // ── Gestionnaire ──────────────────────────────────────────────

    @NotNull(message = "L'id du gestionnaire est obligatoire")
    private Integer gestionnaireId;
    private String  gestionnaireNom;
    private String  gestionnairePrenom;

    // ── Correspondant réception ───────────────────────────────────

    private Integer correspondantReceptionId;
    private String  correspondantReceptionNom;
    private String  correspondantReceptionPrenom;

    // ── Destination (DEPLACEMENT uniquement) ──────────────────────

    /*
      Obligatoire seulement pour DEPLACEMENT.
     */
    private Integer siteDestinationId;
    private String  siteDestinationNom;

    // ── Statut & dates ────────────────────────────────────────────

    private StatutRecuperation statut;
    private LocalDate          dateRecuperation;
    private LocalDate          dateReception;

    // ── Lignes ────────────────────────────────────────────────────

    @NotEmpty(message = "La récupération doit contenir au moins une ligne")
    @Valid
    private List<LigneRecuperationDTO> lignes;

    public RecuperationDTO() {}

    // ── Factory ───────────────────────────────────────────────────

    public static RecuperationDTO fromEntity(Recuperation r) {
        RecuperationDTO dto = new RecuperationDTO();
        dto.setId(r.getId());
        dto.setNumeroRecuperation(r.getNumeroRecuperation());
        dto.setTypeRecuperation(r.getTypeRecuperation());
        dto.setNumeroTicketExterne(r.getNumeroTicketExterne());
        dto.setModeSmax(r.getNumeroTicketExterne() != null);
        dto.setStatut(r.getStatut());
        dto.setDateRecuperation(r.getDateRecuperation());
        dto.setDateReception(r.getDateReception());

        if (r.getTicket() != null) {
            dto.setTicketSm(r.getTicket().getId());
            dto.setTicketNumero(r.getTicket().getNumeroTicket());
            dto.setTicketTitre(r.getTicket().getTitre());
        } else if (r.getNumeroTicketExterne() != null) {
            dto.setTicketNumero(r.getNumeroTicketExterne());
            dto.setTicketTitre("Ticket SMAX");
        }

        if (r.getGestionnaire() != null) {
            dto.setGestionnaireId(r.getGestionnaire().getId());
            dto.setGestionnaireNom(r.getGestionnaire().getNom());
            dto.setGestionnairePrenom(r.getGestionnaire().getPrenom());
        }

        if (r.getCorrespondantReception() != null) {
            dto.setCorrespondantReceptionId(r.getCorrespondantReception().getId());
            dto.setCorrespondantReceptionNom(r.getCorrespondantReception().getNom());
            dto.setCorrespondantReceptionPrenom(r.getCorrespondantReception().getPrenom());
        }

        // siteDestination peuplé uniquement pour DEPLACEMENT
        if (r.getSiteDestination() != null) {
            dto.setSiteDestinationId(r.getSiteDestination().getId());
            dto.setSiteDestinationNom(r.getSiteDestination().getNom());
        }

        if (r.getLignes() != null) {
            dto.setLignes(r.getLignes().stream()
                    .map(LigneRecuperationDTO::fromEntity)
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                                              { return id; }
    public void setId(Integer id)                                       { this.id = id; }

    public String getNumeroRecuperation()                               { return numeroRecuperation; }
    public void setNumeroRecuperation(String n)                         { this.numeroRecuperation = n; }


    public TypeRecuperation getTypeRecuperation()                       { return typeRecuperation; }
    public void setTypeRecuperation(TypeRecuperation t)                 { this.typeRecuperation = t; }

    public Integer getTicketSm()                                        { return ticketSm; }
    public void setTicketSm(Integer ticketSm)                           { this.ticketSm = ticketSm; }

    public String getTicketNumero()                                     { return ticketNumero; }
    public void setTicketNumero(String ticketNumero)                    { this.ticketNumero = ticketNumero; }

    public String getTicketTitre()                                      { return ticketTitre; }
    public void setTicketTitre(String ticketTitre)                      { this.ticketTitre = ticketTitre; }

    public String getNumeroTicketExterne()                              { return numeroTicketExterne; }
    public void setNumeroTicketExterne(String n)                        { this.numeroTicketExterne = n; }

    public boolean isModeSmax()                                         { return modeSmax; }
    public void setModeSmax(boolean modeSmax)                           { this.modeSmax = modeSmax; }

    public Integer getGestionnaireId()                                  { return gestionnaireId; }
    public void setGestionnaireId(Integer gestionnaireId)               { this.gestionnaireId = gestionnaireId; }

    public String getGestionnaireNom()                                  { return gestionnaireNom; }
    public void setGestionnaireNom(String n)                            { this.gestionnaireNom = n; }

    public String getGestionnairePrenom()                               { return gestionnairePrenom; }
    public void setGestionnairePrenom(String p)                         { this.gestionnairePrenom = p; }

    public Integer getCorrespondantReceptionId()                        { return correspondantReceptionId; }
    public void setCorrespondantReceptionId(Integer id)                 { this.correspondantReceptionId = id; }

    public String getCorrespondantReceptionNom()                        { return correspondantReceptionNom; }
    public void setCorrespondantReceptionNom(String n)                  { this.correspondantReceptionNom = n; }

    public String getCorrespondantReceptionPrenom()                     { return correspondantReceptionPrenom; }
    public void setCorrespondantReceptionPrenom(String p)               { this.correspondantReceptionPrenom = p; }

    public Integer getSiteDestinationId()                               { return siteDestinationId; }
    public void setSiteDestinationId(Integer id)                        { this.siteDestinationId = id; }

    public String getSiteDestinationNom()                               { return siteDestinationNom; }
    public void setSiteDestinationNom(String n)                         { this.siteDestinationNom = n; }

    public StatutRecuperation getStatut()                               { return statut; }
    public void setStatut(StatutRecuperation statut)                    { this.statut = statut; }

    public LocalDate getDateRecuperation()                              { return dateRecuperation; }
    public void setDateRecuperation(LocalDate d)                        { this.dateRecuperation = d; }

    public LocalDate getDateReception()                                 { return dateReception; }
    public void setDateReception(LocalDate d)                           { this.dateReception = d; }

    public List<LigneRecuperationDTO> getLignes()                       { return lignes; }
    public void setLignes(List<LigneRecuperationDTO> lignes)            { this.lignes = lignes; }




    public static RecuperationDTO fromEntityForFournisseur(Recuperation r, Integer fournisseurId) {
        RecuperationDTO dto = fromEntity(r);
        dto.setLignes(
                r.getLignes().stream()
                        .filter(l -> l.getMateriel().getStock() != null
                                && l.getMateriel().getStock().getFournisseur() != null
                                && l.getMateriel().getStock().getFournisseur().getId().equals(fournisseurId))
                        .map(LigneRecuperationDTO::fromEntity)
                        .collect(Collectors.toList())
        );
        return dto;
    }




    public static RecuperationDTO fromEntityForSiteDestination(Recuperation r, Integer siteId) {
        RecuperationDTO dto = fromEntity(r);
        dto.setLignes(
                r.getLignes().stream()
                        .filter(l -> {
                            Materiel mat = l.getMateriel();
                            if (r.getTypeRecuperation() == TypeRecuperation.DEPLACEMENT) {
                                // Pour un DEPLACEMENT, toutes les lignes vont vers le même siteDestination
                                // → on les inclut toutes (le filtre est déjà sur la récupération entière)
                                return true;
                            }
                            // RETOUR_STOCK : garder seulement les lignes dont le stock est sur ce site
                            return mat.getStock() != null
                                    && mat.getStock().getSite() != null
                                    && mat.getStock().getSite().getId().equals(siteId);
                        })
                        .map(LigneRecuperationDTO::fromEntity)
                        .collect(Collectors.toList())
        );
        return dto;
    }


}