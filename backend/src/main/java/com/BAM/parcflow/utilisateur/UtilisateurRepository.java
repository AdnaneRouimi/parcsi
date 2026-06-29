package com.BAM.parcflow.utilisateur;

import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.site.Site;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {

    List<Utilisateur> findByNomContainingIgnoreCase(String nom);
    List<Utilisateur> findByPrenomContainingIgnoreCase(String prenom);
    Page<Utilisateur> findByRole(Role role, Pageable pageable);
    Optional<Utilisateur> findByEmail(String email); // Optionnel car c'est une valeur unique
    List<Utilisateur> findByStatut(CompteStatut statut);
    boolean existsByEmail(String email);

    List<Utilisateur> findByFournisseur(Fournisseur fournisseur);
    List<Utilisateur> findBySite(Site site);

    //POUR STATISTIQUES 
    long countByStatut(CompteStatut statut);
    long countByRole(Role role);
    List<Utilisateur> findTop5ByOrderByDateCreationDesc();

    @Query("SELECT u FROM Utilisateur u LEFT JOIN FETCH u.site LEFT JOIN FETCH u.fournisseur WHERE u.email = :email")
    Optional<Utilisateur> findByEmailWithRelations(@Param("email") String email);



    @Query("SELECT u FROM Utilisateur u JOIN u.site s WHERE u.role = com.BAM.parcflow.utilisateur.Role.Correspondant_informatique AND s.id = :siteId")
    List<Utilisateur> findCorrespondantsBySiteId(@Param("siteId") Integer siteId);

    @Query("""
    SELECT u FROM Utilisateur u
    WHERE u.role = com.BAM.parcflow.utilisateur.Role.Prestataire
    AND u.fournisseur.id = :fournisseurId
""")
    List<Utilisateur> findPrestatairesByFournisseurId(@Param("fournisseurId") Integer fournisseurId);

    @Query("SELECT u FROM Utilisateur u WHERE " +
            "LOWER(u.nom) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.prenom) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Utilisateur> searchUtilisateurs(@Param("search") String search, Pageable pageable);

    @Query("SELECT u FROM Utilisateur u WHERE " +
            "u.role = :role AND (" +
            "LOWER(u.nom)    LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.prenom) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.email)  LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Utilisateur> searchUtilisateursByRole(
            @Param("search") String search,
            @Param("role")   Role role,
            Pageable pageable);

    Page<Utilisateur> findByRoleAndSite_Id(Role role, Integer siteId, Pageable pageable);


    // Récupérer tous les approbateurs d'un niveau donné
    @Query("SELECT u FROM Utilisateur u WHERE u.role = com.BAM.parcflow.utilisateur.Role.Gestionnaire_parc AND u.miniRole = :miniRole AND u.statut = com.BAM.parcflow.utilisateur.CompteStatut.ACTIF")
    List<Utilisateur> findApprobateursByMiniRole(@Param("miniRole") MiniRole miniRole);

    // Récupérer les agents de sécurité d'un site
    @Query("SELECT u FROM Utilisateur u WHERE u.role = com.BAM.parcflow.utilisateur.Role.Agent_Securite AND u.site.id = :siteId")
    List<Utilisateur> findAgentsSecuriteBySiteId(@Param("siteId") Integer siteId);

    Page<Utilisateur> findByRoleAndSite_IdAndStatut(Role role, Integer siteId, CompteStatut statut, Pageable pageable);






}