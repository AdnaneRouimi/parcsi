package com.BAM.parcflow.bonsortie;

import com.BAM.parcflow.commande.CommandeDTO;
import com.BAM.parcflow.recuperation.LigneRecuperation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class BonSortieDTO {

    private Integer id;
    private String numeroBon;
    private StatutBonSortie statut;
    private TypeBonSortie type;
    private Integer recuperationId;
    private String  numeroRecuperation;
    private String  siteSourceNom;
    private LocalDateTime dateGeneration;
    private LocalDateTime dateValidationNiv1;
    private LocalDateTime dateValidationNiv2;
    private LocalDateTime dateValidationAgent;

    // Infos commande résumées
    private Integer commandeId;
    private String numeroCommande;
    private String siteDestinationNom;

    // Approbateurs
    private List<String> approbateursNiv1Noms;
    private List<String> approbateursNiv2Noms;

    public static BonSortieDTO fromEntity(BonSortie b) {
        BonSortieDTO dto = new BonSortieDTO();
        dto.id                   = b.getId();
        dto.numeroBon            = b.getNumeroBon();
        dto.statut               = b.getStatut();
        dto.type = b.getType();
        dto.dateGeneration       = b.getDateGeneration();
        dto.dateValidationNiv1   = b.getDateValidationNiv1();
        dto.dateValidationNiv2   = b.getDateValidationNiv2();
        dto.dateValidationAgent = b.getDateValidationAgent();

        if (b.getCommande() != null) {
            dto.commandeId         = b.getCommande().getId();
            dto.numeroCommande     = b.getCommande().getNumeroCommande();
            if (b.getCommande().getSiteDestination() != null)
                dto.siteDestinationNom = b.getCommande().getSiteDestination().getNom();
        }
        if (b.getRecuperation() != null) {
            dto.recuperationId     = b.getRecuperation().getId();
            dto.numeroRecuperation = b.getRecuperation().getNumeroRecuperation();

            if (b.getRecuperation().getSiteDestination() != null)
                dto.siteDestinationNom = b.getRecuperation().getSiteDestination().getNom();

            // Site source = déduit depuis les matériels des lignes de récupération
            String sitesSource = b.getRecuperation().getLignes().stream()
                    .map(LigneRecuperation::getMateriel)
                    .filter(m -> m != null && m.getSite() != null)
                    .map(m -> m.getSite().getNom())
                    .distinct()
                    .collect(Collectors.joining(", "));

            if (!sitesSource.isBlank())
                dto.siteSourceNom = sitesSource;
        }

        dto.approbateursNiv1Noms = b.getApprobateursNiv1().stream()
                .map(u -> u.getPrenom() + " " + u.getNom())
                .collect(Collectors.toList());

        dto.approbateursNiv2Noms = b.getApprobateursNiv2().stream()
                .map(u -> u.getPrenom() + " " + u.getNom())
                .collect(Collectors.toList());

        return dto;
    }

    // Getters
    public Integer getId()                              { return id; }
    public String getNumeroBon()                        { return numeroBon; }
    public StatutBonSortie getStatut()                  { return statut; }
    public TypeBonSortie getType()          { return type; }
    public Integer getRecuperationId()      { return recuperationId; }
    public String getNumeroRecuperation()   { return numeroRecuperation; }
    public LocalDateTime getDateGeneration()            { return dateGeneration; }
    public LocalDateTime getDateValidationNiv1()        { return dateValidationNiv1; }
    public LocalDateTime getDateValidationNiv2()        { return dateValidationNiv2; }
    public Integer getCommandeId()                      { return commandeId; }
    public String getNumeroCommande()                   { return numeroCommande; }
    public String getSiteDestinationNom()               { return siteDestinationNom; }
    public String getSiteSourceNom() { return siteSourceNom; }

    public List<String> getApprobateursNiv1Noms()       { return approbateursNiv1Noms; }
    public List<String> getApprobateursNiv2Noms()       { return approbateursNiv2Noms; }
    public LocalDateTime getDateValidationAgent() { return dateValidationAgent; }
}