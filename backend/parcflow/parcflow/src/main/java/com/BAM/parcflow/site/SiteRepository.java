package com.BAM.parcflow.site;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SiteRepository extends JpaRepository<Site, Integer> {

    List<Site> findByNomContainingIgnoreCase(String nom);
    boolean existsByNom(String nom);
    Page<Site> findAll(Pageable pageable);
    @Query("SELECT s FROM Site s WHERE LOWER(s.nom) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Site> searchSites(@Param("search") String search, Pageable pageable);
}