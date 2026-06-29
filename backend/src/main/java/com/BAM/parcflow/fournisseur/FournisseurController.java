package com.BAM.parcflow.fournisseur;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fournisseurs")
public class FournisseurController {

    private final FournisseurService service;

    public FournisseurController(FournisseurService service) {
        this.service = service;
    }

    // ==================== methode de create update  ====================

    @GetMapping
    public ResponseEntity<Page<FournisseurDTO>> getFournisseurs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "") String search) {

        return ResponseEntity.ok(service.getFournisseurs(page, size, sortBy, direction, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FournisseurDTO> getFournisseurById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getFournisseurById(id));
    }

    @PostMapping
    public ResponseEntity<FournisseurDTO> createFournisseur(@Valid @RequestBody FournisseurDTO dto) {
        return new ResponseEntity<>(service.addFournisseur(dto.toEntity()), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FournisseurDTO> updateFournisseur(
            @PathVariable Integer id,
            @Valid @RequestBody FournisseurDTO dto) {

        return ResponseEntity.ok(service.updateFournisseur(id, dto.toEntity()));
    }

    // ==================== methode de suppression ====================


    @GetMapping("/{id}/prestataires-count")
    public ResponseEntity<Map<String, Object>> countPrestatairesLies(@PathVariable Integer id) {
        int count = service.countPrestatairesLies(id);
        String message = count == 0
                ? "Aucun prestataire lié. La suppression est sans impact."
                : count + " prestataire(s) seront supprimés avec ce fournisseur.";
        return ResponseEntity.ok(Map.of("count", count, "message", message));
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteFournisseur(@PathVariable Integer id) {
        FournisseurService.DeleteFournisseurResult result = service.deleteFournisseur(id);

        String message = result.nbPrestatairesSupprimes() == 0
                ? "Fournisseur '" + result.nomFournisseur() + "' supprimé."
                : "Fournisseur '" + result.nomFournisseur() + "' supprimé — "
                + result.nbPrestatairesSupprimes() + " prestataire(s) supprimé(s).";

        return ResponseEntity.ok(Map.of("message", message));
    }

    // ==================== methode de recherche ====================

    @GetMapping("/recherche")
    public ResponseEntity<List<FournisseurDTO>> rechercherParNom(@RequestParam String nom) {
        return ResponseEntity.ok(service.getFournisseursByNom(nom));
    }


    // ==================== methode pour gerer les erreurs ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}