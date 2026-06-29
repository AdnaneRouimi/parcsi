package com.BAM.parcflow.bonsortie;

import com.BAM.parcflow.commande.Commande;
import com.BAM.parcflow.recuperation.Recuperation;
import com.BAM.parcflow.utilisateur.Utilisateur;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bon_sortie")
public class BonSortie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false)
    private String numeroBon;



    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TypeBonSortie type = TypeBonSortie.COMMANDE;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recuperation_id")
    private Recuperation recuperation;

    // commande devient nullable aussi :
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commande_id", nullable = true)
    private Commande commande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutBonSortie statut = StatutBonSortie.En_attente;

    @Column(nullable = false)
    private LocalDateTime dateGeneration;

    private LocalDateTime dateValidationNiv1;
    private LocalDateTime dateValidationNiv2;
    private LocalDateTime dateValidationAgent;

    @ManyToMany
    @JoinTable(
            name = "bon_sortie_appro_niv1",
            joinColumns = @JoinColumn(name = "bon_sortie_id"),
            inverseJoinColumns = @JoinColumn(name = "utilisateur_id")
    )
    private List<Utilisateur> approbateursNiv1 = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "bon_sortie_appro_niv2",
            joinColumns = @JoinColumn(name = "bon_sortie_id"),
            inverseJoinColumns = @JoinColumn(name = "utilisateur_id")
    )
    private List<Utilisateur> approbateursNiv2 = new ArrayList<>();

    /*
      Agent(s) sécurité ayant confirmé la sortie physique du matériel.
      La première validation déclenche le passage en Expedier sur la commande.
     */
    @ManyToMany
    @JoinTable(
            name = "bon_sortie_agent_securite",
            joinColumns = @JoinColumn(name = "bon_sortie_id"),
            inverseJoinColumns = @JoinColumn(name = "utilisateur_id")
    )
    private List<Utilisateur> agentsSecurite = new ArrayList<>();

    // ── Getters / Setters ────────────────────────────────────────

    public Integer getId()                                  { return id; }
    public String getNumeroBon()                            { return numeroBon; }
    public void setNumeroBon(String n)                      { this.numeroBon = n; }
    public TypeBonSortie getType()              { return type; }
    public void setType(TypeBonSortie t)        { this.type = t; }
    public Recuperation getRecuperation()       { return recuperation; }
    public void setRecuperation(Recuperation r) { this.recuperation = r; }
    public Commande getCommande()                           { return commande; }
    public void setCommande(Commande c)                     { this.commande = c; }
    public StatutBonSortie getStatut()                      { return statut; }
    public void setStatut(StatutBonSortie s)                { this.statut = s; }
    public LocalDateTime getDateGeneration()                { return dateGeneration; }
    public void setDateGeneration(LocalDateTime d)          { this.dateGeneration = d; }
    public LocalDateTime getDateValidationNiv1()            { return dateValidationNiv1; }
    public void setDateValidationNiv1(LocalDateTime d)      { this.dateValidationNiv1 = d; }
    public LocalDateTime getDateValidationNiv2()            { return dateValidationNiv2; }
    public void setDateValidationNiv2(LocalDateTime d)      { this.dateValidationNiv2 = d; }
    public LocalDateTime getDateValidationAgent()           { return dateValidationAgent; }
    public void setDateValidationAgent(LocalDateTime d)     { this.dateValidationAgent = d; }
    public List<Utilisateur> getApprobateursNiv1()          { return approbateursNiv1; }
    public List<Utilisateur> getApprobateursNiv2()          { return approbateursNiv2; }
    public List<Utilisateur> getAgentsSecurite()            { return agentsSecurite; }
}