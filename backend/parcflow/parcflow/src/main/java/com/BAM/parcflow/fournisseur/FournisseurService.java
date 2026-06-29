package com.BAM.parcflow.fournisseur;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class FournisseurService {

    private final FournisseurRepository repo;
    private final UtilisateurRepository utilisateurRepo;
    private final ApplicationEventPublisher eventPublisher;

    public FournisseurService(FournisseurRepository repo, UtilisateurRepository utilisateurRepo, ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.utilisateurRepo = utilisateurRepo;
        this.eventPublisher = eventPublisher;
    }

    // ==================== CRUD ====================

    public Page<FournisseurDTO> getFournisseurs(int page, int size, String sortBy, String direction, String search) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        if (search != null && !search.isBlank())
            return repo.searchFournisseurs(search, pageable).map(FournisseurDTO::fromEntity);

        return repo.findAll(pageable).map(FournisseurDTO::fromEntity);
    }

    public FournisseurDTO getFournisseurById(Integer id) {
        return repo.findById(id)
                .map(FournisseurDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + id));
    }

    public List<FournisseurDTO> getFournisseursByNom(String nom) {
        return repo.findByNomContainingIgnoreCase(nom)
                .stream()
                .map(FournisseurDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public FournisseurDTO addFournisseur(Fournisseur fournisseur) {
        if (repo.existsByNom(fournisseur.getNom())) {
            throw new RuntimeException("Un fournisseur avec ce nom existe déjà");
        }
        FournisseurDTO result = FournisseurDTO.fromEntity(repo.save(fournisseur));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));
        return result;
    }

    @Transactional
    public FournisseurDTO updateFournisseur(Integer id, Fournisseur fournisseur) {
        Fournisseur existing = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + id));

        if (!existing.getNom().equals(fournisseur.getNom())
                && repo.existsByNom(fournisseur.getNom())) {
            throw new RuntimeException("Un fournisseur avec ce nom existe déjà");
        }

        existing.setNom(fournisseur.getNom());
        FournisseurDTO result = FournisseurDTO.fromEntity(repo.save(existing));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));
        return result;
    }

    // ==================== DELETE avec cascade applicative ====================


    public int countPrestatairesLies(Integer fournisseurId) {
        Fournisseur fournisseur = repo.findById(fournisseurId)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + fournisseurId));
        return utilisateurRepo.findByFournisseur(fournisseur).size();
    }


    @Transactional
    public DeleteFournisseurResult deleteFournisseur(Integer id) {
        Fournisseur fournisseur = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + id));

        List<Utilisateur> prestatairesLies = utilisateurRepo.findByFournisseur(fournisseur);
        int nbSupprimes = prestatairesLies.size();

        // 1. Supprimer d'abord les prestataires liés
        utilisateurRepo.deleteAll(prestatairesLies);

        // 2. Puis supprimer le fournisseur
        repo.delete(fournisseur);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));

        return new DeleteFournisseurResult(fournisseur.getNom(), nbSupprimes);
    }

    // ==================== DTO résultat de suppression ====================

    public record DeleteFournisseurResult(String nomFournisseur, int nbPrestatairesSupprimes) {}
}