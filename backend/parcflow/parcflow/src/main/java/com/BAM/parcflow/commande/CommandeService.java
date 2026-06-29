package com.BAM.parcflow.commande;

import com.BAM.parcflow.bonsortie.BonSortieService;
import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.fournisseur.FournisseurRepository;
import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.materiel.MaterielDTO;
import com.BAM.parcflow.materiel.MaterielRepository;
import com.BAM.parcflow.materiel.StatutMateriel;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.modele.ModeleRepository;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.site.SiteRepository;
import com.BAM.parcflow.stock.Stock;
import com.BAM.parcflow.stock.StockRepository;
import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.ticket.StatutTicket;
import com.BAM.parcflow.ticket.TicketSM;
import com.BAM.parcflow.ticket.TicketRepository;
import com.BAM.parcflow.utilisateur.Role;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class CommandeService {

    private final CommandeRepository      commandeRepo;
    private final LigneCommandeRepository ligneRepo;
    private final UtilisateurRepository   utilisateurRepo;
    private final ModeleRepository        modeleRepo;
    private final SiteRepository          siteRepo;
    private final FournisseurRepository   fournisseurRepo;
    private final TicketRepository        ticketRepo;
    private final StockRepository         stockRepo;
    private final MaterielRepository      materielRepo;
    private final BonSortieService bonSortieService;
    private final CommandeMailService     mailService;
    private final ApplicationEventPublisher eventPublisher;

    public CommandeService(CommandeRepository commandeRepo,
                           LigneCommandeRepository ligneRepo,
                           UtilisateurRepository utilisateurRepo,
                           ModeleRepository modeleRepo,
                           SiteRepository siteRepo,
                           FournisseurRepository fournisseurRepo,
                           TicketRepository ticketRepo,
                           StockRepository stockRepo,
                           MaterielRepository materielRepo,
                           BonSortieService bonSortieService,
                           CommandeMailService mailService,
                           ApplicationEventPublisher eventPublisher) {
        this.commandeRepo    = commandeRepo;
        this.ligneRepo       = ligneRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.modeleRepo      = modeleRepo;
        this.siteRepo        = siteRepo;
        this.fournisseurRepo = fournisseurRepo;
        this.ticketRepo      = ticketRepo;
        this.stockRepo       = stockRepo;
        this.materielRepo    = materielRepo;
        this.bonSortieService = bonSortieService;
        this.mailService     = mailService;
        this.eventPublisher  = eventPublisher;
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandes(int page, int size, String sortBy, String direction,
                                          String search, String statut) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        StatutCommande statutEnum = hasStatut ? StatutCommande.valueOf(statut) : null;

        if (hasSearch && hasStatut) {
            return commandeRepo.searchAndFilterAll(search, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasSearch) {
            return commandeRepo.searchAll(search, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasStatut) {
            return commandeRepo.filterAll(statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        return commandeRepo.findAll(pageable)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
    }

    @Transactional(readOnly = true)
    public CommandeDTO getCommandeById(Integer id) {
        return commandeRepo.findByIdWithLignes(id)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)))
                .orElseThrow(() -> new RuntimeException("Commande non trouvée avec l'ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesByStatut(StatutCommande statut, int page, int size) {
        return commandeRepo.findByStatut(statut,
                        PageRequest.of(page, size, Sort.by("dateCommande").descending()))
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
    }

    public Page<CommandeDTO> getCommandesByGestionnaire(Integer gestionnaireId, int page, int size,
                                                        String search, String statut) {
        // Vérification existence gestionnaire (garde la validation métier)
        utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateCommande").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        StatutCommande statutEnum = hasStatut ? StatutCommande.valueOf(statut) : null;

        if (hasSearch && hasStatut) {
            return commandeRepo.searchAndFilterByGestionnaire(gestionnaireId, search, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasSearch) {
            return commandeRepo.searchByGestionnaire(gestionnaireId, search, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasStatut) {
            return commandeRepo.filterByGestionnaire(gestionnaireId, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        // Pas de filtre → comportement originel
        Utilisateur g = utilisateurRepo.findById(gestionnaireId).get();
        return commandeRepo.findByGestionnaire(g, pageable)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourSite(Integer siteId, int page, int size,
                                                  String search, String statut) {
        Site site = siteRepo.findById(siteId).orElseThrow(() -> new RuntimeException("Site non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateCommande").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        StatutCommande statutEnum = hasStatut ? StatutCommande.valueOf(statut) : null;

        if (hasSearch && hasStatut) {
            return commandeRepo.searchAndFilterCommandesPourSite(site, search, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, siteId, null)));
        }
        if (hasSearch) {
            return commandeRepo.searchCommandesPourSite(site, search, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, siteId, null)));
        }
        if (hasStatut) {
            return commandeRepo.filterCommandesPourSite(site, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, siteId, null)));
        }
        return commandeRepo.findCommandesAvecLignesPourSite(site, pageable)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, siteId, null)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourSiteEtStatut(Integer siteId, StatutCommande statut, int page, int size) {
        Site site = siteRepo.findById(siteId).orElseThrow(() -> new RuntimeException("Site non trouvé"));
        return commandeRepo.findCommandesAvecLignesPourSiteEtStatut(site, statut,
                        PageRequest.of(page, size, Sort.by("dateCommande").descending()))
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, siteId, null)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourSiteDestination(Integer siteId, int page, int size,
                                                             String search, String statut) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateCommande").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        StatutCommande statutEnum = hasStatut ? StatutCommande.valueOf(statut) : null;

        if (hasSearch && hasStatut) {
            return commandeRepo.searchAndFilterCommandesPourSiteDestination(siteId, search, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasSearch) {
            return commandeRepo.searchCommandesPourSiteDestination(siteId, search, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        if (hasStatut) {
            return commandeRepo.filterCommandesPourSiteDestination(siteId, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
        }
        return commandeRepo.findCommandesPourSiteDestination(siteId, pageable)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourSiteDestinationEtStatut(
            Integer siteId, StatutCommande statut, int page, int size) {
        return commandeRepo.findCommandesPourSiteDestinationEtStatut(
                        siteId, statut, PageRequest.of(page, size, Sort.by("dateCommande").descending()))
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourFournisseur(Integer fournisseurId, int page, int size,
                                                         String search, String statut) {
        Fournisseur f = fournisseurRepo.findById(fournisseurId)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateCommande").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        StatutCommande statutEnum = hasStatut ? StatutCommande.valueOf(statut) : null;

        if (hasSearch && hasStatut) {
            return commandeRepo.searchAndFilterCommandesPourFournisseur(f, search, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, null, fournisseurId)));
        }
        if (hasSearch) {
            return commandeRepo.searchCommandesPourFournisseur(f, search, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, null, fournisseurId)));
        }
        if (hasStatut) {
            return commandeRepo.filterCommandesPourFournisseur(f, statutEnum, pageable)
                    .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, null, fournisseurId)));
        }
        return commandeRepo.findCommandesAvecLignesPourFournisseur(f, pageable)
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, null, fournisseurId)));
    }

    @Transactional(readOnly = true)
    public Page<CommandeDTO> getCommandesPourFournisseurEtStatut(Integer fournisseurId, StatutCommande statut, int page, int size) {
        Fournisseur f = fournisseurRepo.findById(fournisseurId)
                .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé"));
        return commandeRepo.findCommandesAvecLignesPourFournisseurEtStatut(f, statut,
                        PageRequest.of(page, size, Sort.by("dateCommande").descending()))
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c, null, fournisseurId)));
    }

    // ══════════════════════════════════════════════════════════════
    //  ENRICHISSEMENT SERIEL IDS
    // ══════════════════════════════════════════════════════════════

    private CommandeDTO enrichirSerielIds(CommandeDTO dto) {
        if (dto == null || dto.getLignes() == null) return dto;
        for (LigneCommandeDTO ligneDto : dto.getLignes()) {
            if (ligneDto.getId() == null) continue;
            ligneRepo.findById(ligneDto.getId()).ifPresent(ligne -> {
                List<String> serielIds = materielRepo.findByLigneCommande(ligne)
                        .stream()
                        .map(m -> m.getSerielId())
                        .filter(s -> s != null && !s.isBlank())
                        .collect(Collectors.toList());
                ligneDto.setSerielIds(serielIds);
            });
        }
        return dto;
    }

    // ══════════════════════════════════════════════════════════════
    //  LISTE DES INSTANCES DISPONIBLES PAR MODÈLE + SOURCE
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<MaterielDTO> getInstancesDisponibles(
            Integer modeleId, Integer siteId, Integer fournisseurId) {

        Modele modele = modeleRepo.findById(modeleId)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé : " + modeleId));

        List<Materiel> instances;
        if (siteId != null) {
            Site site = siteRepo.findById(siteId)
                    .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteId));
            instances = materielRepo.findByModeleAndSiteAndStatut(modele, site, StatutMateriel.EN_STOCK);
        } else if (fournisseurId != null) {
            Fournisseur f = fournisseurRepo.findById(fournisseurId)
                    .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé : " + fournisseurId));
            instances = materielRepo.findByModeleAndStockFournisseurAndStatut(modele, f, StatutMateriel.EN_STOCK);
        } else {
            throw new RuntimeException("Fournir siteId ou fournisseurId");
        }

        return instances.stream()
                .map(MaterielDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public CommandeDTO creerCommande(CommandeDTO dto) {
        String numeroCommande = genererNumeroCommande();

        Utilisateur gestionnaire = utilisateurRepo.findById(dto.getGestionnaireId())
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("L'utilisateur n'est pas un gestionnaire de parc");

        if (dto.getTicketSm() == null
                && (dto.getNumeroTicketExterne() == null || dto.getNumeroTicketExterne().isBlank()))
            throw new RuntimeException(
                    "Ticket obligatoire — sélectionnez un ticket interne ou saisissez un numéro SMAX");

        if (dto.getLignes() == null || dto.getLignes().isEmpty())
            throw new RuntimeException("La commande doit contenir au moins une ligne");

        Commande commande = new Commande();
        commande.setGestionnaire(gestionnaire);
        commande.setStatut(StatutCommande.Commandee);
        commande.setDateCommande(LocalDate.now());
        commande.setDateProchainRelance(LocalDateTime.now().plusHours(48));
        commande.setNumeroCommande(numeroCommande);

        if (dto.getSiteDestinationId() != null) {
            Site siteDestination = siteRepo.findById(dto.getSiteDestinationId())
                    .orElseThrow(() -> new RuntimeException(
                            "Site destination non trouvé : " + dto.getSiteDestinationId()));
            commande.setSiteDestination(siteDestination);
        }

        TicketSM ticket = null;
        if (dto.getTicketSm() != null) {
            ticket = ticketRepo.findById(dto.getTicketSm())
                    .orElseThrow(() -> new RuntimeException(
                            "Ticket non trouvé avec l'ID: " + dto.getTicketSm()));

            if (ticket.getStatut() == StatutTicket.en_cours) {
                Optional<Commande> commandeActive = commandeRepo.findByTicketId(ticket.getId())
                        .stream()
                        .filter(c -> c.getStatut() == StatutCommande.Commandee
                                || c.getStatut() == StatutCommande.En_cours)
                        .findFirst();
                if (commandeActive.isPresent())
                    throw new CommandeConflictException(commandeActive.get().getNumeroCommande());
            }

            if (ticket.getStatut() != StatutTicket.accepte && ticket.getStatut() != StatutTicket.en_cours)
                throw new RuntimeException(
                        "Le ticket doit être en statut 'accepte' pour créer une commande");

            commande.setTicket(ticket);
        } else {
            String numeroTicketExterne = dto.getNumeroTicketExterne().trim();
            commandeRepo.findByNumeroTicketExterne(numeroTicketExterne)
                    .filter(c -> c.getStatut() != StatutCommande.Annulee)
                    .ifPresent(c -> {
                        throw new CommandeConflictException(c.getNumeroCommande());
                    });
            commande.setNumeroTicketExterne(numeroTicketExterne);
            commande.setTicket(null);
        }

        Commande commandeSaved = commandeRepo.saveAndFlush(commande);

        List<LigneCommande> lignes = dto.getLignes().stream().map(ligneDto -> {
            LigneCommande ligne = new LigneCommande();
            ligne.setCommande(commandeSaved);

            Modele modele = modeleRepo.findById(ligneDto.getModeleId())
                    .orElseThrow(() -> new RuntimeException(
                            "Modèle non trouvé avec l'ID: " + ligneDto.getModeleId()));
            ligne.setModele(modele);
            ligne.setQte(ligneDto.getQte());
            ligne.setSourceType(ligneDto.getSourceType());

            Site site = null;
            Fournisseur fournisseur = null;

            if (ligneDto.getSourceType() == SourceType.site) {
                if (ligneDto.getSiteId() == null)
                    throw new RuntimeException(
                            "Le site est obligatoire pour une ligne de type 'site'");
                site = siteRepo.findById(ligneDto.getSiteId())
                        .orElseThrow(() -> new RuntimeException(
                                "Site source non trouvé: " + ligneDto.getSiteId()));
                ligne.setSite(site);
                reserverStock(modele, site, null, ligneDto.getQte());
            } else {
                if (ligneDto.getFournisseurId() == null)
                    throw new RuntimeException(
                            "Le fournisseur est obligatoire pour une ligne de type 'fournisseur'");
                fournisseur = fournisseurRepo.findById(ligneDto.getFournisseurId())
                        .orElseThrow(() -> new RuntimeException(
                                "Fournisseur non trouvé: " + ligneDto.getFournisseurId()));
                ligne.setFournisseur(fournisseur);
                reserverStock(modele, null, fournisseur, ligneDto.getQte());
            }

            LigneCommande ligneSaved = ligneRepo.saveAndFlush(ligne);

            List<Integer> materielIds = ligneDto.getMaterielIds();
            if (materielIds != null && !materielIds.isEmpty()) {
                if (materielIds.size() > ligneDto.getQte())
                    throw new RuntimeException(
                            "Le nombre d'instances choisies (" + materielIds.size() +
                                    ") dépasse la quantité commandée (" + ligneDto.getQte() + ")");

                for (Integer mid : materielIds) {
                    Materiel mat = materielRepo.findById(mid)
                            .orElseThrow(() -> new RuntimeException(
                                    "Matériel non trouvé : " + mid));
                    if (!mat.getModele().getId().equals(modele.getId()))
                        throw new RuntimeException(
                                "Le matériel " + mid + " n'est pas du modèle " + modele.getNom());
                    if (ligneDto.getSourceType() == SourceType.site) {
                        if (mat.getSite() == null || !mat.getSite().getId().equals(site.getId()))
                            throw new RuntimeException(
                                    "Le matériel " + mid + " n'appartient pas au site source " + site.getNom());
                    } else {
                        if (mat.getStock() == null || mat.getStock().getFournisseur() == null
                                || !mat.getStock().getFournisseur().getId().equals(fournisseur.getId()))
                            throw new RuntimeException(
                                    "Le matériel " + mid + " n'appartient pas au fournisseur " + fournisseur.getNom());
                    }
                    if (mat.getStatut() != StatutMateriel.EN_STOCK)
                        throw new RuntimeException(
                                "Le matériel " + mid + " n'est pas en stock (statut : " + mat.getStatut() + ")");
                    mat.setStatut(StatutMateriel.EN_RESERVE);
                    mat.setLigneCommande(ligneSaved);
                    materielRepo.save(mat);
                }
            }

            return ligneSaved;
        }).collect(Collectors.toList());

        commandeSaved.getLignes().addAll(lignes);

        if (ticket != null) {
            ticket.setStatut(StatutTicket.en_cours);
            ticketRepo.save(ticket);
        }

        Commande commandeComplete = commandeRepo.findByIdWithLignes(commandeSaved.getId()).get();
        mailService.envoyerNotificationsCreation(commandeComplete);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
        return enrichirSerielIds(CommandeDTO.fromEntity(commandeComplete));
    }

    // ══════════════════════════════════════════════════════════════
    //  PASSAGE EN_COURS
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public CommandeDTO passerEnCours(Integer id, Integer siteId, Integer fournisseurId) {
        Commande commande = commandeRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        if (commande.getStatut() == StatutCommande.Annulee)
            throw new RuntimeException("Impossible de modifier une commande annulée");
        if (commande.getStatut() == StatutCommande.Livree)
            throw new RuntimeException("La commande est déjà livrée");

        List<LigneCommande> lignes = ligneRepo.findByCommande(commande);
        boolean aDesLignes;
        if (siteId != null) {
            aDesLignes = lignes.stream()
                    .anyMatch(l -> l.getSite() != null && l.getSite().getId().equals(siteId));
            if (!aDesLignes)
                throw new RuntimeException("Ce site n'a aucune ligne dans cette commande");
        } else {
            aDesLignes = lignes.stream()
                    .anyMatch(l -> l.getFournisseur() != null
                            && l.getFournisseur().getId().equals(fournisseurId));
            if (!aDesLignes)
                throw new RuntimeException("Ce fournisseur n'a aucune ligne dans cette commande");
        }

        if (commande.getStatut() == StatutCommande.Commandee) {
            // Toujours passer en En_cours d'abord
            commande.setStatut(StatutCommande.En_cours);
            commandeRepo.save(commande);

            // Si inter-sites : basculer immédiatement en A_expedier + générer le bon
            if (verifierInterSites(commande)) {
                commande.setStatut(StatutCommande.A_expedier);
                commandeRepo.save(commande);
                bonSortieService.genererBonSortie(commande);
            }
        }

        CommandeDTO result = enrichirSerielIds(CommandeDTO.fromEntity(commandeRepo.save(commande)));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  LIVRAISON
    //  Règle : si des instances sans serielId existent dans les lignes,
    //  la liste serielIds est OBLIGATOIRE et doit couvrir exactement
    //  le nombre d'instances manquantes. La livraison est refusée
    //  si des sériels manquent et que serielIds est absent ou incomplet.
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public CommandeDTO confirmerLivraison(Integer id, Integer utilisateurId, List<String> serielIds) {
        Commande commande = commandeRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        Utilisateur utilisateur = utilisateurRepo.findById(utilisateurId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
        if (utilisateur.getRole() != Role.Correspondant_informatique)
            throw new RuntimeException(
                    "Seul un correspondant informatique peut confirmer la livraison");
        if (commande.getStatut() == StatutCommande.Annulee)
            throw new RuntimeException("Impossible de livrer une commande annulée");
        if (commande.getStatut() == StatutCommande.A_expedier)
            throw new RuntimeException(
                    "Cette commande est en attente d'expédition — le bon de sortie doit être validé");
        if (commande.getStatut() == StatutCommande.Livree)
            throw new RuntimeException("La commande est déjà livrée");

        if (commande.getStatut() != StatutCommande.En_cours
                && commande.getStatut() != StatutCommande.Expedier)
            throw new RuntimeException(
                    "La livraison ne peut être confirmée que depuis En_cours ou Expedier");

        // ── Calculer le nombre de serielIds manquants à la livraison ──

        int nbManquants = 0;
        for (LigneCommande ligne : commande.getLignes()) {
            int dejaCouvert = materielRepo.findByLigneCommande(ligne).size();
            nbManquants += Math.max(0, ligne.getQte() - dejaCouvert);
        }

        // ── Bloquer si des sériels manquent et ne sont pas fournis ─
        if (nbManquants > 0) {
            int nbFournis = (serielIds == null) ? 0 : serielIds.size();
            if (nbFournis < nbManquants)
                throw new RuntimeException(
                        "Il manque " + (nbManquants - nbFournis) + " numéro(s) de série. "
                                + "Veuillez saisir les " + nbManquants
                                + " numéro(s) de série des appareils sans identifiant.");
        }

        // ── Traiter les serielIds fournis à la livraison ────

        List<Materiel> materielsASaisir = new java.util.ArrayList<>();

        if (serielIds != null && !serielIds.isEmpty()) {
            List<Integer> modeleIdsAttendus = commande.getLignes().stream()
                    .map(l -> l.getModele().getId())
                    .collect(Collectors.toList());

            // Vérifier les doublons dans la liste fournie
            long nbDistincts = serielIds.stream().map(String::trim).distinct().count();
            if (nbDistincts < serielIds.size())
                throw new RuntimeException(
                        "La liste contient des numéros de série en double");

            for (int i = 0; i < serielIds.size(); i++) {
                String sid = serielIds.get(i).trim();
                if (sid.isBlank())
                    throw new RuntimeException(
                            "Le numéro de série à la position " + (i + 1) + " est vide");

                // Retrouver le matériel physique par son serielId
                Materiel mat = materielRepo
                        .findBySerielIdAndStatutIn(
                                sid,
                                List.of(StatutMateriel.EN_STOCK, StatutMateriel.EN_RESERVE))
                        .orElseThrow(() -> {
                            if (materielRepo.existsBySerielId(sid))
                                return new RuntimeException(
                                        "Le matériel " + sid + " existe mais n'est pas disponible");
                            return new RuntimeException(
                                    "Numéro de série introuvable : " + sid);
                        });

                // Vérifier que le modèle correspond à une ligne de la commande
                if (!modeleIdsAttendus.contains(mat.getModele().getId()))
                    throw new RuntimeException(
                            "Le matériel " + sid + " (modèle : " + mat.getModele().getNom()
                                    + ") ne correspond à aucune ligne de cette commande");

                // Mémoriser pour traitement après la boucle principale
                materielsASaisir.add(mat);
            }
        }

        // Traite les Materiel EN_RESERVE liés à une ligne (serielId connu dès la commande).
        for (LigneCommande ligne : commande.getLignes()) {
            List<Materiel> reserves = materielRepo.findByLigneCommande(ligne);
            int nbReserves = reserves.size();
            if (nbReserves > 0) {
                Stock stockLigne = trouverStockAvecVerrou(
                        ligne.getModele(), ligne.getSite(), ligne.getFournisseur());
                stockLigne.setQte(stockLigne.getQte() - nbReserves);
                stockLigne.setQteReservee(Math.max(0, stockLigne.getQteReservee() - nbReserves));
                stockLigne.recalculerDisponible();
                stockRepo.save(stockLigne);
            }

            for (Materiel mat : reserves) {
                mat.setStatut(StatutMateriel.FONCTIONNEL);
                mat.setDateMiseEnService(LocalDateTime.now());
                if (commande.getSiteDestination() != null)
                    mat.setSite(commande.getSiteDestination());
                materielRepo.save(mat);
            }
        }

        // ── Livraison des matériels saisis au moment de la livraison ──
        // Ces matériels étaient EN_STOCK (non réservés). On les passe
        // directement en FONCTIONNEL et on décrémente leur stock source.
        for (Materiel mat : materielsASaisir) {
            // Décrémenter le stock source de ce matériel
            if (mat.getStock() != null) {
                Stock stockSource = mat.getStock();
                stockSource.setQte(Math.max(0, stockSource.getQte() - 1));
                stockSource.setQteReservee(Math.max(0, stockSource.getQteReservee() - 1));
                stockSource.recalculerDisponible();
                stockRepo.save(stockSource);
            }

            mat.setStatut(StatutMateriel.FONCTIONNEL);
            mat.setDateMiseEnService(LocalDateTime.now());
            if (commande.getSiteDestination() != null)
                mat.setSite(commande.getSiteDestination());
            materielRepo.save(mat);
        }

        commande.setCorrespondantReception(utilisateur);
        commande.setStatut(StatutCommande.Livree);
        commande.setDateReception(LocalDate.now());
        commandeRepo.save(commande);

        if (commande.getTicket() != null) {
            commande.getTicket().setStatut(StatutTicket.traite);
            ticketRepo.save(commande.getTicket());
        }
        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
        return enrichirSerielIds(CommandeDTO.fromEntity(commande));
    }

    // ══════════════════════════════════════════════════════════════
    //  SAISIE DES SÉRIELS MANQUANTS APRÈS LIVRAISON
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public List<MaterielDTO> saisirSerielsApresLivraison(Integer commandeId,
                                                         List<String> serielIds) {
        if (serielIds == null || serielIds.isEmpty())
            throw new RuntimeException("La liste de numéros de série ne peut pas être vide");

        Commande commande = commandeRepo.findByIdWithLignes(commandeId)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée : " + commandeId));

        if (commande.getStatut() != StatutCommande.Livree)
            throw new RuntimeException(
                    "Cette opération n'est disponible que pour une commande déjà livrée");

        List<Integer> modeleIdsAttendus = commande.getLignes().stream()
                .map(l -> l.getModele().getId())
                .collect(Collectors.toList());

        return serielIds.stream().map(serielId -> {
            if (serielId == null || serielId.isBlank())
                throw new RuntimeException("Un numéro de série ne peut pas être vide");

            Materiel mat = materielRepo
                    .findBySerielIdAndStatutIn(
                            serielId.trim(),
                            List.of(StatutMateriel.EN_STOCK, StatutMateriel.EN_RESERVE,
                                    StatutMateriel.FONCTIONNEL))
                    .orElseThrow(() -> {
                        if (materielRepo.existsBySerielId(serielId.trim()))
                            return new RuntimeException(
                                    "Le matériel " + serielId + " existe mais n'est pas dans un état valide");
                        return new RuntimeException(
                                "Numéro de série introuvable : " + serielId);
                    });

            if (!modeleIdsAttendus.contains(mat.getModele().getId()))
                throw new RuntimeException(
                        "Le matériel " + serielId + " (modèle : " + mat.getModele().getNom()
                                + ") ne correspond à aucune ligne de cette commande");

            if (mat.getStatut() != StatutMateriel.FONCTIONNEL) {
                mat.setStatut(StatutMateriel.FONCTIONNEL);
                mat.setDateMiseEnService(LocalDateTime.now());
                commande.getLignes().stream()
                        .filter(l -> l.getModele().getId().equals(mat.getModele().getId()))
                        .findFirst()
                        .ifPresent(mat::setLigneCommande);
            }

            if (commande.getSiteDestination() != null)
                mat.setSite(commande.getSiteDestination());
            return MaterielDTO.fromEntity(materielRepo.save(mat));

        }).collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  ANNULATION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public CommandeDTO annulerCommande(Integer id, Integer gestionnaireId, String motif) {
        Commande commande = commandeRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("Seul un gestionnaire de parc peut annuler une commande");
        if (commande.getStatut() == StatutCommande.Livree)
            throw new RuntimeException("Impossible d'annuler une commande déjà livrée");
        if (commande.getStatut() == StatutCommande.Annulee)
            throw new RuntimeException("La commande est déjà annulée");

        Map<Integer, List<String>> serielIdsParLigne = new java.util.HashMap<>();
        for (LigneCommande ligne : commande.getLignes()) {
            List<String> serielIds = materielRepo.findByLigneCommande(ligne)
                    .stream()
                    .map(Materiel::getSerielId)
                    .filter(s -> s != null && !s.isBlank())
                    .collect(Collectors.toList());
            serielIdsParLigne.put(ligne.getId(), serielIds);
        }

        if (commande.getStatut() == StatutCommande.En_cours
                || commande.getStatut() == StatutCommande.Commandee
                || commande.getStatut() == StatutCommande.A_expedier
                || commande.getStatut() == StatutCommande.Expedier) {
            for (LigneCommande ligne : commande.getLignes()) {
                libererStock(ligne);
            }
        }

        for (LigneCommande ligne : commande.getLignes()) {
            List<Materiel> reserves = materielRepo.findByLigneCommande(ligne);
            for (Materiel mat : reserves) {
                mat.setStatut(StatutMateriel.EN_STOCK);
                materielRepo.save(mat);
            }
        }

        commande.setStatut(StatutCommande.Annulee);
        commandeRepo.save(commande);

        // ── Annuler le bon de sortie associé si la commande était A_expedier ou Expedier ──
        bonSortieService.annulerBonSortiePourCommande(commande.getId());

        if (commande.getTicket() != null
                && commande.getTicket().getStatut() == StatutTicket.en_cours) {
            commande.getTicket().setStatut(StatutTicket.accepte);
            ticketRepo.save(commande.getTicket());
        }

        Commande commandeAnnulee = commandeRepo.findByIdWithLignes(commande.getId())
                .orElse(commande);
        mailService.envoyerNotificationsAnnulation(commandeAnnulee, motif, serielIdsParLigne);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
        return enrichirSerielIds(CommandeDTO.fromEntity(commande));
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public void supprimerCommande(Integer id) {
        Commande commande = commandeRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée avec l'ID: " + id));

        if (commande.getStatut() == StatutCommande.En_cours
                || commande.getStatut() == StatutCommande.Commandee) {
            for (LigneCommande ligne : commande.getLignes()) {
                libererStock(ligne);
            }
        }

        for (LigneCommande ligne : commande.getLignes()) {
            List<Materiel> reserves = materielRepo.findByLigneCommande(ligne);
            for (Materiel mat : reserves) {
                mat.setStatut(StatutMateriel.EN_STOCK);
                mat.setLigneCommande(null);
                materielRepo.save(mat);
            }
        }

        if (commande.getTicket() != null
                && commande.getTicket().getStatut() == StatutTicket.en_cours) {
            commande.getTicket().setStatut(StatutTicket.accepte);
            ticketRepo.save(commande.getTicket());
        }
        commandeRepo.delete(commande);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/commandes", "refresh"));
    }

    // ══════════════════════════════════════════════════════════════
    //  SCHEDULER — relances
    // ══════════════════════════════════════════════════════════════

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void traiterCommandesExpirees() {
        List<Commande> aRelancer = commandeRepo.findCommandesARelancer(LocalDateTime.now());
        for (Commande commande : aRelancer) {
            System.out.println("[RELANCE] Commande " + commande.getId()
                    + " — statut: " + commande.getStatut());

            // ── Envoi du mail de relance ──────────────────────────
            mailService.envoyerNotificationsRelance(commande);

            commande.setDateProchainRelance(LocalDateTime.now().plusHours(48));
            commandeRepo.save(commande);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  COMMANDES PAR TICKET
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<CommandeDTO> getCommandesByTicket(Integer ticketId) {
        return commandeRepo.findByTicketId(ticketId).stream()
                .map(c -> enrichirSerielIds(CommandeDTO.fromEntity(c)))
                .collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  STATISTIQUES
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        return Map.of(
                "total",     commandeRepo.count(),
                "commandee", commandeRepo.countByStatut(StatutCommande.Commandee),
                "enCours",   commandeRepo.countByStatut(StatutCommande.En_cours),
                "livree",    commandeRepo.countByStatut(StatutCommande.Livree),
                "annulee",   commandeRepo.countByStatut(StatutCommande.Annulee)
        );
    }

    // ══════════════════════════════════════════════════════════════
    //  MÉTHODES PRIVÉES — génération numéro commande
    // ══════════════════════════════════════════════════════════════

    private String genererNumeroCommande() {
        LocalDateTime now = LocalDateTime.now();
        String datePart = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String prefix = "CM-" + datePart + "-%";

        List<Commande> derniere = commandeRepo.findByNumeroPrefixOrderedDesc(
                prefix, PageRequest.of(0, 1));

        int prochainSeq = 1;
        if (!derniere.isEmpty()) {
            String dernierNumero = derniere.get(0).getNumeroCommande();
            String[] parts = dernierNumero.split("-");
            prochainSeq = Integer.parseInt(parts[parts.length - 1]) + 1;
        }
        return String.format("CM-%s-%04d", datePart, prochainSeq);
    }

    // ══════════════════════════════════════════════════════════════
    //  MÉTHODES PRIVÉES — gestion stock
    // ══════════════════════════════════════════════════════════════

    private void verifierStockDisponible(Modele modele, Site site,
                                         Fournisseur fournisseur, int qte) {
        Stock stock = trouverStockAvecVerrou(modele, site, fournisseur);
        if (stock.getQteDisponible() < qte) {
            String source = site != null
                    ? "site " + site.getNom()
                    : "fournisseur " + fournisseur.getNom();
            throw new RuntimeException(
                    "Stock insuffisant pour " + modele.getNom() + " (" + source + ")"
                            + " — disponible : " + stock.getQteDisponible()
                            + ", demandé : " + qte);
        }
    }

    private void reserverStock(Modele modele, Site site, Fournisseur fournisseur, int qte) {
        Stock stock = trouverStockAvecVerrou(modele, site, fournisseur);
        if (stock.getQteDisponible() < qte) {
            String source = site != null
                    ? "site " + site.getNom()
                    : "fournisseur " + fournisseur.getNom();
            throw new RuntimeException(
                    "Stock insuffisant pour " + modele.getNom() + " (" + source + ")"
                            + " — disponible : " + stock.getQteDisponible()
                            + ", demandé : " + qte);
        }
        stock.setQteReservee(stock.getQteReservee() + qte);
        stock.recalculerDisponible();
        stockRepo.save(stock);
    }

    private void decrementerStock(LigneCommande ligne) {
        Stock stock = trouverStockAvecVerrou(
                ligne.getModele(), ligne.getSite(), ligne.getFournisseur());
        stock.setQte(stock.getQte() - ligne.getQte());
        stock.setQteReservee(stock.getQteReservee() - ligne.getQte());
        stock.recalculerDisponible();
        stockRepo.save(stock);
    }

    private void libererStock(LigneCommande ligne) {
        Stock stock = trouverStockAvecVerrou(
                ligne.getModele(), ligne.getSite(), ligne.getFournisseur());
        stock.setQteReservee(Math.max(0, stock.getQteReservee() - ligne.getQte()));
        stock.recalculerDisponible();
        stockRepo.save(stock);
    }

    private Stock trouverStockAvecVerrou(Modele modele, Site site, Fournisseur fournisseur) {
        if (site != null) {
            return stockRepo.findByModeleAndSiteWithLock(modele, site)
                    .orElseThrow(() -> new RuntimeException(
                            "Stock introuvable pour " + modele.getNom()
                                    + " au site " + site.getNom()));
        } else {
            return stockRepo.findByModeleAndFournisseurWithLock(modele, fournisseur)
                    .orElseThrow(() -> new RuntimeException(
                            "Stock introuvable pour " + modele.getNom()
                                    + " chez " + fournisseur.getNom()));
        }
    }



    private boolean verifierInterSites(Commande commande) {
        if (commande.getSiteDestination() == null) return false;

        List<LigneCommande> lignes = ligneRepo.findByCommande(commande);

        // On filtre uniquement les lignes de type "site"
        List<LigneCommande> lignesSite = lignes.stream()
                .filter(l -> l.getSourceType() == SourceType.site && l.getSite() != null)
                .collect(Collectors.toList());

        // Pas de ligne de type site → flux normal
        if (lignesSite.isEmpty()) return false;

        // Au moins une ligne site avec source != destination
        return lignesSite.stream()
                .anyMatch(l -> !l.getSite().getId()
                        .equals(commande.getSiteDestination().getId()));
    }







}