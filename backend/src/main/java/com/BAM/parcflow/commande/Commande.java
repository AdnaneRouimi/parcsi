package com.BAM.parcflow.commande;

import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.ticket.TicketSM;
import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "commandes", indexes = {
        @Index(name = "idx_commande_statut",           columnList = "statut"),
        @Index(name = "idx_commande_gestionnaire",     columnList = "gestionnaire_id"),
        @Index(name = "idx_commande_date",             columnList = "date_commande"),
        @Index(name = "idx_commande_site_destination", columnList = "site_destination_id")
})
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_commande", nullable = false, unique = true, length = 30)
    private String numeroCommande;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_sm", nullable = true)
    private TicketSM ticket;

    @Column(name = "numero_ticket_externe", nullable = true, length = 50)
    private String numeroTicketExterne;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gestionnaire_id", nullable = false)
    private Utilisateur gestionnaire;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "correspondant_direction_id", nullable = true)
    private Utilisateur correspondantReception;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_destination_id", nullable = true)
    private Site siteDestination;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutCommande statut = StatutCommande.Commandee;

    @Column(nullable = false)
    private LocalDate dateCommande;

    @Column(nullable = true)
    private LocalDate dateReception;

    @Column(nullable = true)
    private LocalDateTime dateProchainRelance;

    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneCommande> lignes = new ArrayList<>();

    public Commande() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public String getNumeroCommande()                   { return numeroCommande; }
    public void setNumeroCommande(String n)             { this.numeroCommande = n; }

    public TicketSM getTicket()                         { return ticket; }
    public void setTicket(TicketSM ticket)              { this.ticket = ticket; }

    public String getNumeroTicketExterne()              { return numeroTicketExterne; }
    public void setNumeroTicketExterne(String n)        { this.numeroTicketExterne = n; }

    public Utilisateur getGestionnaire()                { return gestionnaire; }
    public void setGestionnaire(Utilisateur g)          { this.gestionnaire = g; }

    public Utilisateur getCorrespondantReception()       { return correspondantReception; }
    public void setCorrespondantReception(Utilisateur u) { this.correspondantReception = u; }

    public Site getSiteDestination()                    { return siteDestination; }
    public void setSiteDestination(Site s)              { this.siteDestination = s; }

    public StatutCommande getStatut()                   { return statut; }
    public void setStatut(StatutCommande statut)        { this.statut = statut; }

    public LocalDate getDateCommande()                  { return dateCommande; }
    public void setDateCommande(LocalDate d)            { this.dateCommande = d; }

    public LocalDate getDateReception()                 { return dateReception; }
    public void setDateReception(LocalDate d)           { this.dateReception = d; }

    public LocalDateTime getDateProchainRelance()       { return dateProchainRelance; }
    public void setDateProchainRelance(LocalDateTime d) { this.dateProchainRelance = d; }

    public List<LigneCommande> getLignes()              { return lignes; }
    public void setLignes(List<LigneCommande> lignes)   { this.lignes = lignes; }
}