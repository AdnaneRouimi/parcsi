package com.BAM.parcflow.commande;

import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.utilisateur.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CommandeRepository extends JpaRepository<Commande, Integer> {

    // ── Filtres simples ───────────────────────────────────────────

    Page<Commande> findByStatut(StatutCommande statut, Pageable pageable);

    Page<Commande> findByGestionnaire(Utilisateur gestionnaire, Pageable pageable);

    long countByStatut(StatutCommande statut);
    Optional<Commande> findByNumeroTicketExterne(String numeroTicketExterne);

    List<Commande> findByTicketId(Integer ticketId);

    @Query("SELECT c FROM Commande c WHERE c.numeroCommande LIKE :prefix ORDER BY c.numeroCommande DESC")
    List<Commande> findByNumeroPrefixOrderedDesc(@Param("prefix") String prefix, Pageable pageable);

    // Utilisé dans annulerCommande(), confirmerLivraison(), supprimerCommande()
    @Query("""
        SELECT DISTINCT c FROM Commande c
        LEFT JOIN FETCH c.lignes l
        LEFT JOIN FETCH l.modele m
        LEFT JOIN FETCH m.type
        LEFT JOIN FETCH l.site
        LEFT JOIN FETCH l.fournisseur
        LEFT JOIN FETCH c.ticket
        WHERE c.id = :id
    """)
    Optional<Commande> findByIdWithLignes(@Param("id") Integer id);

    // ── Relances ──────────────────────────────────────────────────

    @Query("""
        SELECT c FROM Commande c
        WHERE c.statut IN (
            com.BAM.parcflow.commande.StatutCommande.Commandee,
            com.BAM.parcflow.commande.StatutCommande.En_cours
        )
        AND c.dateProchainRelance <= :maintenant
    """)
    List<Commande> findCommandesARelancer(@Param("maintenant") LocalDateTime maintenant);

    // ══════════════════════════════════════════════════════════════
    //  SEARCH & FILTRE — VUE GESTIONNAIRE (toutes commandes)
    // ══════════════════════════════════════════════════════════════

    @Query("""
    SELECT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE (:search = '' OR LOWER(c.numeroCommande)      LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.numeroTicket)                        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                               LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                              LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Commande> searchAll(@Param("search") String search, Pageable pageable);

    @Query("""
        SELECT c FROM Commande c
        WHERE (:statut IS NULL OR c.statut = :statut)
    """)
    Page<Commande> filterAll(@Param("statut") StatutCommande statut, Pageable pageable);

    @Query("""
    SELECT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE (:search = '' OR LOWER(c.numeroCommande)      LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.numeroTicket)                        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                               LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                              LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> searchAndFilterAll(@Param("search") String search,
                                      @Param("statut") StatutCommande statut,
                                      Pageable pageable);

    // ══════════════════════════════════════════════════════════════
    //  SEARCH & FILTRE — PAR GESTIONNAIRE
    // ══════════════════════════════════════════════════════════════

    @Query("""
    SELECT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE c.gestionnaire.id = :gestionnaireId
    AND (:search = '' OR LOWER(c.numeroCommande)        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.numeroTicket)                        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                               LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                              LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Commande> searchByGestionnaire(@Param("gestionnaireId") Integer gestionnaireId,
                                        @Param("search") String search,
                                        Pageable pageable);

    @Query("""
        SELECT c FROM Commande c
        WHERE c.gestionnaire.id = :gestionnaireId
        AND (:statut IS NULL OR c.statut = :statut)
    """)
    Page<Commande> filterByGestionnaire(@Param("gestionnaireId") Integer gestionnaireId,
                                        @Param("statut") StatutCommande statut,
                                        Pageable pageable);

    @Query("""
    SELECT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE c.gestionnaire.id = :gestionnaireId
    AND (:search = '' OR LOWER(c.numeroCommande)        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.numeroTicket)                        LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                               LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                                 LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                              LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> searchAndFilterByGestionnaire(@Param("gestionnaireId") Integer gestionnaireId,
                                                 @Param("search") String search,
                                                 @Param("statut") StatutCommande statut,
                                                 Pageable pageable);

    // ══════════════════════════════════════════════════════════════
    //  SEARCH & FILTRE — VUE CORRESPONDANT SITE (lignes filtrées
    // ══════════════════════════════════════════════════════════════

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE l.site = :site
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Commande> searchCommandesPourSite(@Param("site") Site site,
                                           @Param("search") String search,
                                           Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    WHERE l.site = :site
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> filterCommandesPourSite(@Param("site") Site site,
                                           @Param("statut") StatutCommande statut,
                                           Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE l.site = :site
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> searchAndFilterCommandesPourSite(@Param("site") Site site,
                                                    @Param("search") String search,
                                                    @Param("statut") StatutCommande statut,
                                                    Pageable pageable);

    // ── Vues existantes (sans search) ─────────────────────────────
    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    WHERE l.site = :site
""")
    Page<Commande> findCommandesAvecLignesPourSite(
            @Param("site") Site site, Pageable pageable);

    @Query("""
        SELECT DISTINCT c FROM Commande c
        JOIN c.lignes l
        WHERE l.site = :site
        AND c.statut = :statut
    """)
    Page<Commande> findCommandesAvecLignesPourSiteEtStatut(
            @Param("site") Site site,
            @Param("statut") StatutCommande statut,
            Pageable pageable);

    // ══════════════════════════════════════════════════════════════
    //  SEARCH & FILTRE — VUE CORRESPONDANT FOURNISSEUR
    // ══════════════════════════════════════════════════════════════

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE l.fournisseur = :fournisseur
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Commande> searchCommandesPourFournisseur(@Param("fournisseur") Fournisseur fournisseur,
                                                  @Param("search") String search,
                                                  Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    WHERE l.fournisseur = :fournisseur
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> filterCommandesPourFournisseur(@Param("fournisseur") Fournisseur fournisseur,
                                                  @Param("statut") StatutCommande statut,
                                                  Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE l.fournisseur = :fournisseur
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> searchAndFilterCommandesPourFournisseur(@Param("fournisseur") Fournisseur fournisseur,
                                                           @Param("search") String search,
                                                           @Param("statut") StatutCommande statut,
                                                           Pageable pageable);

    // ── Vues existantes (sans search) ─────────────────────────────
    @Query("""
    SELECT DISTINCT c FROM Commande c
    JOIN c.lignes l
    WHERE l.fournisseur = :fournisseur
""")
    Page<Commande> findCommandesAvecLignesPourFournisseur(
            @Param("fournisseur") Fournisseur fournisseur, Pageable pageable);

    @Query("""
        SELECT DISTINCT c FROM Commande c
        JOIN c.lignes l
        WHERE l.fournisseur = :fournisseur
        AND c.statut = :statut
    """)
    Page<Commande> findCommandesAvecLignesPourFournisseurEtStatut(
            @Param("fournisseur") Fournisseur fournisseur,
            @Param("statut") StatutCommande statut,
            Pageable pageable);

    // ══════════════════════════════════════════════════════════════
    //  SEARCH & FILTRE — VUE SITE DESTINATION
    // ══════════════════════════════════════════════════════════════

    @Query("""
    SELECT DISTINCT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE c.siteDestination.id = :siteId
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Commande> searchCommandesPourSiteDestination(@Param("siteId") Integer siteId,
                                                      @Param("search") String search,
                                                      Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    WHERE c.siteDestination.id = :siteId
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> filterCommandesPourSiteDestination(@Param("siteId") Integer siteId,
                                                      @Param("statut") StatutCommande statut,
                                                      Pageable pageable);

    @Query("""
    SELECT DISTINCT c FROM Commande c
    LEFT JOIN c.ticket t
    LEFT JOIN t.demandeur d
    WHERE c.siteDestination.id = :siteId
    AND (:search = '' OR LOWER(c.numeroCommande)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(c.numeroTicketExterne)             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.titre)                           LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.nom)                             LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(d.prenom)                          LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:statut IS NULL OR c.statut = :statut)
""")
    Page<Commande> searchAndFilterCommandesPourSiteDestination(@Param("siteId") Integer siteId,
                                                               @Param("search") String search,
                                                               @Param("statut") StatutCommande statut,
                                                               Pageable pageable);



    // Commandes Commandee ou En_cours créées il y a plus de 2 jours
    @Query("SELECT c FROM Commande c WHERE c.statut IN :statuts AND c.dateCommande <= :limite")
    List<Commande> findCommandesNonLivreesAvant(
            @Param("statuts") List<StatutCommande> statuts,
            @Param("limite")  LocalDateTime limite);




    // ── Vues existantes (sans search) ─────────────────────────────
    @Query("""
    SELECT DISTINCT c FROM Commande c
    WHERE c.siteDestination.id = :siteId
""")
    Page<Commande> findCommandesPourSiteDestination(
            @Param("siteId") Integer siteId, Pageable pageable);

    @Query("""
        SELECT DISTINCT c FROM Commande c
        WHERE c.siteDestination.id = :siteId
        AND c.statut = :statut
    """)
    Page<Commande> findCommandesPourSiteDestinationEtStatut(
            @Param("siteId") Integer siteId,
            @Param("statut") StatutCommande statut,
            Pageable pageable);
}


