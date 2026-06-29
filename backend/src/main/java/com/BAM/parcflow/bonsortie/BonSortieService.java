package com.BAM.parcflow.bonsortie;

import com.BAM.parcflow.commande.*;
import com.BAM.parcflow.config.DataChangedEvent;

import com.BAM.parcflow.recuperation.Recuperation;
import com.BAM.parcflow.recuperation.RecuperationRepository;
import com.BAM.parcflow.recuperation.StatutRecuperation;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.utilisateur.MiniRole;
import com.BAM.parcflow.utilisateur.Role;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import static com.BAM.parcflow.ticket.TypeTicket.commande;

@Service
@Transactional
public class BonSortieService {

    private final BonSortieRepository       bonSortieRepo;
    private final CommandeRepository        commandeRepo;
    private final RecuperationRepository recuperationRepo;
    private final UtilisateurRepository     utilisateurRepo;
    private final LigneCommandeRepository   ligneRepo;
    private final BonSortieMailService mailService;
    private final ApplicationEventPublisher eventPublisher;

    public BonSortieService(BonSortieRepository bonSortieRepo,
                            CommandeRepository commandeRepo,
                            RecuperationRepository recuperationRepo,
                            UtilisateurRepository utilisateurRepo,
                            LigneCommandeRepository ligneRepo,
                            BonSortieMailService mailService,
                            ApplicationEventPublisher eventPublisher) {
        this.bonSortieRepo   = bonSortieRepo;
        this.commandeRepo    = commandeRepo;
        this.recuperationRepo = recuperationRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.ligneRepo       = ligneRepo;
        this.mailService     = mailService;
        this.eventPublisher  = eventPublisher;
    }

    // ── Génération automatique ────────────────────────────────────

    public BonSortie genererBonSortie(Commande commande) {
        BonSortie bon = new BonSortie();
        bon.setCommande(commande);
        bon.setNumeroBon(genererNumeroBon());
        bon.setDateGeneration(LocalDateTime.now());
        bon.setStatut(StatutBonSortie.En_attente);
        BonSortie saved = bonSortieRepo.save(bon);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        return saved;
    }

