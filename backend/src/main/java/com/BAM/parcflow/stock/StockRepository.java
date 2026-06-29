package com.BAM.parcflow.stock;

import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.site.Site;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Integer> {

    List<Stock> findByModele(Modele modele);
    Page<Stock> findByModele(Modele modele, Pageable pageable);

    Optional<Stock> findByModeleAndSite(Modele modele, Site site);
    Optional<Stock> findByModeleAndFournisseur(Modele modele, Fournisseur fournisseur);

    Page<Stock> findAll(Pageable pageable);

    List<Stock> findByModeleId(Integer modeleId);
    Page<Stock> findBySiteIsNotNull(Pageable pageable);
    Page<Stock> findByFournisseurIsNotNull(Pageable pageable);


    @Query("SELECT s FROM Stock s WHERE s.site IS NOT NULL AND " +
            "(:siteId IS NULL OR s.site.id = :siteId) AND " +
            "(:search IS NULL OR LOWER(CAST(:search AS string)) = '' OR " +
            "LOWER(s.modele.nom) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))")
    Page<Stock> findBySiteWithSearch(@Param("siteId") Integer siteId,
                                     @Param("search") String search,
                                     Pageable pageable);

    @Query("SELECT s FROM Stock s WHERE s.fournisseur IS NOT NULL AND " +
            "(:fournisseurId IS NULL OR s.fournisseur.id = :fournisseurId) AND " +
            "(:search IS NULL OR LOWER(CAST(:search AS string)) = '' OR " +
            "LOWER(s.modele.nom) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))")
    Page<Stock> findByFournisseurWithSearch(@Param("fournisseurId") Integer fournisseurId,
                                            @Param("search") String search,
                                            Pageable pageable);


    // Utilisé lors de la réservation et libération de stock
    // Empêche deux transactions simultanées de lire/modifier le même stock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.modele = :modele AND s.site = :site")
    Optional<Stock> findByModeleAndSiteWithLock(
            @Param("modele") Modele modele,
            @Param("site") Site site);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Stock s WHERE s.modele = :modele AND s.fournisseur = :fournisseur")
    Optional<Stock> findByModeleAndFournisseurWithLock(
            @Param("modele") Modele modele,
            @Param("fournisseur") Fournisseur fournisseur);

    @Query("SELECT s FROM Stock s WHERE s.modele = :modele ORDER BY s.id ASC")
    Optional<Stock> findPremierStockActifParModele(@Param("modele") Modele modele);

    // ── Alertes stock ─────────────────────────────────────────────


    // Stocks d'un site avec qte disponible suffisante pour une commande
    @Query("SELECT s FROM Stock s WHERE s.modele = :modele AND s.site.id = :siteId AND (s.qte - s.qteReservee) >= :qte")
    List<Stock> findStocksSuffisantsPourSite(
            @Param("modele") Modele modele,
            @Param("siteId") Integer siteId,
            @Param("qte") int qte);

    // Stocks d'un fournisseur avec qte disponible suffisante
    @Query("SELECT s FROM Stock s WHERE s.modele = :modele AND s.fournisseur.id = :fournisseurId AND (s.qte - s.qteReservee) >= :qte")
    List<Stock> findStocksSuffisantsPourFournisseur(
            @Param("modele") Modele modele,
            @Param("fournisseurId") Integer fournisseurId,
            @Param("qte") int qte);

    @Query("SELECT s FROM Stock s WHERE s.site.id = :siteId")
    Page<Stock> findBySiteId(@Param("siteId") Integer siteId, Pageable pageable);

    @Query("SELECT s FROM Stock s WHERE s.fournisseur.id = :fournisseurId")
    Page<Stock> findByFournisseurId(@Param("fournisseurId") Integer fournisseurId, Pageable pageable);


    @Query("SELECT COALESCE(SUM(s.qte), 0) FROM Stock s")
    long sumQte();

    @Query("SELECT COALESCE(SUM(s.qteReservee), 0) FROM Stock s")
    long sumQteReservee();

    @Query("SELECT COALESCE(SUM(s.qteDisponible), 0) FROM Stock s")
    long sumQteDisponible();

    long countBySiteIsNotNull();
    long countByFournisseurIsNotNull();
    long countByQteDisponible(int qteDisponible);

    @Query("SELECT s.modele.nom AS nom, SUM(s.qteDisponible) AS total " +
            "FROM Stock s GROUP BY s.modele.nom ORDER BY total DESC")
    List<Map<String, Object>> findTopModelesByQte(Pageable pageable);

    //  Vérifier l'unicité (modele + site) — en excluant éventuellement un stock existant lors d'un update
    boolean existsByModeleIdAndSiteId(Integer modeleId, Integer siteId);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END " +
            "FROM Stock s WHERE s.modele.id = :modeleId AND s.site.id = :siteId AND s.id <> :excludeId")
    boolean existsByModeleIdAndSiteIdExcluding(@Param("modeleId") Integer modeleId,
                                               @Param("siteId")   Integer siteId,
                                               @Param("excludeId") Integer excludeId);

    //  Vérifier l'unicité (modele + fournisseur) — en excluant éventuellement un stock existant lors d'un update
    boolean existsByModeleIdAndFournisseurId(Integer modeleId, Integer fournisseurId);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END " +
            "FROM Stock s WHERE s.modele.id = :modeleId AND s.fournisseur.id = :fournisseurId AND s.id <> :excludeId")
    boolean existsByModeleIdAndFournisseurIdExcluding(@Param("modeleId")      Integer modeleId,
                                                      @Param("fournisseurId") Integer fournisseurId,
                                                      @Param("excludeId")     Integer excludeId);

}