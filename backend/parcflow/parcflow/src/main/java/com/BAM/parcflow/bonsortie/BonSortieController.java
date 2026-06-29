package com.BAM.parcflow.bonsortie;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bons-sortie")
public class BonSortieController {

    private final BonSortieService    bonSortieService;
    private final BonSortiePdfService pdfService;

    public BonSortieController(BonSortieService bonSortieService,
                               BonSortiePdfService pdfService) {
        this.bonSortieService = bonSortieService;
        this.pdfService       = pdfService;
    }

    // ── Lecture ───────────────────────────────────────────────────

    @GetMapping("/en-attente-niv1")
    public ResponseEntity<List<BonSortieDTO>> getBonsEnAttenteNiv1() {
        return ResponseEntity.ok(bonSortieService.getBonsEnAttenteNiv1());
    }

    @GetMapping("/visibles-niv2")
    public ResponseEntity<List<BonSortieDTO>> getBonsVisiblesNiv2() {
        return ResponseEntity.ok(bonSortieService.getBonsVisiblesNiv2());
    }

    @GetMapping("/agent-securite/{siteId}")
    public ResponseEntity<List<BonSortieDTO>> getBonsAgentSecurite(
            @PathVariable Integer siteId) {
        return ResponseEntity.ok(bonSortieService.getBonsVisiblesAgentSecurite(siteId));
    }

    @GetMapping("/agent-destination/{siteId}")
    public ResponseEntity<List<BonSortieDTO>> getBonsAgentDestination(
            @PathVariable Integer siteId) {
        return ResponseEntity.ok(bonSortieService.getBonsVisiblesAgentDestination(siteId));
    }

    @GetMapping("/commande/{commandeId}")
    public ResponseEntity<BonSortieDTO> getByCommande(@PathVariable Integer commandeId) {
        return ResponseEntity.ok(bonSortieService.getBonByCommande(commandeId));
    }

    // ── PDF ───────────────────────────────────────────────────────

    /**
     * Téléchargement du PDF (Content-Disposition: attachment).
     * GET /api/bons-sortie/{id}/pdf
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Integer id) {
        byte[] pdf = pdfService.genererPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"bon-sortie-" + id + ".pdf\"")
                .body(pdf);
    }

    /**
     * Visualisation inline du PDF (Content-Disposition: inline).
     * GET /api/bons-sortie/{id}/pdf/view
     * Utilisé par le viewer Angular (iframe / object tag).
     */
    @GetMapping("/{id}/pdf/view")
    public ResponseEntity<byte[]> viewPdf(@PathVariable Integer id) {
        byte[] pdf = pdfService.genererPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"bon-sortie-" + id + ".pdf\"")
                .body(pdf);
    }

    // ── Actions ───────────────────────────────────────────────────

    @PostMapping("/{id}/valider-niv1")
    public ResponseEntity<BonSortieDTO> validerNiv1(
            @PathVariable Integer id,
            @RequestParam Integer utilisateurId) {
        return ResponseEntity.ok(bonSortieService.validerNiv1(id, utilisateurId));
    }

    @PostMapping("/{id}/valider-niv2")
    public ResponseEntity<BonSortieDTO> validerNiv2(
            @PathVariable Integer id,
            @RequestParam Integer utilisateurId) {
        return ResponseEntity.ok(bonSortieService.validerNiv2(id, utilisateurId));
    }

    @PostMapping("/{id}/valider-agent")
    public ResponseEntity<BonSortieDTO> validerAgent(
            @PathVariable Integer id,
            @RequestParam Integer utilisateurId) {
        return ResponseEntity.ok(bonSortieService.validerAgentSecurite(id, utilisateurId));
    }

    // ── Gestion erreurs ───────────────────────────────────────────

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleError(RuntimeException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}