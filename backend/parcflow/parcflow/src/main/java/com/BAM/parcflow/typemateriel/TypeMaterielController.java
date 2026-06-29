package com.BAM.parcflow.typemateriel;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/types-materiel")
public class TypeMaterielController {

    private final TypeMaterielService service;

    public TypeMaterielController(TypeMaterielService service) {
        this.service = service;
    }

    // ==================== CRUD(create, update) ====================

    @GetMapping
    public ResponseEntity<Page<TypeMaterielDTO>> getTypes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "") String search) {

        return ResponseEntity.ok(service.getTypes(page, size, sortBy, direction, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TypeMaterielDTO> getTypeById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getTypeById(id));
    }

    @PostMapping
    public ResponseEntity<TypeMaterielDTO> createType(@Valid @RequestBody TypeMaterielDTO dto) {
        return new ResponseEntity<>(service.addType(dto.toEntity()), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TypeMaterielDTO> updateType(
            @PathVariable Integer id,
            @Valid @RequestBody TypeMaterielDTO dto) {

        return ResponseEntity.ok(service.updateType(id, dto.toEntity()));
    }

    // ==================== methode de suppression ====================

    @GetMapping("/{id}/modeles-count")
    public ResponseEntity<Map<String, Object>> countModelesLies(@PathVariable Integer id) {
        int count = service.countModelesLies(id);
        boolean peutSupprimer = count == 0;
        String message = peutSupprimer
                ? "Aucun modèle lié. La suppression est possible."
                : "Suppression impossible : " + count + " modèle(s) sont rattaché(s) à ce type.";

        return ResponseEntity.ok(Map.of(
                "count", count,
                "peutSupprimer", peutSupprimer,
                "message", message
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteType(@PathVariable Integer id) {
        service.deleteType(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== methode de recherche ====================

    @GetMapping("/recherche")
    public ResponseEntity<List<TypeMaterielDTO>> rechercherParNom(@RequestParam String nom) {
        return ResponseEntity.ok(service.getTypesByNom(nom));
    }

    // ==================== methode de gestion des erreurs  ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}