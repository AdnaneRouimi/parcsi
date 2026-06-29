package com.BAM.parcflow.modele;

import com.BAM.parcflow.typemateriel.TypeMateriel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModeleRepository extends JpaRepository<Modele, Integer> {

    List<Modele> findByNomContainingIgnoreCase(String nom);
    List<Modele> findByType(TypeMateriel type);
    Page<Modele> findByType(TypeMateriel type, Pageable pageable);
    boolean existsByNomAndType(String nom, TypeMateriel type);
    Page<Modele> findAll(Pageable pageable);
    @Query("SELECT m FROM Modele m WHERE " +
            "(:search IS NULL OR LOWER(m.nom) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))) AND " +
            "(:typeId IS NULL OR m.type.id = :typeId)")
    Page<Modele> searchModeles(@Param("search") String search,
                               @Param("typeId") Integer typeId,
                               Pageable pageable);
}