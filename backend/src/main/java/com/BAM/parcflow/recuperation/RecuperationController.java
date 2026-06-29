package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.materiel.MaterielDTO;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recuperations")
public class RecuperationController {

    private final RecuperationService service;

    public RecuperationController(RecuperationService service) {
        this.service = service;
    }

    // ── Lecture ───────────────────────────────────────────────────

    /* Toutes les récupérations (gestionnaire) */
    @GetMapping
    public Page<RecuperationDTO> getAll(
            @RequestParam(defaultValue = "0")    int    page,
            @RequestParam(defaultValue = "10")   int    size,
            @RequestParam(defaultValue = "dateRecuperation") String sortBy,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(defaultValue = "")     String search,
            @RequestParam(defaultValue = "")     String statut) {
        return service.getRecuperations(page, size, sortBy, direction, search, statut);
    }

    @GetMapping("/{id}")
    public RecuperationDTO getById(@PathVariable Integer id) {
        return service.getRecuperationById(id);
    }

    /* Récupérations d'un gestionnaire */
    @GetMapping("/gestionnaire/{gestionnaireId}")
    public Page<RecuperationDTO> getByGestionnaire(
            @PathVariable Integer gestionnaireId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return service.getRecuperationsByGestionnaire(gestionnaireId, page, size, search, statut);
    }

    /* Récupérations ayant des lignes sur un site source donné */
    @GetMapping("/site/{siteId}")
    public Page<RecuperationDTO> getBySite(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return service.getRecuperationsPourSite(siteId, page, size, search, statut);
    }

    /* Récupérations dont le site destination est celui indiqué */
    @GetMapping("/site-destination/{siteId}")
    public Page<RecuperationDTO> getBySiteDestination(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String statut) {
        return service.getRecuperationsPourSiteDestination(siteId, page, size, statut);
    }

    @GetMapping("/fournisseur/{fournisseurId}")
    public Page<RecuperationDTO> getByFournisseur(
            @PathVariable Integer fournisseurId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String statut) {
        return service.getRecuperationsPourFournisseur(fournisseurId, page, size, statut);
    }

    /* Récupérations liées à un ticket */
    @GetMapping("/ticket/{ticketId}")
    public List<RecuperationDTO> getByTicket(@PathVariable Integer ticketId) {
        return service.getRecuperationsByTicket(ticketId);
    }

    /* Instances disponibles pour un modèle + site source */
    @GetMapping("/instances-disponibles")
    public List<MaterielDTO> getInstancesDisponibles(
            @RequestParam Integer modeleId,
            @RequestParam Integer siteId) {
        return service.getInstancesDisponibles(modeleId, siteId);
    }

    /* Statistiques */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return service.getStats();
    }

    // ── Mutation ──────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<RecuperationDTO> create(@Valid @RequestBody RecuperationDTO dto) {
        return ResponseEntity.ok(service.creerRecuperation(dto));
    }

    /*
      Passer en cours — appelé par le correspondant du site source.
     */
    @PutMapping("/{id}/en-cours")
    public ResponseEntity<RecuperationDTO> passerEnCours(
            @PathVariable Integer id,
            @RequestParam Integer siteId) {
        return ResponseEntity.ok(service.passerEnCours(id, siteId));
    }

    /*
    Confirmer la réception — appelé par le correspondant du site destination.
     */
    @PutMapping("/{id}/reception")
    public ResponseEntity<RecuperationDTO> confirmerReception(
            @PathVariable Integer id,
            @RequestParam Integer utilisateurId,
            @RequestBody(required = false) List<String> serielIds) {
        return ResponseEntity.ok(service.confirmerReception(id, utilisateurId, serielIds));
    }


    @PutMapping("/{id}/annuler")
    public ResponseEntity<RecuperationDTO> annuler(
            @PathVariable Integer id,
            @RequestParam Integer gestionnaireId,
            @RequestParam(required = false) String motif) {
        return ResponseEntity.ok(service.annulerRecuperation(id, gestionnaireId, motif));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        service.supprimerRecuperation(id);
        return ResponseEntity.noContent().build();
    }

    // ── Gestion des conflits ──────────────────────────────────────

    @ExceptionHandler(RecuperationConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(RecuperationConflictException ex) {
        return ResponseEntity.status(409)
                .body(Map.of(
                        "message",         ex.getMessage(),
                        "numeroExistant",  ex.getNumeroExistant()
                ));
    }
}