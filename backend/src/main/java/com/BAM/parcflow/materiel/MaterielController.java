package com.BAM.parcflow.materiel;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/materiels")
public class MaterielController {

    private final MaterielService service;

    public MaterielController(MaterielService service) {
        this.service = service;
    }

    // ══════════════════════════════════════════════════════════════
    //  VUE GESTIONNAIRE — parc global
    // ══════════════════════════════════════════════════════════════

    /*
      Tous les matériels actifs du parc : FONCTIONNEL + EN_MAINTENANCE + REFORME.
      EN_STOCK et EN_RESERVE sont exclus au niveau SQL
     */
    @GetMapping("/gestionnaire")
    public ResponseEntity<Page<MaterielDTO>> getAllMaterielsGestionnaire(
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search) {
        return ResponseEntity.ok(service.getAllMaterielsGestionnaire(page, size, search));
    }

    /*
      Matériels actifs filtrés par statut (FONCTIONNEL, EN_MAINTENANCE ou REFORME).
     */
    @GetMapping("/gestionnaire/statut/{statut}")
    public ResponseEntity<Page<MaterielDTO>> getByStatutGestionnaire(
            @PathVariable StatutMateriel statut,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search) {
        return ResponseEntity.ok(service.getMaterielsByStatutGestionnaire(statut, page, size, search));
    }


    /*
      Matériels EN_STOCK + EN_RESERVE d'un stock — vue admin drawer.
     */
    @GetMapping("/stock/{stockId}/stock-view")
    public ResponseEntity<Page<MaterielDTO>> getStockViewByStock(
            @PathVariable Integer stockId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                service.getMaterielsByStockEtStatuts(
                        stockId,
                        List.of(StatutMateriel.EN_STOCK, StatutMateriel.EN_RESERVE),
                        page, size));
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE — usage interne / autres vues
    // ══════════════════════════════════════════════════════════════


    @GetMapping
    public ResponseEntity<Page<MaterielDTO>> getAllMateriels(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "10")  int size) {
        return ResponseEntity.ok(service.getAllMateriels(page, size));
    }


    /* Matériels par statut */
    @GetMapping("/statut/{statut}")
    public ResponseEntity<Page<MaterielDTO>> getByStatut(
            @PathVariable StatutMateriel statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getMaterielsByStatut(statut, page, size));
    }

    /* Tous les matériels d'un stock (pour le drawer du stock) */
    @GetMapping("/stock/{stockId}")
    public ResponseEntity<Page<MaterielDTO>> getByStock(
            @PathVariable Integer stockId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getMaterielsByStock(stockId, page, size));
    }

    /* Matériels EN_STOCK d'un stock — interface Gestion Stock */
    @GetMapping("/stock/{stockId}/en-stock")
    public ResponseEntity<Page<MaterielDTO>> getEnStockByStock(
            @PathVariable Integer stockId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                service.getMaterielsByStockEtStatut(stockId, StatutMateriel.EN_STOCK, page, size));
    }

    /* Détail d'un matériel */
    @GetMapping("/{id}")
    public ResponseEntity<MaterielDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getMaterielById(id));
    }

    /*
      Matériels d'un site — FONCTIONNEL, EN_MAINTENANCE, REFORME uniquement.
     */
    @GetMapping("/site/{siteId}")
    public ResponseEntity<Page<MaterielDTO>> getBySite(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "12") int    size,
            @RequestParam(required = false)    StatutMateriel statut,
            @RequestParam(defaultValue = "")   String search) {
        return ResponseEntity.ok(service.getMaterielsBySite(siteId, statut, page, size, search));
    }

    /*
      Recherche par serielId — le correspondant tape l'ID physique
     */
    @GetMapping("/recherche")
    public ResponseEntity<MaterielDTO> rechercherParSerielId(@RequestParam String serielId) {
        return ResponseEntity.ok(service.rechercherParSerielId(serielId));
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION MANUELLE D'INSTANCES
    // ══════════════════════════════════════════════════════════════

    @PostMapping("/stock/{stockId}/instances")
    public ResponseEntity<List<MaterielDTO>> creerInstances(
            @PathVariable Integer stockId,
            @RequestParam int quantite,
            @RequestBody(required = false) List<String> serielIds) {
        return new ResponseEntity<>(
                service.creerInstancesStock(stockId, quantite, serielIds),
                HttpStatus.CREATED);
    }

    // ══════════════════════════════════════════════════════════════
    //  RÉCEPTION D'UN MATÉRIEL
    // ══════════════════════════════════════════════════════════════

    @PostMapping("/reception")
    public ResponseEntity<MaterielDTO> recevoirMateriel(
            @RequestBody ReceptionMaterielRequest req) {
        return ResponseEntity.ok(service.recevoirMateriel(req));
    }

    // ══════════════════════════════════════════════════════════════
    //  MISE À JOUR
    // ══════════════════════════════════════════════════════════════

    /* Compléter un serielId manquant */
    @PatchMapping("/{id}/seriel-id")
    public ResponseEntity<MaterielDTO> saisirSerielId(
            @PathVariable Integer id,
            @RequestParam String serielId) {
        return ResponseEntity.ok(service.saisirSerielId(id, serielId));
    }

    /* Changer le statut d'un matériel */
    @PatchMapping("/{id}/statut")
    public ResponseEntity<MaterielDTO> changerStatut(
            @PathVariable Integer id,
            @RequestParam StatutMateriel statut) {
        return ResponseEntity.ok(service.changerStatut(id, statut));
    }

    /* Déplacer un matériel vers un autre site */
    @PatchMapping("/{id}/site")
    public ResponseEntity<MaterielDTO> deplacerVers(
            @PathVariable Integer id,
            @RequestParam Integer siteId) {
        return ResponseEntity.ok(service.deplacerVers(id, siteId));
    }

    /* Affecter un matériel à un utilisateur */
    @PatchMapping("/{id}/utilisateur")
    public ResponseEntity<MaterielDTO> affecterUtilisateur(
            @PathVariable Integer id,
            @RequestParam Integer utilisateurId) {
        return ResponseEntity.ok(service.affecterUtilisateur(id, utilisateurId));
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMateriel(@PathVariable Integer id) {
        service.deleteMateriel(id);
        return ResponseEntity.noContent().build();
    }

    // ══════════════════════════════════════════════════════════════
    //  GESTION DES ERREURS
    // ══════════════════════════════════════════════════════════════

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}