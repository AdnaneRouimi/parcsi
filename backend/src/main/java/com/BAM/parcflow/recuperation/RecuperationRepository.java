package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.utilisateur.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RecuperationRepository extends JpaRepository<Recuperation, Integer> {

    // ── Fetch with lignes  ────────────────────────────

    @Query("SELECT r FROM Recuperation r LEFT JOIN FETCH r.lignes WHERE r.id = :id")
    Optional<Recuperation> findByIdWithLignes(@Param("id") Integer id);

    // ── Par gestionnaire ─────────────────────────────────────────

    Page<Recuperation> findByGestionnaire(Utilisateur gestionnaire, Pageable pageable);

    @Query("""
            SELECT r FROM Recuperation r WHERE r.gestionnaire.id = :gId
            AND (LOWER(r.numeroRecuperation) LIKE LOWER(CONCAT('%',:q,'%'))
              OR LOWER(r.ticket.titre) LIKE LOWER(CONCAT('%',:q,'%')))
            """)
    Page<Recuperation> searchByGestionnaire(@Param("gId") Integer gId,
                                            @Param("q") String q,
                                            Pageable pageable);

    @Query("SELECT r FROM Recuperation r WHERE r.gestionnaire.id = :gId AND r.statut = :statut")
    Page<Recuperation> filterByGestionnaire(@Param("gId") Integer gId,
                                            @Param("statut") StatutRecuperation statut,
                                            Pageable pageable);

    @Query("""
            SELECT r FROM Recuperation r WHERE r.gestionnaire.id = :gId AND r.statut = :statut
            AND (LOWER(r.numeroRecuperation) LIKE LOWER(CONCAT('%',:q,'%'))
              OR LOWER(r.ticket.titre) LIKE LOWER(CONCAT('%',:q,'%')))
            """)
    Page<Recuperation> searchAndFilterByGestionnaire(@Param("gId") Integer gId,
                                                     @Param("q") String q,
                                                     @Param("statut") StatutRecuperation statut,
                                                     Pageable pageable);

    // ── Recherche globale ────────────────────────────────────────

    @Query("""
            SELECT r FROM Recuperation r
            WHERE LOWER(r.numeroRecuperation) LIKE LOWER(CONCAT('%',:q,'%'))
               OR LOWER(r.ticket.titre)        LIKE LOWER(CONCAT('%',:q,'%'))
            """)
    Page<Recuperation> searchAll(@Param("q") String q, Pageable pageable);

    @Query("SELECT r FROM Recuperation r WHERE r.statut = :statut")
    Page<Recuperation> filterAll(@Param("statut") StatutRecuperation statut, Pageable pageable);

    @Query("""
            SELECT r FROM Recuperation r WHERE r.statut = :statut
            AND (LOWER(r.numeroRecuperation) LIKE LOWER(CONCAT('%',:q,'%'))
              OR LOWER(r.ticket.titre)        LIKE LOWER(CONCAT('%',:q,'%')))
            """)
    Page<Recuperation> searchAndFilterAll(@Param("q") String q,
                                          @Param("statut") StatutRecuperation statut,
                                          Pageable pageable);

    // ── Par site source (lignes) ──────────────────────────────────

    @Query("SELECT DISTINCT r FROM Recuperation r JOIN r.lignes l JOIN l.materiel m " +
            "WHERE m.site.id = :siteId")
    Page<Recuperation> findRecuperationsAvecLignesPourSite(@Param("siteId") Integer siteId, Pageable pageable);

    @Query("SELECT DISTINCT r FROM Recuperation r JOIN r.lignes l JOIN l.materiel m " +
            "WHERE m.site.id = :siteId AND r.statut = :statut")
    Page<Recuperation> findRecuperationsAvecLignesPourSiteEtStatut(@Param("siteId") Integer siteId,
                                                                   @Param("statut") StatutRecuperation statut,
                                                                   Pageable pageable);

    // ── Par site destination ──────────────────────────────────────

    @Query("SELECT r FROM Recuperation r " +
            "WHERE r.siteDestination IS NOT NULL AND r.siteDestination.id = :siteId")
    Page<Recuperation> findRecuperationsPourSiteDestination(@Param("siteId") Integer siteId,
                                                            Pageable pageable);

    @Query("SELECT r FROM Recuperation r " +
            "WHERE r.siteDestination IS NOT NULL AND r.siteDestination.id = :siteId " +
            "AND r.statut = :statut")
    Page<Recuperation> findRecuperationsPourSiteDestinationEtStatut(@Param("siteId") Integer siteId,
                                                                    @Param("statut") StatutRecuperation statut,
                                                                    Pageable pageable);


    @Query("""
    SELECT DISTINCT r FROM Recuperation r
    JOIN r.lignes l
    JOIN l.materiel m
    JOIN m.stock s
    WHERE r.typeRecuperation = com.BAM.parcflow.recuperation.TypeRecuperation.RETOUR_STOCK
    AND s.site.id = :siteId
    AND r.statut = :statut
""")
    Page<Recuperation> findRetourStockPourSiteDestinationEtStatut(@Param("siteId") Integer siteId,
                                                                  @Param("statut") StatutRecuperation statut,
                                                                  Pageable pageable);

    @Query("""
    SELECT DISTINCT r FROM Recuperation r
    JOIN r.lignes l
    WHERE r.typeRecuperation = 'RETOUR_STOCK'
    AND l.materiel.stock IS NOT NULL
    AND l.materiel.stock.fournisseur.id = :fournisseurId
    """)
    Page<Recuperation> findRetourStockPourFournisseur(
            @Param("fournisseurId") Integer fournisseurId,
            Pageable pageable);

    @Query("""
    SELECT DISTINCT r FROM Recuperation r
    JOIN r.lignes l
    WHERE r.typeRecuperation = 'RETOUR_STOCK'
    AND l.materiel.stock IS NOT NULL
    AND l.materiel.stock.fournisseur.id = :fournisseurId
    AND r.statut = :statut
    """)
    Page<Recuperation> findRetourStockPourFournisseurEtStatut(
            @Param("fournisseurId") Integer fournisseurId,
            @Param("statut") StatutRecuperation statut,
            Pageable pageable);



    @Query("""
    SELECT DISTINCT r FROM Recuperation r
    JOIN r.lignes l
    JOIN l.materiel m
    JOIN m.stock s
    WHERE r.typeRecuperation = com.BAM.parcflow.recuperation.TypeRecuperation.RETOUR_STOCK
    AND s.site.id = :siteId
""")
    Page<Recuperation> findRetourStockPourSiteDestination(@Param("siteId") Integer siteId,
                                                          Pageable pageable);

    // ── Scheduler ─────────────────────────────────────────────────

    @Query("""
            SELECT r FROM Recuperation r
            WHERE r.statut NOT IN (com.BAM.parcflow.recuperation.StatutRecuperation.Receptionnee,
                                   com.BAM.parcflow.recuperation.StatutRecuperation.Annulee)
            AND r.dateProchainRelance <= :now
            """)
    List<Recuperation> findRecuperationsARelancer(@Param("now") LocalDateTime now);

    // ── Par ticket ────────────────────────────────────────────────

    @Query("SELECT r FROM Recuperation r WHERE r.ticket.id = :ticketId")
    List<Recuperation> findByTicketId(@Param("ticketId") Integer ticketId);

    Optional<Recuperation> findByNumeroTicketExterne(String numeroTicketExterne);

    // ── Génération de numéro ──────────────────────────────────────

    @Query(value = "SELECT r FROM Recuperation r WHERE r.numeroRecuperation LIKE :prefix ORDER BY r.numeroRecuperation DESC")
    List<Recuperation> findByNumeroPrefixOrderedDesc(@Param("prefix") String prefix,
                                                     Pageable pageable);

    // ── Stats ─────────────────────────────────────────────────────

    long countByStatut(StatutRecuperation statut);
}