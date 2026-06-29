package com.BAM.parcflow.materiel;

import com.BAM.parcflow.commande.LigneCommande;
import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.stock.Stock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MaterielRepository extends JpaRepository<Materiel, Integer> {

    // ── Recherche par identifiant série ──────────────────────────

    Optional<Materiel> findBySerielId(String serielId);
    boolean existsBySerielId(String serielId);

    // ── Recherche paginée par stock / statut ─────────────────────

    Page<Materiel> findByStock(Stock stock, Pageable pageable);
    Page<Materiel> findByStockAndStatut(Stock stock, StatutMateriel statut, Pageable pageable);
    Page<Materiel> findByStatut(StatutMateriel statut, Pageable pageable);

    // ── Recherche NON paginée par stock ──────────────────────────
    // Utilisé par StockService.deleteStock() pour lister toutes les

    List<Materiel> findByStock(Stock stock);

    // ── Vue gestionnaire — filtrages côté base de données ────────

    /*
      Tous les matériels dont le statut n'est PAS dans la liste exclus.
     */
    Page<Materiel> findByStatutNotIn(List<StatutMateriel> exclus, Pageable pageable);

    /*
      Matériels filtrés par un statut actif (FONCTIONNEL, EN_MAINTENANCE
      ou REFORME)
     */
    Page<Materiel> findByStatutIn(List<StatutMateriel> statuts, Pageable pageable);

    // ── Instances disponibles pour une ligne de commande ─────────
    // Utilisé par getInstancesDisponibles() dans CommandeService.

    /*
      Instances EN_STOCK d'un modèle donné sur un site source précis.
      Le gestionnaire choisit parmi ces instances lors de la création d'une ligne.
     */
    List<Materiel> findByModeleAndSiteAndStatut(Modele modele, Site site, StatutMateriel statut);

    /*
      Instances EN_STOCK d'un modèle donné chez un fournisseur source précis.
     */
    @Query("""
        SELECT m FROM Materiel m
        JOIN m.stock s
        WHERE m.modele = :modele
          AND s.fournisseur = :fournisseur
          AND m.statut = :statut
    """)
    List<Materiel> findByModeleAndStockFournisseurAndStatut(
            @Param("modele")       Modele         modele,
            @Param("fournisseur")  Fournisseur    fournisseur,
            @Param("statut")       StatutMateriel statut);

    // ── Instances liées à une ligne de commande ──────────────────
    // Utilisé pour libérer / livrer les instances EN_RESERVE.

    List<Materiel> findByLigneCommande(LigneCommande ligneCommande);
    Optional<Materiel> findBySerielIdAndStatutIn(String serielId, List<StatutMateriel> statuts);


    // ── Search & Filtre — Vue Gestionnaire ───────────────────────

    @Query("""
    SELECT m FROM Materiel m
    LEFT JOIN m.modele mod
    LEFT JOIN mod.type t
    LEFT JOIN m.site s
    WHERE m.statut NOT IN :exclus
    AND (:search = '' OR LOWER(m.serielId)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(mod.nom)                     LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.nom)                       LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.nom)                       LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Materiel> searchGestionnaire(@Param("search") String search,
                                      @Param("exclus") List<StatutMateriel> exclus,
                                      Pageable pageable);

    @Query("""
    SELECT m FROM Materiel m
    LEFT JOIN m.modele mod
    LEFT JOIN mod.type t
    LEFT JOIN m.site s
    WHERE m.statut IN :statuts
    AND (:search = '' OR LOWER(m.serielId)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(mod.nom)                     LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.nom)                       LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.nom)                       LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Materiel> searchGestionnaireByStatut(@Param("search") String search,
                                              @Param("statuts") List<StatutMateriel> statuts,
                                              Pageable pageable);

// ── Search & Filtre — Vue Site (correspondant) ────────────────

    @Query("""
    SELECT m FROM Materiel m
    LEFT JOIN m.modele mod
    LEFT JOIN mod.type t
    WHERE m.site = :site
    AND m.statut NOT IN :exclus
    AND (:search = '' OR LOWER(m.serielId)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(mod.nom)                     LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.nom)                       LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Materiel> searchBySite(@Param("site")   Site site,
                                @Param("search") String search,
                                @Param("exclus") List<StatutMateriel> exclus,
                                Pageable pageable);

    @Query("""
    SELECT m FROM Materiel m
    LEFT JOIN m.modele mod
    LEFT JOIN mod.type t
    WHERE m.site = :site
    AND m.statut = :statut
    AND (:search = '' OR LOWER(m.serielId)    LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(mod.nom)                     LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(t.nom)                       LIKE LOWER(CONCAT('%', :search, '%')))
""")
    Page<Materiel> searchBySiteAndStatut(@Param("site")   Site site,
                                         @Param("search") String search,
                                         @Param("statut") StatutMateriel statut,
                                         Pageable pageable);


    // ── Matériels d'un site (vue correspondant) ──────────────────

    Page<Materiel> findBySiteAndStatut(Site site, StatutMateriel statut, Pageable pageable);


    // ── Vue admin stock — instances EN_STOCK + EN_RESERVE d'un stock ─
    Page<Materiel> findByStockAndStatutIn(Stock stock, List<StatutMateriel> statuts, Pageable pageable);

    @Query("SELECT m FROM Materiel m WHERE m.site = :site AND m.statut NOT IN :exclus")
    Page<Materiel> findBySiteAndStatutNotIn(
            @Param("site")   Site                 site,
            @Param("exclus") List<StatutMateriel> exclus,
            Pageable pageable);
}


