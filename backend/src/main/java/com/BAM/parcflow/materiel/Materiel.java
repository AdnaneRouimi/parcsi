package com.BAM.parcflow.materiel;

import com.BAM.parcflow.commande.LigneCommande;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.stock.Stock;
import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "materiels", indexes = {
        @Index(name = "idx_materiel_statut",   columnList = "statut"),
        @Index(name = "idx_materiel_modele",   columnList = "modele_id"),
        @Index(name = "idx_materiel_site",     columnList = "site_id"),
        @Index(name = "idx_materiel_seriel",   columnList = "seriel_id")
})
public class Materiel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "seriel_id", nullable = false, unique = true)
    private String serielId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modele_id", nullable = false)
    private Modele modele;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutMateriel statut = StatutMateriel.EN_STOCK;

    // Stock d'origine (site ou fournisseur)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_id", nullable = true)
    private Stock stock;

    // Site actuel du matériel
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = true)
    private Site site;

    // Utilisateur auquel il est affecté après livraison
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = true)
    private Utilisateur utilisateur;

    // Ligne de commande ayant réservé ce matériel (null = disponible a commande)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ligne_commande_id", nullable = true)
    private LigneCommande ligneCommande;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = true)
    private LocalDateTime dateMiseEnService;

    @Column(nullable = true)
    private LocalDateTime dateReforme;

    public Materiel() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public String getSerielId()                         { return serielId; }
    public void setSerielId(String serielId)            { this.serielId = serielId; }

    public Modele getModele()                           { return modele; }
    public void setModele(Modele modele)                { this.modele = modele; }

    public StatutMateriel getStatut()                   { return statut; }
    public void setStatut(StatutMateriel statut)        { this.statut = statut; }

    public Stock getStock()                             { return stock; }
    public void setStock(Stock stock)                   { this.stock = stock; }

    public Site getSite()                               { return site; }
    public void setSite(Site site)                      { this.site = site; }

    public Utilisateur getUtilisateur()                 { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public LigneCommande getLigneCommande()             { return ligneCommande; }
    public void setLigneCommande(LigneCommande lc)      { this.ligneCommande = lc; }

    public LocalDateTime getDateCreation()              { return dateCreation; }
    public void setDateCreation(LocalDateTime d)        { this.dateCreation = d; }

    public LocalDateTime getDateMiseEnService()         { return dateMiseEnService; }
    public void setDateMiseEnService(LocalDateTime d)   { this.dateMiseEnService = d; }

    public LocalDateTime getDateReforme()               { return dateReforme; }
    public void setDateReforme(LocalDateTime d)         { this.dateReforme = d; }
}