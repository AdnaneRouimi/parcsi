package com.BAM.parcflow.ticket;

import com.BAM.parcflow.utilisateur.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<TicketSM, Integer> {

    // Demandeur — ses tickets
    Page<TicketSM> findByDemandeur(Utilisateur demandeur, Pageable pageable);

    // File commune — tous les tickets par type et statut (paginé)
    Page<TicketSM> findByTypeAndStatut(TypeTicket type, StatutTicket statut, Pageable pageable);

    // File commune — liste simple sans pagination (pour select)
    List<TicketSM> findByTypeAndStatut(TypeTicket type, StatutTicket statut);

    // Tickets pris en charge par un correspondant spécifique
    Page<TicketSM> findByCorrespondant(Utilisateur correspondant, Pageable pageable);

    // Tickets pris en charge par un gestionnaire spécifique
    Page<TicketSM> findByGestionnaire(Utilisateur gestionnaire, Pageable pageable);

    List<TicketSM> findByGestionnaireAndStatutAndTypeIn(
            Utilisateur gestionnaire,
            StatutTicket statut,
            List<TypeTicket> types
    );

    Page<TicketSM> findByStatut(StatutTicket statut, Pageable pageable);

    @Query("SELECT t FROM TicketSM t WHERE t.numeroTicket LIKE :prefix ORDER BY t.numeroTicket DESC")
    List<TicketSM> findByNumeroPrefixOrderedDesc(@Param("prefix") String prefix, Pageable pageable);


    // Avec search seulement
    @Query("SELECT t FROM TicketSM t WHERE t.demandeur.id = :demandeurId " +
            "AND (LOWER(t.numeroTicket) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.titre) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<TicketSM> searchByDemandeur(@Param("demandeurId") Integer demandeurId,
                                     @Param("search") String search,
                                     Pageable pageable);

    // Avec type et/ou statut seulement
    @Query("SELECT t FROM TicketSM t WHERE t.demandeur.id = :demandeurId " +
            "AND (:type IS NULL OR t.type = :type) " +
            "AND (:statut IS NULL OR t.statut = :statut)")
    Page<TicketSM> filterByDemandeur(@Param("demandeurId") Integer demandeurId,
                                     @Param("type") TypeTicket type,
                                     @Param("statut") StatutTicket statut,
                                     Pageable pageable);

    // Avec search + type + statut
    @Query("SELECT t FROM TicketSM t WHERE t.demandeur.id = :demandeurId " +
            "AND (LOWER(t.numeroTicket) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.titre) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:type IS NULL OR t.type = :type) " +
            "AND (:statut IS NULL OR t.statut = :statut)")
    Page<TicketSM> searchAndFilterByDemandeur(@Param("demandeurId") Integer demandeurId,
                                              @Param("search") String search,
                                              @Param("type") TypeTicket type,
                                              @Param("statut") StatutTicket statut,
                                              Pageable pageable);

    @Query("SELECT t FROM TicketSM t WHERE " +
            "(LOWER(t.numeroTicket) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.titre) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.demandeur.nom) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.demandeur.prenom) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<TicketSM> searchAll(@Param("search") String search, Pageable pageable);

    // ── Gestionnaire : filtre type et/ou statut seulement (tous tickets) ──
    @Query("SELECT t FROM TicketSM t WHERE " +
            "(:type IS NULL OR t.type = :type) " +
            "AND (:statut IS NULL OR t.statut = :statut)")
    Page<TicketSM> filterAll(@Param("type") TypeTicket type,
                             @Param("statut") StatutTicket statut,
                             Pageable pageable);

    // ── Gestionnaire : search + type + statut combinés (tous tickets) ──
    @Query("SELECT t FROM TicketSM t WHERE " +
            "(LOWER(t.numeroTicket) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.titre) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.demandeur.nom) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(t.demandeur.prenom) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:type IS NULL OR t.type = :type) " +
            "AND (:statut IS NULL OR t.statut = :statut)")
    Page<TicketSM> searchAndFilterAll(@Param("search") String search,
                                      @Param("type") TypeTicket type,
                                      @Param("statut") StatutTicket statut,
                                      Pageable pageable);

    // Statistiques
    long countByType(TypeTicket type);
    long countByStatut(StatutTicket statut);
}