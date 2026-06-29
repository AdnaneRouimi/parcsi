package com.BAM.parcflow.utilisateur;

import com.BAM.parcflow.fournisseur.Fournisseur;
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
@Table(name = "utilisateurs", indexes = {
        @Index(name = "idx_nom",        columnList = "nom"),
        @Index(name = "idx_prenom",     columnList = "prenom"),
        @Index(name = "idx_role",       columnList = "role"),
        @Index(name = "idx_email",      columnList = "email"),
        @Index(name = "idx_statut",     columnList = "statut"),
        @Index(name = "idx_nom_prenom", columnList = "nom, prenom")
})
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 50)
    private String nom;

    @Column(nullable = false, length = 50)
    private String prenom;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;



    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompteStatut statut = CompteStatut.INACTIF;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fournisseur_id", nullable = true)
    private Fournisseur fournisseur;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = true)
    private Site site;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MiniRole miniRole = MiniRole.Standard;


    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime dateCreation;

    @LastModifiedDate
    private LocalDateTime dateModification;

    public Utilisateur() {}

    // ── Getters / Setters ─────────────────────────────────────────

    public Integer getId()                              { return id; }
    public void setId(Integer id)                       { this.id = id; }

    public String getNom()                              { return nom; }
    public void setNom(String nom)                      { this.nom = nom; }

    public String getPrenom()                           { return prenom; }
    public void setPrenom(String prenom)                { this.prenom = prenom; }

    public String getEmail()                            { return email; }
    public void setEmail(String email)                  { this.email = email; }

    public String getPassword()                         { return password; }
    public void setPassword(String password)            { this.password = password; }

    public Role getRole()                               { return role; }
    public void setRole(Role role)                      { this.role = role; }

    public CompteStatut getStatut()                     { return statut; }
    public void setStatut(CompteStatut statut)          { this.statut = statut; }

    public Fournisseur getFournisseur()                 { return fournisseur; }
    public void setFournisseur(Fournisseur fournisseur) { this.fournisseur = fournisseur; }

    /** Site unique (Demandeur) */
    public Site getSite()                               { return site; }
    public void setSite(Site site)                      { this.site = site; }


    public MiniRole getMiniRole()               { return miniRole; }
    public void setMiniRole(MiniRole miniRole)  { this.miniRole = miniRole; }

    public LocalDateTime getDateCreation()              { return dateCreation; }
    public void setDateCreation(LocalDateTime d)        { this.dateCreation = d; }

    public LocalDateTime getDateModification()          { return dateModification; }
    public void setDateModification(LocalDateTime d)    { this.dateModification = d; }
}