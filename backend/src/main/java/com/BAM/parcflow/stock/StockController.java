package com.BAM.parcflow.stock;

import com.BAM.parcflow.fournisseur.FournisseurDTO;
import com.BAM.parcflow.site.SiteDTO;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }


    //  CRUD


    @GetMapping
    public ResponseEntity<Page<StockDTO>> getStocks(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "10")  int size,
            @RequestParam(defaultValue = "id")  String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return ResponseEntity.ok(service.getStocks(page, size, sortBy, direction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockDTO> getStockById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getStockById(id));
    }

    @PostMapping
    public ResponseEntity<StockDTO> createStock(@Valid @RequestBody StockDTO dto) {
        StockDTO created = service.addStock(dto.toEntity(), dto.getModeleId(),
                dto.getSourceId(), dto.getFournisseurId(), dto.getSerielIds());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StockDTO> updateStock(
            @PathVariable Integer id,
            @Valid @RequestBody StockDTO dto) {
        return ResponseEntity.ok(service.updateStock(id, dto.toEntity(),
                dto.getModeleId(), dto.getSourceId(), dto.getFournisseurId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStock(@PathVariable Integer id) {
        service.deleteStock(id);
        return ResponseEntity.noContent().build();
    }


    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(service.getStats());
    }

    @GetMapping("/stats/top-modeles")
    public ResponseEntity<List<Map<String, Object>>> getTopModeles(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(service.getTopModelesByQte(limit));
    }


    //  FILTRES


    @GetMapping("/par-modele/{modeleId}")
    public ResponseEntity<Page<StockDTO>> getStocksByModele(
            @PathVariable Integer modeleId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getStocksByModele(modeleId, page, size));
    }

    @GetMapping("/par-site")
    public ResponseEntity<Page<StockDTO>> getStocksBySite(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "10")  int size,
            @RequestParam(defaultValue = "id")  String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false)     Integer siteId,
            @RequestParam(defaultValue = "")    String search) {
        return ResponseEntity.ok(service.getStocksBySite(page, size, sortBy, direction, siteId, search));
    }

    @GetMapping("/par-fournisseur")
    public ResponseEntity<Page<StockDTO>> getStocksByFournisseur(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "10")  int size,
            @RequestParam(defaultValue = "id")  String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false)     Integer fournisseurId,
            @RequestParam(defaultValue = "")    String search) {
        return ResponseEntity.ok(service.getStocksByFournisseur(page, size, sortBy, direction, fournisseurId, search));
    }

    @GetMapping("/sites-disponibles")
    public ResponseEntity<List<SiteDTO>> getSitesDispo(
            @RequestParam Integer modeleId,
            @RequestParam int qte) {
        return ResponseEntity.ok(service.getSitesAvecStockSuffisant(modeleId, qte));
    }

    @GetMapping("/fournisseurs-disponibles")
    public ResponseEntity<List<FournisseurDTO>> getFournisseursDispo(
            @RequestParam Integer modeleId,
            @RequestParam int qte) {
        return ResponseEntity.ok(service.getFournisseursAvecStock(modeleId, qte));
    }

    //  GESTION QUANTITÉ


    @PatchMapping("/{id}/ajouter")
    public ResponseEntity<StockDTO> ajouterQuantite(
            @PathVariable Integer id,
            @RequestParam int delta,
            @RequestBody(required = false) java.util.List<String> serielIds) {
        return ResponseEntity.ok(service.ajouterQuantite(id, delta, serielIds));
    }

    @PatchMapping("/{id}/retirer")
    public ResponseEntity<StockDTO> retirerQuantite(
            @PathVariable Integer id,
            @RequestParam int delta,
            @RequestBody java.util.List<Integer> materielIds) {
        return ResponseEntity.ok(service.retirerQuantite(id, delta, materielIds));
    }

    // methodes pour reinstialliser stocks

    @PostMapping("/{id}/reset")
    public ResponseEntity<StockDTO> resetStock(@PathVariable Integer id) {
        return ResponseEntity.ok(service.resetStock(id));
    }


    @PostMapping("/reset-all")
    public ResponseEntity<Map<String, Object>> resetTousLesStocks() {
        int count = service.resetTousLesStocks();
        return ResponseEntity.ok(Map.of(
                "message", "Réinitialisation terminée",
                "stocksReinitialisés", count
        ));
    }

    // ══════════════════════════════════════════════════════════════
    //  GESTION DES ERREURS
    // ══════════════════════════════════════════════════════════════

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}