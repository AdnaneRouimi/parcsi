package com.BAM.parcflow.ticket;

import com.BAM.parcflow.recuperation.TypeRecuperation;
import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "tickets",
        indexes = {
                @Index(name = "idx_ticket_statut", columnList = "statut"),
                @Index(name = "idx_ticket_type", columnList = "type"),
                @Index(name = "idx_ticket_demandeur", columnList = "demandeur_id"),
                @Index(name = "idx_ticket_type_statut", columnList = "type, statut")
        })
public class TicketSM {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 30)
    private String numeroTicket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private Utilisateur demandeur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeTicket type;

    @Column(nullable = false, length = 100)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrioriteTicket priorite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutTicket statut = StatutTicket.ouvert;

    // Assigné automatiquement — NULL si type=commande
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "correspondant_id", nullable = true)
    private Utilisateur correspondant;

    // Assigné automatiquement après acceptation
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gestionnaire_id", nullable = true)
    private Utilisateur gestionnaire;

    // Observation du correspondant lors de la vérification (type=incident)
    @Column(nullable = true, columnDefinition = "TEXT")
    private String commentaireCorrespondant;

    /*
      Précise le sous-type de récupération demandée.
      Renseigné uniquement si type = recuperation, null pour commande et incident.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "type_recuperation", nullable = true)
    private TypeRecuperation typeRecuperation;

    /*
     Site destination — obligatoire pour commande, incident, et récupération DEPLACEMENT..
     */
    @Column(nullable = true, length = 100)
    private String siteDestination;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = true)
    private LocalDateTime dateTraitement;

    @Column(nullable = true)
    private LocalDateTime dateCloture;

    public TicketSM() {}

    // ==================== Getters / Setters ====================

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNumeroTicket() { return numeroTicket; }
    public void setNumeroTicket(String numeroTicket) { this.numeroTicket = numeroTicket; }

    public Utilisateur getDemandeur() { return demandeur; }
    public void setDemandeur(Utilisateur demandeur) { this.demandeur = demandeur; }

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

    public Utilisateur getCorrespondant() { return correspondant; }
    public void setCorrespondant(Utilisateur correspondant) { this.correspondant = correspondant; }

    public Utilisateur getGestionnaire() { return gestionnaire; }
    public void setGestionnaire(Utilisateur gestionnaire) { this.gestionnaire = gestionnaire; }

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