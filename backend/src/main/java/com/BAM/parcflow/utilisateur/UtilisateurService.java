package com.BAM.parcflow.utilisateur;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.fournisseur.FournisseurRepository;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.site.SiteRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class UtilisateurService {

    private final UtilisateurRepository repo;
    private final PasswordEncoder passwordEncoder;
    private final FournisseurRepository fournisseurRepo;
    private final SiteRepository siteRepo;
    private final ApplicationEventPublisher eventPublisher;

    public UtilisateurService(UtilisateurRepository repo,
                              PasswordEncoder passwordEncoder,
                              FournisseurRepository fournisseurRepo,
                              SiteRepository siteRepo,
                              ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
        this.fournisseurRepo = fournisseurRepo;
        this.siteRepo = siteRepo;
        this.eventPublisher = eventPublisher;
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE
    // ══════════════════════════════════════════════════════════════

    public Page<UtilisateurDTO> getUtilisateurs(int page, int size, String sortBy, String direction, String search, String role) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasRole   = role   != null && !role.isBlank();

        if (hasSearch && hasRole)
            return repo.searchUtilisateursByRole(search, Role.valueOf(role), pageable)
                    .map(UtilisateurDTO::fromEntity);
        if (hasRole)
            return repo.findByRole(Role.valueOf(role), pageable)
                    .map(UtilisateurDTO::fromEntity);
        if (hasSearch)
            return repo.searchUtilisateurs(search, pageable)
                    .map(UtilisateurDTO::fromEntity);

        return repo.findAll(pageable).map(UtilisateurDTO::fromEntity);
    }

    public UtilisateurDTO getUtilisateurById(Integer id) {
        return repo.findById(id).map(UtilisateurDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
    }

    public List<UtilisateurDTO> getUtilisateurByNom(String nom) {
        return repo.findByNomContainingIgnoreCase(nom).stream()
                .map(UtilisateurDTO::fromEntity).collect(Collectors.toList());
    }

    public List<UtilisateurDTO> getUtilisateurByPrenom(String prenom) {
        return repo.findByPrenomContainingIgnoreCase(prenom).stream()
                .map(UtilisateurDTO::fromEntity).collect(Collectors.toList());
    }

    public Page<UtilisateurDTO> getUtilisateurByRole(Role role, int page, int size) {
        return repo.findByRole(role, PageRequest.of(page, size, Sort.by("nom").ascending()))
                .map(UtilisateurDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<UtilisateurDTO> getDemandeursBySite(Integer siteId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("nom").ascending());
        return repo.findByRoleAndSite_Id(Role.Demandeur, siteId, pageable)
                .map(UtilisateurDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<UtilisateurDTO> getAgentsSecuriteBySite(Integer siteId) {
        return repo.findAgentsSecuriteBySiteId(siteId).stream()
                .map(UtilisateurDTO::fromEntity)
                .collect(Collectors.toList());
    }

    public UtilisateurDTO getUtilisateurByEmail(String email) {
        return repo.findByEmail(email).map(UtilisateurDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + email));
    }

    public boolean emailExists(String email) { return repo.existsByEmail(email); }

    public List<UtilisateurDTO> getUtilisateursParStatut(CompteStatut statut) {
        return repo.findByStatut(statut).stream()
                .map(UtilisateurDTO::fromEntity).collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public UtilisateurDTO addUtilisateur(Utilisateur utilisateur,
                                         Integer fournisseurId,
                                         Integer siteId,
                                         List<Integer> siteIds) {
        if (utilisateur.getPassword() == null || utilisateur.getPassword().isBlank())
            throw new RuntimeException("Le mot de passe est obligatoire");
        if (repo.existsByEmail(utilisateur.getEmail()))
            throw new RuntimeException("Email déjà utilisé");

        appliquerAssociations(utilisateur, fournisseurId, siteId, siteIds);
        utilisateur.setPassword(passwordEncoder.encode(utilisateur.getPassword()));

        UtilisateurDTO result = UtilisateurDTO.fromEntity(repo.save(utilisateur));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/utilisateurs", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  MISE À JOUR
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public UtilisateurDTO updateUtilisateur(Utilisateur utilisateur,
                                            Integer fournisseurId,
                                            Integer siteId,
                                            List<Integer> siteIds) {
        Utilisateur existing = repo.findById(utilisateur.getId())
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        if (utilisateur.getEmail() != null && !utilisateur.getEmail().equals(existing.getEmail())) {
            if (repo.existsByEmail(utilisateur.getEmail()))
                throw new RuntimeException("Email déjà utilisé par un autre utilisateur");
            existing.setEmail(utilisateur.getEmail());
        }

        if (utilisateur.getNom()    != null) existing.setNom(utilisateur.getNom());
        if (utilisateur.getPrenom() != null) existing.setPrenom(utilisateur.getPrenom());
        if (utilisateur.getStatut() != null) existing.setStatut(utilisateur.getStatut());
        if (utilisateur.getRole()   != null) existing.setRole(utilisateur.getRole());
        if (utilisateur.getMiniRole() != null) existing.setMiniRole(utilisateur.getMiniRole());

        existing.setFournisseur(null);
        existing.setSite(null);
        appliquerAssociations(existing, fournisseurId, siteId, siteIds);

        if (utilisateur.getPassword() != null && !utilisateur.getPassword().isBlank())
            existing.setPassword(passwordEncoder.encode(utilisateur.getPassword()));

        UtilisateurDTO result = UtilisateurDTO.fromEntity(repo.save(existing));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/utilisateurs", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public void deleteUtilisateur(Integer id) {
        repo.deleteById(id);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/utilisateurs", "refresh"));
    }

    // ══════════════════════════════════════════════════════════════
    //  STATUT
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public UtilisateurDTO activerCompte(Integer id) {

        return changerStatut(id, CompteStatut.ACTIF);
    }

    @Transactional
    public UtilisateurDTO desactiverCompte(Integer id) {
        return changerStatut(id, CompteStatut.INACTIF);
    }

    @Transactional
    public UtilisateurDTO bloquerCompte(Integer id) {
        return changerStatut(id, CompteStatut.BLOQUE);
    }

    private UtilisateurDTO changerStatut(Integer id, CompteStatut statut) {
        Utilisateur u = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + id));
        u.setStatut(statut);

        UtilisateurDTO result = UtilisateurDTO.fromEntity(repo.save(u));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/utilisateurs", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  STATISTIQUES
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public Map<String, Object> getStatsUtilisateurs() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total",    repo.count());
        stats.put("actifs",   repo.countByStatut(CompteStatut.ACTIF));
        stats.put("inactifs", repo.countByStatut(CompteStatut.INACTIF));
        stats.put("bloques",  repo.countByStatut(CompteStatut.BLOQUE));

        List<Map<String, Object>> parRole = Arrays.stream(Role.values())
                .map(r -> Map.<String, Object>of("role", r.name(), "count", repo.countByRole(r)))
                .collect(Collectors.toList());
        stats.put("parRole", parRole);

        stats.put("recentUsers", repo.findTop5ByOrderByDateCreationDesc().stream()
                .map(UtilisateurDTO::fromEntity).collect(Collectors.toList()));
        return stats;
    }

    // ══════════════════════════════════════════════════════════════
    //  MÉTHODE PRIVÉE — logique d'association centralisée
    // ══════════════════════════════════════════════════════════════

    private void appliquerAssociations(Utilisateur u,
                                       Integer fournisseurId,
                                       Integer siteId,
                                       List<Integer> siteIds) {
        Role role = u.getRole();
        if (role == null) return;

        switch (role) {

            case Prestataire -> {
                if (fournisseurId == null)
                    throw new RuntimeException("Un Prestataire doit être lié à un Fournisseur");
                Fournisseur f = fournisseurRepo.findById(fournisseurId)
                        .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé : " + fournisseurId));
                u.setFournisseur(f);
                u.setSite(null);
            }

            case Correspondant_informatique -> {
                if (siteId == null)
                    throw new RuntimeException("Un Correspondant doit être lié à un site (siteId obligatoire)");
                Site site = siteRepo.findById(siteId)
                        .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteId));
                u.setSite(site);
                u.setFournisseur(null);
            }


            case Gestionnaire_parc -> {
                u.setFournisseur(null);
                u.setSite(null);
                // miniRole est déjà porté par l'entité, on ne le touche pas
                if (u.getMiniRole() == null) {
                    u.setMiniRole(MiniRole.Standard);
                }
            }

            case Demandeur -> {
                if (siteId == null)
                    throw new RuntimeException("Un Demandeur doit être rattaché à un site (siteId obligatoire)");
                Site site = siteRepo.findById(siteId)
                        .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteId));
                u.setSite(site);
                u.setFournisseur(null);
            }

            case Agent_Securite -> {
                if (siteId == null)
                    throw new RuntimeException("Un Agent de sécurité doit être rattaché à un site (siteId obligatoire)");
                Site site = siteRepo.findById(siteId)
                        .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteId));
                u.setSite(site);
                u.setFournisseur(null);
                u.setMiniRole(MiniRole.Standard);
            }

            default -> {
                u.setFournisseur(null);
                u.setSite(null);
                if (u.getRole() != Role.Gestionnaire_parc) {
                    u.setMiniRole(MiniRole.Standard);
                }
            }
        }
    }
}