package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.materiel.Materiel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LigneRecuperationRepository extends JpaRepository<LigneRecuperation, Integer> {

    List<LigneRecuperation> findByRecuperation(Recuperation recuperation);

    /* Vérifie si un matériel est déjà engagé dans une récupération active. */
    @Query("SELECT l FROM LigneRecuperation l WHERE l.materiel = :materiel")
    List<LigneRecuperation> findAllByMateriel(@Param("materiel") Materiel materiel);
}