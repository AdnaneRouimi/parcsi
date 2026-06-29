package com.BAM.parcflow.utilisateur;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    // ==================== Create/update/delate ====================

    @GetMapping
    public ResponseEntity<Page<UtilisateurDTO>> getUtilisateurs(
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "10")  int size,
            @RequestParam(defaultValue = "id")  String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(defaultValue = "")    String search,
            @RequestParam(defaultValue = "")    String role) {
        return ResponseEntity.ok(service.getUtilisateurs(page, size, sortBy, direction, search, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UtilisateurDTO> getUtilisateurById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getUtilisateurById(id));
    }

    @PostMapping
    public ResponseEntity<UtilisateurDTO> createUtilisateur(@Valid @RequestBody UtilisateurDTO dto) {
        Utilisateur utilisateur = dto.toEntity();
        UtilisateurDTO created = service.addUtilisateur(
                utilisateur, dto.getFournisseurId(), dto.getSiteId(), null);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UtilisateurDTO> updateUtilisateur(
            @PathVariable Integer id,
            @Valid @RequestBody UtilisateurDTO dto) {
        dto.setId(id);
        Utilisateur utilisateur = dto.toEntity();
        UtilisateurDTO updated = service.updateUtilisateur(
                utilisateur, dto.getFournisseurId(), dto.getSiteId(), null);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUtilisateur(@PathVariable Integer id) {
        service.deleteUtilisateur(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== methodes de recherche ====================

    @GetMapping("/recherche/nom")
    public ResponseEntity<List<UtilisateurDTO>> getUtilisateurByNom(@RequestParam String nom) {
        return ResponseEntity.ok(service.getUtilisateurByNom(nom));
    }

    @GetMapping("/recherche/prenom")
    public ResponseEntity<List<UtilisateurDTO>> getUtilisateurByPrenom(@RequestParam String prenom) {
        return ResponseEntity.ok(service.getUtilisateurByPrenom(prenom));
    }

    @GetMapping("/recherche/role")
    public ResponseEntity<Page<UtilisateurDTO>> getUtilisateurByRole(
            @RequestParam Role role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(service.getUtilisateurByRole(role, page, size));
    }

    @GetMapping("/site/{siteId}/demandeurs")
    public ResponseEntity<Page<UtilisateurDTO>> getDemandeursBySite(
            @PathVariable Integer siteId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(service.getDemandeursBySite(siteId, page, size));
    }

    @GetMapping("/site/{siteId}/agents-securite")
    public ResponseEntity<List<UtilisateurDTO>> getAgentsSecuriteBySite(
            @PathVariable Integer siteId) {
        return ResponseEntity.ok(service.getAgentsSecuriteBySite(siteId));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<UtilisateurDTO> getUtilisateurByEmail(@PathVariable String email) {
        return ResponseEntity.ok(service.getUtilisateurByEmail(email));
    }

    @GetMapping("/email-exists")
    public ResponseEntity<Boolean> checkEmailExists(@RequestParam String email) {
        return ResponseEntity.ok(service.emailExists(email));
    }

    // ==================== methodes pour gere statut ====================

    @GetMapping("/statut/{statut}")
    public ResponseEntity<List<UtilisateurDTO>> getUtilisateursParStatut(@PathVariable CompteStatut statut) {
        return ResponseEntity.ok(service.getUtilisateursParStatut(statut));
    }

    @PatchMapping("/{id}/activer")
    public ResponseEntity<UtilisateurDTO> activerCompte(@PathVariable Integer id) {
        return ResponseEntity.ok(service.activerCompte(id));
    }

    @PatchMapping("/{id}/desactiver")
    public ResponseEntity<UtilisateurDTO> desactiverCompte(@PathVariable Integer id) {
        return ResponseEntity.ok(service.desactiverCompte(id));
    }

    @PatchMapping("/{id}/bloquer")
    public ResponseEntity<UtilisateurDTO> bloquerCompte(@PathVariable Integer id) {
        return ResponseEntity.ok(service.bloquerCompte(id));
    }

    // ==================== gerer exception ====================

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    // ==================== methode pour stats ====================

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStatsUtilisateurs() {
        return ResponseEntity.ok(service.getStatsUtilisateurs());
    }
}