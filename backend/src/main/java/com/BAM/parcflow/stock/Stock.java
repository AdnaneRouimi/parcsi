package com.BAM.parcflow.stock;

import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.site.Site;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "stocks", indexes = {
        @Index(name = "idx_stock_modele",      columnList = "modele_id"),
        @Index(name = "idx_stock_site",        columnList = "site_id"),
        @Index(name = "idx_stock_fournisseur", columnList = "fournisseur_id")
})
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modele_id", nullable = false)
    private Modele modele;


    @Column(nullable = false)
    private int qte;


    @Column(nullable = false)
    private int qteReservee = 0;


    @Column(nullable = false)
    private int qteDisponible = 0;


    @OneToMany(mappedBy = "stock", fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    private List<Materiel> materiels = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = true)
    private Site site;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fournisseur_id", nullable = true)
    private Fournisseur fournisseur;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime dateCreation;

    @LastModifiedDate
    private LocalDateTime dateModification;

    public Stock() {}


    public void recalculerDisponible() {
        this.qteDisponible = Math.max(0, this.qte - this.qteReservee);
    }

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                          { return id; }
    public void setId(Integer id)                   { this.id = id; }

    public Modele getModele()                       { return modele; }
    public void setModele(Modele modele)            { this.modele = modele; }

    public int getQte()                             { return qte; }
    public void setQte(int qte)                     { this.qte = qte; }

    public int getQteReservee()                     { return qteReservee; }
    public void setQteReservee(int qteReservee)     { this.qteReservee = qteReservee; }


    public int getQteDisponible()                   { return qteDisponible; }
    public void setQteDisponible(int qteDisponible) { this.qteDisponible = qteDisponible; }

    public List<Materiel> getMateriels() {return materiels;}
    public void setMateriels(List<Materiel> materiels) {this.materiels = materiels;}

    public Site getSite()                           { return site; }
    public void setSite(Site site)                  { this.site = site; }

    public Fournisseur getFournisseur()             { return fournisseur; }
    public void setFournisseur(Fournisseur f)       { this.fournisseur = f; }

    public LocalDateTime getDateCreation()          { return dateCreation; }
    public void setDateCreation(LocalDateTime d)    { this.dateCreation = d; }

    public LocalDateTime getDateModification()      { return dateModification; }
    public void setDateModification(LocalDateTime d){ this.dateModification = d; }
}