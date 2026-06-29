package com.BAM.parcflow.ticket;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    // ==================== CRUD ====================

    @GetMapping
    public ResponseEntity<Page<TicketDTO>> getTickets(
            @RequestParam(defaultValue = "0")             int    page,
            @RequestParam(defaultValue = "10")            int    size,
            @RequestParam(defaultValue = "dateCreation")  String sortBy,
            @RequestParam(defaultValue = "desc")          String direction,
            @RequestParam(defaultValue = "")              String search,
            @RequestParam(defaultValue = "")              String type,
            @RequestParam(defaultValue = "")              String statut) {
        return ResponseEntity.ok(service.getTickets(page, size, sortBy, direction, search, type, statut));
    }



    // ==================== VUES PAR ACTEUR ====================

    // Demandeur — ses propres tickets
    @GetMapping("/demandeur/{demandeurId}")
    public ResponseEntity<Page<TicketDTO>> getTicketsByDemandeur(
            @PathVariable Integer demandeurId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String type,
            @RequestParam(defaultValue = "") String statut) {
        return ResponseEntity.ok(service.getTicketsByDemandeur(demandeurId, page, size, search, type, statut));
    }

    // Correspondant direction — tous les tickets incident ouverts (file commune)
    @GetMapping("/incidents-ouverts")
    public ResponseEntity<Page<TicketDTO>> getTicketsIncidentOuverts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsIncidentOuverts(page, size));
    }

    // Gestionnaire — tous les tickets commande ouverts (file commune)
    @GetMapping("/commandes-ouvertes")
    public ResponseEntity<Page<TicketDTO>> getTicketsCommandeOuverts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsCommandeOuverts(page, size));
    }

    // Gestionnaire — tous les tickets récupération ouverts (file commune)
    @GetMapping("/recuperations-ouvertes")
    public ResponseEntity<Page<TicketDTO>> getTicketsRecuperationOuverts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsRecuperationOuverts(page, size));
    }

    // Liste simple récupérations ouvertes — pour select lors création
    @GetMapping("/recuperations-ouvertes/liste")
    public ResponseEntity<List<TicketDTO>> getTicketsRecuperationOuvertsList() {
        return ResponseEntity.ok(service.getTicketsRecuperationOuvertsList());
    }

    // Liste simple commandes ouvertes — pour select lors création commande
    @GetMapping("/commandes-ouvertes/liste")
    public ResponseEntity<List<TicketDTO>> getTicketsCommandeOuvertsList() {
        return ResponseEntity.ok(service.getTicketsCommandeOuvertsList());
    }

    // Tickets pris en charge par un correspondant
    @GetMapping("/correspondant/{correspondantId}")
    public ResponseEntity<Page<TicketDTO>> getTicketsByCorrespondant(
            @PathVariable Integer correspondantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsByCorrespondant(correspondantId, page, size));
    }

    // Tickets pris en charge par un gestionnaire
    @GetMapping("/gestionnaire/{gestionnaireId}")
    public ResponseEntity<Page<TicketDTO>> getTicketsByGestionnaire(
            @PathVariable Integer gestionnaireId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsByGestionnaire(gestionnaireId, page, size));
    }

    @GetMapping("/statut/{statut}")
    public ResponseEntity<Page<TicketDTO>> getTicketsByStatut(
            @PathVariable StatutTicket statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(service.getTicketsByStatut(statut, page, size));
    }



    @GetMapping("/{id}")
    public ResponseEntity<TicketDTO> getTicketById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getTicketById(id));
    }

    @PostMapping
    public ResponseEntity<TicketDTO> creerTicket(@Valid @RequestBody TicketDTO dto) {
        return new ResponseEntity<>(service.creerTicket(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TicketDTO> modifierTicket(
            @PathVariable Integer id,
            @RequestBody TicketDTO dto) {
        return ResponseEntity.ok(service.modifierTicket(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTicket(@PathVariable Integer id) {
        service.deleteTicket(id);
        return ResponseEntity.noContent().build();
    }



    // ==================== ACTIONS MÉTIER ====================

    // Correspondant direction prend en charge et accepte un ticket incident
    @PostMapping("/{ticketId}/accepter-correspondant")
    public ResponseEntity<TicketDTO> accepterParCorrespondant(
            @PathVariable Integer ticketId,
            @RequestParam Integer correspondantId,
            @RequestParam(required = false) String commentaire) {
        return ResponseEntity.ok(service.accepterParCorrespondant(ticketId, correspondantId, commentaire));
    }

    // Gestionnaire prend en charge et accepte un ticket commande
    @PostMapping("/{ticketId}/accepter-gestionnaire")
    public ResponseEntity<TicketDTO> accepterParGestionnaire(
            @PathVariable Integer ticketId,
            @RequestParam Integer gestionnaireId) {
        return ResponseEntity.ok(service.accepterParGestionnaire(ticketId, gestionnaireId));
    }

    // les tickets accepter par gestionnaire
    @GetMapping("/acceptes-gestionnaire/{gestionnaireId}")
    public ResponseEntity<List<TicketDTO>> getTicketsAcceptesParGestionnaire(
            @PathVariable Integer gestionnaireId) {
        return ResponseEntity.ok(service.getTicketsAcceptesParGestionnaire(gestionnaireId));
    }

    // Gestionnaire s'assigne sur un ticket incident accepté par correspondant
    @PostMapping("/{ticketId}/assigner-gestionnaire")
    public ResponseEntity<TicketDTO> assignerGestionnaireIncident(
            @PathVariable Integer ticketId,
            @RequestParam Integer gestionnaireId) {
        return ResponseEntity.ok(service.assignerGestionnaireIncident(ticketId, gestionnaireId));
    }

    // Refus — correspondant (incident) ou gestionnaire (commande)
    @PostMapping("/{ticketId}/refuser")
    public ResponseEntity<TicketDTO> refuser(
            @PathVariable Integer ticketId,
            @RequestParam Integer acteurId,
            @RequestParam String commentaire) {
        return ResponseEntity.ok(service.refuser(ticketId, acteurId, commentaire));
    }

    // Passage en_cours — appelé par CommandeService ou IncidentService
    @PostMapping("/{id}/en-cours")
    public ResponseEntity<TicketDTO> passerEnCours(@PathVariable Integer id) {
        return ResponseEntity.ok(service.passerEnCours(id));
    }

    // Passage traite — appelé par CommandeService ou IncidentService
    @PostMapping("/{id}/traiter")
    public ResponseEntity<TicketDTO> marquerTraite(@PathVariable Integer id) {
        return ResponseEntity.ok(service.marquerTraite(id));
    }

    // ==================== STATISTIQUES ====================

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(service.getStats());
    }

    // ==================== GESTION DES ERREURS ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }
}