    // ── Lecture ───────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BonSortieDTO> getBonsEnAttenteNiv1() {
        return bonSortieRepo.findByStatut(StatutBonSortie.En_attente).stream()
                .map(BonSortieDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BonSortieDTO> getBonsVisiblesNiv2() {
        return bonSortieRepo.findByStatutIn(
                        List.of(StatutBonSortie.Valide_niv1, StatutBonSortie.Valide_niv2)).stream()
                .map(BonSortieDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /*
      Bons visibles pour un agent sécurité d'un site donné.
      Il voit uniquement les bons dont la commande a AU MOINS une ligne
      dont le site source correspond à son site, et dont le bon est Valide_niv2.
     */
    @Transactional(readOnly = true)
    public List<BonSortieDTO> getBonsVisiblesAgentSecurite(Integer siteId) {
        return bonSortieRepo.findByStatutIn(
                        List.of(StatutBonSortie.Valide_niv2, StatutBonSortie.Valide_agent))
                .stream()
                .filter(bon -> {
                    // Cas commande : le site source est dans les lignes de commande
                    if (bon.getCommande() != null) {
                        return commandeContientSiteSource(bon.getCommande(), siteId);
                    }
                    // Cas récupération : le site source = site actuel des matériels
                    if (bon.getRecuperation() != null) {
                        return bon.getRecuperation().getLignes().stream()
                                .map(lr -> lr.getMateriel() != null ? lr.getMateriel().getSite() : null)
                                .filter(s -> s != null)
                                .anyMatch(s -> s.getId().equals(siteId));
                    }
                    return false;
                })
                .map(BonSortieDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BonSortieDTO getBonByCommande(Integer commandeId) {
        return bonSortieRepo.findByCommandeId(commandeId)
                .map(BonSortieDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException(
                        "Bon de sortie introuvable pour la commande " + commandeId));
    }

    // ── Validation niv1 (approbateur_departement) ─────────────────

    public BonSortieDTO validerNiv1(Integer bonId, Integer utilisateurId) {
        BonSortie bon = getBonOuErreur(bonId);
        Utilisateur appro = getUtilisateurOuErreur(utilisateurId);

        // Doit être Gestionnaire_parc avec miniRole Approbateur_departement
        if (appro.getRole() != Role.Gestionnaire_parc
                || appro.getMiniRole() != MiniRole.Approbateur_departement)
            throw new RuntimeException(
                    "Seul un gestionnaire avec le rôle Approbateur_departement peut valider au niveau 1");

        if (bon.getStatut() != StatutBonSortie.En_attente)
            throw new RuntimeException("Ce bon est déjà en statut " + bon.getStatut());
        if (dejaValide(bon.getApprobateursNiv1(), utilisateurId))
            throw new RuntimeException("Vous avez déjà validé ce bon");

        bon.getApprobateursNiv1().add(appro);
        bon.setStatut(StatutBonSortie.Valide_niv1);
        bon.setDateValidationNiv1(LocalDateTime.now());
        bonSortieRepo.save(bon);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        return BonSortieDTO.fromEntity(bon);
    }

    // ── Validation niv2 (approbateur_direction) ───────────────────

    public BonSortieDTO validerNiv2(Integer bonId, Integer utilisateurId) {
        BonSortie bon = getBonOuErreur(bonId);
        Utilisateur appro = getUtilisateurOuErreur(utilisateurId);

        // Doit être Gestionnaire_parc avec miniRole Approbateur_direction
        if (appro.getRole() != Role.Gestionnaire_parc
                || appro.getMiniRole() != MiniRole.Approbateur_direction)
            throw new RuntimeException(
                    "Seul un gestionnaire avec le rôle Approbateur_direction peut valider au niveau 2");

        if (bon.getStatut() != StatutBonSortie.Valide_niv1)
            throw new RuntimeException("Le bon doit d'abord être validé au niveau 1");
        if (dejaValide(bon.getApprobateursNiv2(), utilisateurId))
            throw new RuntimeException("Vous avez déjà validé ce bon");

        bon.getApprobateursNiv2().add(appro);
        bon.setStatut(StatutBonSortie.Valide_niv2);
        bon.setDateValidationNiv2(LocalDateTime.now());
        bonSortieRepo.save(bon);


        // Récupérer tous les agents sécurité des sites sources
        List<Site> sitesSource;
        if (bon.getCommande() != null) {
            // Bon de commande : sites sources = lignes avec sourceType == site
            sitesSource = ligneRepo.findByCommande(bon.getCommande()).stream()
                    .filter(l -> l.getSourceType() == SourceType.site && l.getSite() != null)
                    .map(LigneCommande::getSite)
                    .distinct()
                    .collect(Collectors.toList());
        } else if (bon.getRecuperation() != null) {
            // Bon de récupération : site source = site actuel des matériels des lignes
            sitesSource = bon.getRecuperation().getLignes().stream()
                    .map(lr -> lr.getMateriel() != null ? lr.getMateriel().getSite() : null)
                    .filter(s -> s != null)
                    .distinct()
                    .collect(Collectors.toList());
        } else {
            sitesSource = List.of();
        }

        // Envoyer à chaque agent sécurité de chaque site source
        for (Site site : sitesSource) {
            List<Utilisateur> agentsSite = utilisateurRepo.findAgentsSecuriteBySiteId(site.getId());
            for (Utilisateur agent : agentsSite) {
                mailService.envoyerBonSortieAgentSource(agent, bon);
            }
        }

        // Envoyer à l'agent sécurité du site destination
        Site siteDestination = null;
        if (bon.getCommande() != null) {
            siteDestination = bon.getCommande().getSiteDestination();
        } else if (bon.getRecuperation() != null) {
            siteDestination = bon.getRecuperation().getSiteDestination();
        }
        if (siteDestination != null) {
            List<Utilisateur> agentsDest = utilisateurRepo
                    .findAgentsSecuriteBySiteId(siteDestination.getId());
            for (Utilisateur agent : agentsDest) {
                mailService.envoyerBonSortieAgentDestination(agent, bon);
            }
        }

        // NOTE : la commande ne passe PAS en Expedier ici.
        // C'est l'agent sécurité qui déclenche ce passage.

        eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        return BonSortieDTO.fromEntity(bon);
    }

    // ── Validation agent sécurité (déclenche "Expedier" sur la commande) ──


    public BonSortieDTO validerAgentSecurite(Integer bonId, Integer utilisateurId) {
        BonSortie bon = getBonOuErreur(bonId);
        Utilisateur agent = getUtilisateurOuErreur(utilisateurId);


        if (agent.getRole() != Role.Agent_Securite)
            throw new RuntimeException(
                    "Seul un Agent_Securite peut effectuer cette validation");

        if (bon.getStatut() != StatutBonSortie.Valide_niv2)
            throw new RuntimeException(
                    "Le bon doit être validé au niveau 2 avant la validation de l'agent sécurité");
        if (dejaValide(bon.getAgentsSecurite(), utilisateurId))
            throw new RuntimeException("Vous avez déjà validé ce bon");

        if (agent.getSite() == null)
            throw new RuntimeException("L'agent sécurité n'est rattaché à aucun site");
        boolean siteValide;
        if (bon.getCommande() != null) {
            siteValide = commandeContientSiteSource(bon.getCommande(), agent.getSite().getId());
        } else if (bon.getRecuperation() != null) {
            siteValide = bon.getRecuperation().getLignes().stream()
                    .map(lr -> lr.getMateriel() != null ? lr.getMateriel().getSite() : null)
                    .filter(s -> s != null)
                    .anyMatch(s -> s.getId().equals(agent.getSite().getId()));
        } else {
            siteValide = false;
        }
        if (!siteValide)
            throw new RuntimeException(
                    "Votre site n'est pas un site source de cette opération");

        bon.getAgentsSecurite().add(agent);
        bon.setStatut(StatutBonSortie.Valide_agent);
        bon.setDateValidationAgent(LocalDateTime.now());
        bonSortieRepo.save(bon);

        // Passer la commande en Expedier (commande uniquement)
        if (bon.getCommande() != null) {
            Commande commande = bon.getCommande();
            if (commande.getStatut() != StatutCommande.A_expedier)
                throw new RuntimeException(
                        "La commande n'est plus en statut A_expedier (statut actuel : "
                                + commande.getStatut() + ")");
            commande.setStatut(StatutCommande.Expedier);
            commandeRepo.save(commande);
        }

        // Passer la récupération en Expedier (récupération uniquement)
        if (bon.getRecuperation() != null) {
            Recuperation recuperation = bon.getRecuperation();
            if (recuperation.getStatut() != StatutRecuperation.A_expedier)
                throw new RuntimeException(
                        "La récupération n'est plus en statut A_expedier (statut actuel : "
                                + recuperation.getStatut() + ")");
            recuperation.setStatut(StatutRecuperation.Expedier);
            recuperationRepo.save(recuperation);


        }


        eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
        return BonSortieDTO.fromEntity(bon);
    }


    @Transactional(readOnly = true)
    public List<BonSortieDTO> getBonsVisiblesAgentDestination(Integer siteId) {
        return bonSortieRepo.findByStatutIn(
                        List.of(StatutBonSortie.Valide_niv2, StatutBonSortie.Valide_agent)).stream()
                .filter(bon -> {
                    Site dest = null;
                    if (bon.getCommande() != null) {
                        dest = bon.getCommande().getSiteDestination();
                    } else if (bon.getRecuperation() != null) {
                        dest = bon.getRecuperation().getSiteDestination();
                    }
                    return dest != null && dest.getId().equals(siteId);
                })
                .map(BonSortieDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // ── Annulation du bon de sortie (déclenchée par l'annulation de commande) ──

    /*
      Annule le bon de sortie lié à une commande, quel que soit son statut actuel,
      à condition qu'il ne soit pas déjà annulé, ou livre.
     */
    public void annulerBonSortiePourCommande(Integer commandeId) {
        bonSortieRepo.findByCommandeId(commandeId).ifPresent(bon -> {
            if (bon.getStatut() == StatutBonSortie.Annule) return;

            // Notifier les agents SEULEMENT s'ils ont déjà été contactés
            boolean agentsDejaNotifies = bon.getStatut() == StatutBonSortie.Valide_niv2
                    || bon.getStatut() == StatutBonSortie.Valide_agent;

            bon.setStatut(StatutBonSortie.Annule);
            bonSortieRepo.save(bon);

            if (agentsDejaNotifies) {
                // Agents des sites sources
                List<LigneCommande> lignes = ligneRepo.findByCommande(bon.getCommande());
                lignes.stream()
                        .filter(l -> l.getSourceType() == SourceType.site && l.getSite() != null)
                        .map(LigneCommande::getSite)
                        .distinct()
                        .forEach(site ->
                                utilisateurRepo.findAgentsSecuriteBySiteId(site.getId())
                                        .forEach(agent -> mailService.envoyerAnnulationAgents(agent, bon))
                        );

                // Agent du site destination
                Site dest = bon.getCommande().getSiteDestination();
                if (dest != null) {
                    utilisateurRepo.findAgentsSecuriteBySiteId(dest.getId())
                            .forEach(agent -> mailService.envoyerAnnulationAgents(agent, bon));
                }
            }

            eventPublisher.publishEvent(
                    new DataChangedEvent("/topic/bons-sortie", "refresh"));
        });
    }


    /*
      Génère un bon de sortie pour une récupération inter-sites.
      Appelé depuis RecuperationService.passerEnCours() quand
      siteSource != siteDestination.
     */

    @Transactional
    public BonSortie genererBonSortiePourRecuperation(Recuperation recuperation) {
        BonSortie bon = new BonSortie();
        bon.setRecuperation(recuperation);
        bon.setType(TypeBonSortie.RECUPERATION);
        bon.setNumeroBon(genererNumeroBon());
        bon.setDateGeneration(LocalDateTime.now());
        bon.setStatut(StatutBonSortie.En_attente);
        BonSortie saved = bonSortieRepo.save(bon);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        return saved;
    }

    @Transactional
    public void annulerBonSortiePourRecuperation(Integer recuperationId) {
        bonSortieRepo.findByRecuperationId(recuperationId).ifPresent(bon -> {
            if (bon.getStatut() == StatutBonSortie.Annule) return;
            bon.setStatut(StatutBonSortie.Annule);
            bonSortieRepo.save(bon);
            eventPublisher.publishEvent(new DataChangedEvent("/topic/bons-sortie", "refresh"));
        });
    }

    // ── Helpers privés ────────────────────────────────────────────

    private boolean commandeContientSiteSource(Commande commande, Integer siteId) {
        return ligneRepo.findByCommande(commande).stream()
                .filter(l -> l.getSourceType() == SourceType.site)
                .anyMatch(l -> l.getSite() != null
                        && l.getSite().getId().equals(siteId));
    }

    private boolean dejaValide(List<Utilisateur> liste, Integer utilisateurId) {
        return liste.stream().anyMatch(u -> u.getId().equals(utilisateurId));
    }

    private BonSortie getBonOuErreur(Integer bonId) {
        return bonSortieRepo.findById(bonId)
                .orElseThrow(() -> new RuntimeException(
                        "Bon de sortie introuvable : " + bonId));
    }

    private Utilisateur getUtilisateurOuErreur(Integer id) {
        return utilisateurRepo.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Utilisateur introuvable : " + id));
    }

    private String genererNumeroBon() {
        String datePart = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String prefix = "BS-" + datePart + "-%";
        List<BonSortie> derniers = bonSortieRepo.findByNumeroPrefixOrderedDesc(
                prefix, org.springframework.data.domain.PageRequest.of(0, 1));
        int seq = derniers.isEmpty() ? 1
                : Integer.parseInt(
                derniers.get(0).getNumeroBon().split("-")[derniers.get(0)
                        .getNumeroBon().split("-").length - 1]) + 1;
        return String.format("BS-%s-%04d", datePart, seq);
    }
}