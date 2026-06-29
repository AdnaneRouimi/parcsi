package com.BAM.parcflow.typemateriel;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TypeMaterielRepository extends JpaRepository<TypeMateriel, Integer> {

    List<TypeMateriel> findByNomContainingIgnoreCase(String nom);
    boolean existsByNom(String nom);
    Page<TypeMateriel> findAll(Pageable pageable);
    @Query("SELECT t FROM TypeMateriel t WHERE LOWER(t.nom) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<TypeMateriel> searchTypes(@Param("search") String search, Pageable pageable);
}