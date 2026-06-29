package com.BAM.parcflow.fournisseur;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FournisseurRepository extends JpaRepository<Fournisseur, Integer> {

    List<Fournisseur> findByNomContainingIgnoreCase(String nom);
    boolean existsByNom(String nom);
    Page<Fournisseur> findAll(Pageable pageable);

    @Query("SELECT f FROM Fournisseur f WHERE LOWER(f.nom) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Fournisseur> searchFournisseurs(@Param("search") String search, Pageable pageable);
}