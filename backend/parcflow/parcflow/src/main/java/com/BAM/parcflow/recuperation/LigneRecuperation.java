package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.materiel.Materiel;
import jakarta.persistence.*;

/*
 Une ligne dans une récupération.
 Chaque ligne représente UN matériel physique précis (identifié par son serielId).
 Le modèle, le site source et le propriétaire sont déduits automatiquement
 Le site source courant est lu directement via materiel.getSite() ;

 */
@Entity
@Table(name = "lignes_recuperation", indexes = {
        @Index(name = "idx_ligne_recuperation_recuperation", columnList = "recuperation_id"),
        @Index(name = "idx_ligne_recuperation_materiel",     columnList = "materiel_id")
})
public class LigneRecuperation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recuperation_id", nullable = false)
    private Recuperation recuperation;

    /*
     Matériel physique à récupérer, identifié via son serielId à la création.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "materiel_id", nullable = false)
    private Materiel materiel;

    public LigneRecuperation() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public Recuperation getRecuperation()               { return recuperation; }
    public void setRecuperation(Recuperation r)         { this.recuperation = r; }

    public Materiel getMateriel()                       { return materiel; }
    public void setMateriel(Materiel m)                 { this.materiel = m; }
}