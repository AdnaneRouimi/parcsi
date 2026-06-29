package com.BAM.parcflow.commande;

import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.site.Site;
import jakarta.persistence.*;


@Entity
@Table(name = "lignes_commande", indexes = {
        @Index(name = "idx_ligne_commande",    columnList = "commande_id"),
        @Index(name = "idx_ligne_modele",      columnList = "modele_id"),
        @Index(name = "idx_ligne_site",        columnList = "site_id"),
        @Index(name = "idx_ligne_fournisseur", columnList = "fournisseur_id")
})
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commande_id", nullable = false)
    private Commande commande;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modele_id", nullable = false)
    private Modele modele;

    @Column(nullable = false)
    private Integer qte;

    /** Indique si la ligne provient d'un site interne ou d'un fournisseur externe */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SourceType sourceType;

    /** Rempli si sourceType = site. Le correspondant de ce site prépare cette ligne. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = true)
    private Site site;

    /** Rempli si sourceType = fournisseur. Le fournisseur prépare cette ligne. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fournisseur_id", nullable = true)
    private Fournisseur fournisseur;

    public LigneCommande() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                          { return id; }
    public void setId(Integer id)                   { this.id = id; }

    public Commande getCommande()                   { return commande; }
    public void setCommande(Commande commande)      { this.commande = commande; }

    public Modele getModele()                       { return modele; }
    public void setModele(Modele modele)            { this.modele = modele; }

    public Integer getQte()                         { return qte; }
    public void setQte(Integer qte)                 { this.qte = qte; }

    public SourceType getSourceType()               { return sourceType; }
    public void setSourceType(SourceType s)         { this.sourceType = s; }

    public Site getSite()                           { return site; }
    public void setSite(Site site)                  { this.site = site; }

    public Fournisseur getFournisseur()             { return fournisseur; }
    public void setFournisseur(Fournisseur f)       { this.fournisseur = f; }
}