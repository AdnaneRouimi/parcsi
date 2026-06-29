package com.BAM.parcflow.site;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sites")
public class SiteController {

    private final SiteService service;

    public SiteController(SiteService service) {
        this.service = service;
    }

    // ==================== methode de create /update /deleete ====================

    @GetMapping
    public ResponseEntity<Page<SiteDTO>> getSites(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "") String search) {

        return ResponseEntity.ok(service.getSites(page, size, sortBy, direction, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SiteDTO> getSiteById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getSiteById(id));
    }

    @PostMapping
    public ResponseEntity<SiteDTO> createSite(@Valid @RequestBody SiteDTO dto) {
        return new ResponseEntity<>(service.addSite(dto.toEntity()), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SiteDTO> updateSite(
            @PathVariable Integer id,
            @Valid @RequestBody SiteDTO dto) {

        return ResponseEntity.ok(service.updateSite(id, dto.toEntity()));
    }

    // ==================== DELETE ====================


    @GetMapping("/{id}/correspondants-count")
    public ResponseEntity<Map<String, Object>> countCorrespondantsLies(@PathVariable Integer id) {
        int count = service.countCorrespondantsLies(id);
        boolean peutSupprimer = count == 0;
        String message = peutSupprimer
                ? "Aucun correspondant lié. La suppression est possible."
                : "Suppression impossible : " + count + " correspondant(s) sont rattaché(s) à ce site. "
                + "Supprimez ou réaffectez-les d'abord.";

        return ResponseEntity.ok(Map.of(
                "count", count,
                "peutSupprimer", peutSupprimer,
                "message", message
        ));
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSite(@PathVariable Integer id) {
        service.deleteSite(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== RECHERCHE ====================

    @GetMapping("/recherche")
    public ResponseEntity<List<SiteDTO>> rechercherParNom(@RequestParam String nom) {
        return ResponseEntity.ok(service.getSitesByNom(nom));
    }

    // ==================== GESTION DES ERREURS ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}