package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.ticket.TicketSM;
import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "recuperations", indexes = {
        @Index(name = "idx_recuperation_statut",           columnList = "statut"),
        @Index(name = "idx_recuperation_gestionnaire",     columnList = "gestionnaire_id"),
        @Index(name = "idx_recuperation_date",             columnList = "date_recuperation"),
        @Index(name = "idx_recuperation_site_destination", columnList = "site_destination_id")
})
public class Recuperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_recuperation", nullable = false, unique = true, length = 30)
    private String numeroRecuperation;


    // ── Ticket source ─────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_sm_id", nullable = true)
    private TicketSM ticket;

    @Column(name = "numero_ticket_externe", nullable = true, length = 50)
    private String numeroTicketExterne;

    // ── Acteurs ───────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gestionnaire_id", nullable = false)
    private Utilisateur gestionnaire;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "correspondant_reception_id", nullable = true)
    private Utilisateur correspondantReception;

    // ── Type ──────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeRecuperation typeRecuperation = TypeRecuperation.DEPLACEMENT;

    // ── Destination (DEPLACEMENT uniquement) ──────────────────────

    /*
      Requis uniquement pour DEPLACEMENT.
      Pour RETOUR_STOCK la destination est déterminée automatiquement
      depuis le stock d'origine de chaque matériel — aucune saisie manuelle.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_destination_id", nullable = true)
    private Site siteDestination;

    // ── Statut & dates ────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutRecuperation statut = StatutRecuperation.Initiee;

    @Column(nullable = false)
    private LocalDate dateRecuperation;

    @Column(nullable = true)
    private LocalDate dateReception;

    @Column(nullable = true)
    private LocalDateTime dateProchainRelance;

    // ── Lignes ────────────────────────────────────────────────────

    @OneToMany(mappedBy = "recuperation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneRecuperation> lignes = new ArrayList<>();

    public Recuperation() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                                  { return id; }
    public void setId(Integer id)                           { this.id = id; }

    public String getNumeroRecuperation()                   { return numeroRecuperation; }
    public void setNumeroRecuperation(String n)             { this.numeroRecuperation = n; }
    

    public TicketSM getTicket()                             { return ticket; }
    public void setTicket(TicketSM ticket)                  { this.ticket = ticket; }

    public String getNumeroTicketExterne()                  { return numeroTicketExterne; }
    public void setNumeroTicketExterne(String n)            { this.numeroTicketExterne = n; }

    public Utilisateur getGestionnaire()                    { return gestionnaire; }
    public void setGestionnaire(Utilisateur g)              { this.gestionnaire = g; }

    public Utilisateur getCorrespondantReception()          { return correspondantReception; }
    public void setCorrespondantReception(Utilisateur u)    { this.correspondantReception = u; }

    public TypeRecuperation getTypeRecuperation()           { return typeRecuperation; }
    public void setTypeRecuperation(TypeRecuperation t)     { this.typeRecuperation = t; }

    public Site getSiteDestination()                        { return siteDestination; }
    public void setSiteDestination(Site s)                  { this.siteDestination = s; }

    public StatutRecuperation getStatut()                   { return statut; }
    public void setStatut(StatutRecuperation statut)        { this.statut = statut; }

    public LocalDate getDateRecuperation()                  { return dateRecuperation; }
    public void setDateRecuperation(LocalDate d)            { this.dateRecuperation = d; }

    public LocalDate getDateReception()                     { return dateReception; }
    public void setDateReception(LocalDate d)               { this.dateReception = d; }

    public LocalDateTime getDateProchainRelance()           { return dateProchainRelance; }
    public void setDateProchainRelance(LocalDateTime d)     { this.dateProchainRelance = d; }

    public List<LigneRecuperation> getLignes()              { return lignes; }
    public void setLignes(List<LigneRecuperation> lignes)   { this.lignes = lignes; }
}