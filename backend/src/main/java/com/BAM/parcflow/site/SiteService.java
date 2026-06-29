package com.BAM.parcflow.site;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SiteService {

    private final SiteRepository repo;
    private final UtilisateurRepository utilisateurRepo;
    private final ApplicationEventPublisher eventPublisher;

    public SiteService(SiteRepository repo, UtilisateurRepository utilisateurRepo, ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.utilisateurRepo = utilisateurRepo;
        this.eventPublisher = eventPublisher;
    }

    // ==================== methode utilise dans create/update/delete ====================

    public Page<SiteDTO> getSites(int page, int size, String sortBy, String direction, String search) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        if (search != null && !search.isBlank())
            return repo.searchSites(search, pageable).map(SiteDTO::fromEntity);
        return repo.findAll(pageable).map(SiteDTO::fromEntity);
    }

    public SiteDTO getSiteById(Integer id) {
        return repo.findById(id)
                .map(SiteDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Site non trouvé avec l'ID: " + id));
    }

    public List<SiteDTO> getSitesByNom(String nom) {
        return repo.findByNomContainingIgnoreCase(nom)
                .stream()
                .map(SiteDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public SiteDTO addSite(Site site) {
        if (repo.existsByNom(site.getNom())) {
            throw new RuntimeException("Un site avec ce nom existe déjà");
        }
        SiteDTO result = SiteDTO.fromEntity(repo.save(site));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));
        return result;
    }

    @Transactional
    public SiteDTO updateSite(Integer id, Site site) {
        Site existing = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Site non trouvé avec l'ID: " + id));

        if (!existing.getNom().equals(site.getNom())
                && repo.existsByNom(site.getNom())) {
            throw new RuntimeException("Un site avec ce nom existe déjà");
        }

        existing.setNom(site.getNom());
        SiteDTO result = SiteDTO.fromEntity(repo.save(existing));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));
        return result;
    }

    // ==================== DELETE avec blocage si correspondants liés ====================

    public int countCorrespondantsLies(Integer siteId) {
        Site site = repo.findById(siteId)
                .orElseThrow(() -> new RuntimeException("Site non trouvé avec l'ID: " + siteId));
        return utilisateurRepo.findBySite(site).size();
    }

    @Transactional
    public void deleteSite(Integer id) {
        Site site = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Site non trouvé avec l'ID: " + id));

        List<com.BAM.parcflow.utilisateur.Utilisateur> correspondantsLies =
                utilisateurRepo.findBySite(site);

        // Blocage : impossible de supprimer si des correspondants sont encore liés
        if (!correspondantsLies.isEmpty()) {
            throw new RuntimeException(
                    "Impossible de supprimer le site '" + site.getNom() + "' : "
                            + correspondantsLies.size() + " correspondant(s) y sont encore rattaché(s). "
                            + "Veuillez d'abord supprimer ou réaffecter ces correspondants."
            );
        }

        repo.delete(site);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/referentiels", "refresh"));
    }
}