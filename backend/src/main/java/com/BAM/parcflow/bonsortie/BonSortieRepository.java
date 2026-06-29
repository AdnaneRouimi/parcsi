package com.BAM.parcflow.bonsortie;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BonSortieRepository extends JpaRepository<BonSortie, Integer> {

    Optional<BonSortie> findByCommandeId(Integer commandeId);

    List<BonSortie> findByStatut(StatutBonSortie statut);


    List<BonSortie> findByStatutIn(List<StatutBonSortie> statuts);

    @Query("SELECT b FROM BonSortie b WHERE b.numeroBon LIKE :prefix ORDER BY b.numeroBon DESC")
    List<BonSortie> findByNumeroPrefixOrderedDesc(String prefix,
                                                  org.springframework.data.domain.Pageable pageable);




    @Query("""
    SELECT DISTINCT b FROM BonSortie b
    JOIN b.commande c
    JOIN LigneCommande l ON l.commande = c
    JOIN l.site s
    WHERE b.statut = :statut
      AND l.sourceType = com.BAM.parcflow.commande.SourceType.site
      AND s.id = :siteId
    """)
    List<BonSortie> findValideNiv2ParSiteSource(
            @Param("statut") StatutBonSortie statut,
            @Param("siteId") Integer siteId);

    Optional<BonSortie> findByRecuperationId(Integer recuperationId);


}