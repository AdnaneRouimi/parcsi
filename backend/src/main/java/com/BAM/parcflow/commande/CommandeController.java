package com.BAM.parcflow.commande;

import com.BAM.parcflow.materiel.MaterielDTO;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/commandes")
public class CommandeController {

    private final CommandeService service;

    public CommandeController(CommandeService service) {
        this.service = service;
    }

    // ══════════════════════════════════════════════════════════════
    //  CRUD — VUE GESTIONNAIRE
    // ══════════════════════════════════════════════════════════════

    @GetMapping
    public ResponseEntity<Page<CommandeDTO>> getCommandes(
            @RequestParam(defaultValue = "0")             int    page,
            @RequestParam(defaultValue = "10")            int    size,
            @RequestParam(defaultValue = "dateCommande")  String sortBy,
            @RequestParam(defaultValue = "desc")          String direction,
            @RequestParam(defaultValue = "")              String search,
            @RequestParam(defaultValue = "")              String statut) {
        return ResponseEntity.ok(service.getCommandes(page, size, sortBy, direction, search, statut));
    }

    @GetMapping("/{ticketSm}")
    public ResponseEntity<CommandeDTO> getCommandeById(@PathVariable Integer ticketSm) {
        return ResponseEntity.ok(service.getCommandeById(ticketSm));
    }

    @PostMapping
    public ResponseEntity<CommandeDTO> creerCommande(@Valid @RequestBody CommandeDTO dto) {
        return new ResponseEntity<>(service.creerCommande(dto), HttpStatus.CREATED);
    }

    // ══════════════════════════════════════════════════════════════
    //  VUES PAR STATUT / GESTIONNAIRE
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/statut/{statut}")
    public ResponseEntity<Page<CommandeDTO>> getByStatut(
            @PathVariable StatutCommande statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getCommandesByStatut(statut, page, size));
    }

    @GetMapping("/gestionnaire/{gestionnaireId}")
    public ResponseEntity<Page<CommandeDTO>> getByGestionnaire(
            @PathVariable Integer gestionnaireId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return ResponseEntity.ok(service.getCommandesByGestionnaire(gestionnaireId, page, size, search, statut));
    }

    // ══════════════════════════════════════════════════════════════
    //  VUES CORRESPONDANT SITE (lignes filtrées)
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/site/{siteId}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourSite(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return ResponseEntity.ok(service.getCommandesPourSite(siteId, page, size, search, statut));
    }


    @GetMapping("/site/{siteId}/statut/{statut}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourSiteEtStatut(
            @PathVariable Integer siteId,
            @PathVariable StatutCommande statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getCommandesPourSiteEtStatut(siteId, statut, page, size));
    }

    @GetMapping("/destination/{siteId}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourSiteDestination(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return ResponseEntity.ok(service.getCommandesPourSiteDestination(siteId, page, size, search, statut));
    }


    @GetMapping("/destination/{siteId}/statut/{statut}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourSiteDestinationEtStatut(
            @PathVariable Integer siteId,
            @PathVariable StatutCommande statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                service.getCommandesPourSiteDestinationEtStatut(siteId, statut, page, size));
    }

    // ══════════════════════════════════════════════════════════════
    //  VUES CORRESPONDANT FOURNISSEUR (lignes filtrées)
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/fournisseur/{fournisseurId}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourFournisseur(
            @PathVariable Integer fournisseurId,
            @RequestParam(defaultValue = "0")  int    page,
            @RequestParam(defaultValue = "10") int    size,
            @RequestParam(defaultValue = "")   String search,
            @RequestParam(defaultValue = "")   String statut) {
        return ResponseEntity.ok(service.getCommandesPourFournisseur(fournisseurId, page, size, search, statut));
    }


    @GetMapping("/fournisseur/{fournisseurId}/statut/{statut}")
    public ResponseEntity<Page<CommandeDTO>> getCommandesPourFournisseurEtStatut(
            @PathVariable Integer fournisseurId,
            @PathVariable StatutCommande statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getCommandesPourFournisseurEtStatut(
                fournisseurId, statut, page, size));
    }

    // ── Instances disponibles ─────────────────────────────────────

    @GetMapping("/instances-disponibles")
    public ResponseEntity<List<MaterielDTO>> getInstancesDisponibles(
            @RequestParam Integer modeleId,
            @RequestParam(required = false) Integer siteId,
            @RequestParam(required = false) Integer fournisseurId) {
        return ResponseEntity.ok(service.getInstancesDisponibles(modeleId, siteId, fournisseurId));
    }

    // ══════════════════════════════════════════════════════════════
    //  ACTIONS MÉTIER
    // ══════════════════════════════════════════════════════════════

    @PostMapping("/{commandeId}/en-cours")
    public ResponseEntity<CommandeDTO> passerEnCours(
            @PathVariable Integer commandeId,
            @RequestParam(required = false) Integer siteId,
            @RequestParam(required = false) Integer fournisseurId) {

        if (siteId == null && fournisseurId == null)
            throw new RuntimeException("Vous devez fournir siteId ou fournisseurId");
        if (siteId != null && fournisseurId != null)
            throw new RuntimeException("Fournissez siteId OU fournisseurId, pas les deux");

        return ResponseEntity.ok(service.passerEnCours(commandeId, siteId, fournisseurId));
    }

    @PostMapping("/{ticketSm}/livrer")
    public ResponseEntity<CommandeDTO> confirmerLivraison(
            @PathVariable Integer ticketSm,
            @RequestParam Integer utilisateurId,
            @RequestBody(required = false) List<String> serielIds) {
        return ResponseEntity.ok(service.confirmerLivraison(ticketSm, utilisateurId, serielIds));
    }

    @PostMapping("/{commandeId}/saisir-seriels")
    public ResponseEntity<List<MaterielDTO>> saisirSerielsApresLivraison(
            @PathVariable Integer commandeId,
            @RequestBody List<String> serielIds) {
        return ResponseEntity.ok(service.saisirSerielsApresLivraison(commandeId, serielIds));
    }

    @PostMapping("/{ticketSm}/annuler")
    public ResponseEntity<CommandeDTO> annuler(
            @PathVariable Integer ticketSm,
            @RequestParam Integer gestionnaireId,
            @RequestParam(required = false, defaultValue = "Annulation manuelle") String motif) {
        return ResponseEntity.ok(service.annulerCommande(ticketSm, gestionnaireId, motif));
    }

    @DeleteMapping("/{commandeId}")
    public ResponseEntity<Void> supprimerCommande(@PathVariable Integer commandeId) {
        service.supprimerCommande(commandeId);
        return ResponseEntity.noContent().build();
    }

    // ══════════════════════════════════════════════════════════════
    //  COMMANDES PAR TICKET
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/ticket/{ticketId}")
    public ResponseEntity<List<CommandeDTO>> getCommandesByTicket(
            @PathVariable Integer ticketId) {
        return ResponseEntity.ok(service.getCommandesByTicket(ticketId));
    }

    // ══════════════════════════════════════════════════════════════
    //  STATISTIQUES
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(service.getStats());
    }

    // ══════════════════════════════════════════════════════════════
    //  GESTION DES ERREURS
    // ══════════════════════════════════════════════════════════════

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(CommandeConflictException.class)
    public ResponseEntity<String> handleConflict(CommandeConflictException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.CONFLICT);
    }
}