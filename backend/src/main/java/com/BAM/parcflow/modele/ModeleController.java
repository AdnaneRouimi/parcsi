package com.BAM.parcflow.modele;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/modeles")
public class ModeleController {

    private final ModeleService service;

    public ModeleController(ModeleService service) {
        this.service = service;
    }

    // ==================== methode utilise dans create update delete ====================

    @GetMapping
    public ResponseEntity<Page<ModeleDTO>> getModeles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Integer typeId) {

        return ResponseEntity.ok(service.getModeles(page, size, sortBy, direction, search, typeId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModeleDTO> getModeleById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getModeleById(id));
    }

    @PostMapping
    public ResponseEntity<ModeleDTO> createModele(@Valid @RequestBody ModeleDTO dto) {
        ModeleDTO created = service.addModele(dto.toEntity(), dto.getTypeId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ModeleDTO> updateModele(
            @PathVariable Integer id,
            @Valid @RequestBody ModeleDTO dto) {

        return ResponseEntity.ok(service.updateModele(id, dto.toEntity(), dto.getTypeId()));
    }

    // ==================== methode delete ====================

    @GetMapping("/{id}/stocks-count")
    public ResponseEntity<Map<String, Object>> countStocksLies(@PathVariable Integer id) {
        int count = service.countStocksLies(id);
        boolean peutSupprimer = count == 0;
        String message = peutSupprimer
                ? "Aucun stock lié. La suppression est possible."
                : "Suppression impossible : " + count + " entrée(s) de stock rattachées à ce modèle.";

        return ResponseEntity.ok(Map.of(
                "count", count,
                "peutSupprimer", peutSupprimer,
                "message", message
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteModele(@PathVariable Integer id) {
        service.deleteModele(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== methode recherche ====================

    @GetMapping("/recherche")
    public ResponseEntity<List<ModeleDTO>> rechercherParNom(@RequestParam String nom) {
        return ResponseEntity.ok(service.getModelesByNom(nom));
    }

    @GetMapping("/par-type/{typeId}")
    public ResponseEntity<Page<ModeleDTO>> getModelesByType(
            @PathVariable Integer typeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(service.getModelesByType(typeId, page, size));
    }

    // ==================== methode de gestion d'erreur ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}