package com.BAM.parcflow.recuperation;

import com.BAM.parcflow.bonsortie.BonSortieService;
import com.BAM.parcflow.config.DataChangedEvent;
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
import com.BAM.parcflow.stock.StockService;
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
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Transactional
public class RecuperationService {

    private final RecuperationRepository      recuperationRepo;
    private final LigneRecuperationRepository ligneRepo;
    private final UtilisateurRepository       utilisateurRepo;
    private final ModeleRepository            modeleRepo;
    private final SiteRepository              siteRepo;
    private final StockRepository             stockRepo;
    private final TicketRepository            ticketRepo;
    private final MaterielRepository          materielRepo;
    private final BonSortieService            bonSortieService;
    private final StockService                stockService;
    private final RecuperationMailService     mailService;
    private final ApplicationEventPublisher   eventPublisher;

    public RecuperationService(RecuperationRepository recuperationRepo,
                               LigneRecuperationRepository ligneRepo,
                               UtilisateurRepository utilisateurRepo,
                               ModeleRepository modeleRepo,
                               SiteRepository siteRepo,
                               StockRepository stockRepo,
                               TicketRepository ticketRepo,
                               MaterielRepository materielRepo,
                               BonSortieService bonSortieService,
                               StockService stockService,
                               RecuperationMailService mailService,
                               ApplicationEventPublisher eventPublisher) {
        this.recuperationRepo = recuperationRepo;
        this.ligneRepo        = ligneRepo;
        this.utilisateurRepo  = utilisateurRepo;
        this.modeleRepo       = modeleRepo;
        this.siteRepo         = siteRepo;
        this.stockRepo        = stockRepo;
        this.ticketRepo       = ticketRepo;
        this.materielRepo     = materielRepo;
        this.bonSortieService = bonSortieService;
        this.stockService = stockService;
        this.mailService      = mailService;
        this.eventPublisher   = eventPublisher;
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public Page<RecuperationDTO> getRecuperations(int page, int size, String sortBy,
                                                  String direction, String search, String statut) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();
        StatutRecuperation statutEnum = hasStatut ? StatutRecuperation.valueOf(statut) : null;

        if (hasSearch && hasStatut)
            return recuperationRepo.searchAndFilterAll(search, statutEnum, pageable)
                    .map(RecuperationDTO::fromEntity);
        if (hasSearch)
            return recuperationRepo.searchAll(search, pageable)
                    .map(RecuperationDTO::fromEntity);
        if (hasStatut)
            return recuperationRepo.filterAll(statutEnum, pageable)
                    .map(RecuperationDTO::fromEntity);
        return recuperationRepo.findAll(pageable)
                .map(RecuperationDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public RecuperationDTO getRecuperationById(Integer id) {
        return recuperationRepo.findByIdWithLignes(id)
                .map(RecuperationDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Récupération non trouvée : " + id));
    }

    @Transactional(readOnly = true)
    public Page<RecuperationDTO> getRecuperationsByGestionnaire(Integer gestionnaireId, int page,
                                                                int size, String search, String statut) {
        Utilisateur g = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateRecuperation").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();
        StatutRecuperation statutEnum = hasStatut ? StatutRecuperation.valueOf(statut) : null;

        if (hasSearch && hasStatut)
            return recuperationRepo.searchAndFilterByGestionnaire(gestionnaireId, search, statutEnum, pageable)
                    .map(RecuperationDTO::fromEntity);
        if (hasSearch)
            return recuperationRepo.searchByGestionnaire(gestionnaireId, search, pageable)
                    .map(RecuperationDTO::fromEntity);
        if (hasStatut)
            return recuperationRepo.filterByGestionnaire(gestionnaireId, statutEnum, pageable)
                    .map(RecuperationDTO::fromEntity);
        return recuperationRepo.findByGestionnaire(g, pageable)
                .map(RecuperationDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<RecuperationDTO> getRecuperationsPourSite(Integer siteId, int page, int size,
                                                          String search, String statut) {
        siteRepo.findById(siteId)
                .orElseThrow(() -> new RuntimeException("Site non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateRecuperation").descending());

        boolean hasStatut = statut != null && !statut.isBlank();
        StatutRecuperation statutEnum = hasStatut ? StatutRecuperation.valueOf(statut) : null;

        if (hasStatut)
            return recuperationRepo.findRecuperationsAvecLignesPourSiteEtStatut(siteId, statutEnum, pageable)
                    .map(RecuperationDTO::fromEntity);
        return recuperationRepo.findRecuperationsAvecLignesPourSite(siteId, pageable)
                .map(RecuperationDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<RecuperationDTO> getRecuperationsPourFournisseur(
            Integer fournisseurId, int page, int size, String statut) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("dateRecuperation").descending());
        boolean hasStatut = statut != null && !statut.isBlank();
        StatutRecuperation statutEnum = hasStatut ? StatutRecuperation.valueOf(statut) : null;

        return hasStatut
                ? recuperationRepo.findRetourStockPourFournisseurEtStatut(fournisseurId, statutEnum, pageable)
                .map(r -> RecuperationDTO.fromEntityForFournisseur(r, fournisseurId))
                : recuperationRepo.findRetourStockPourFournisseur(fournisseurId, pageable)
                .map(r -> RecuperationDTO.fromEntityForFournisseur(r, fournisseurId));
    }

    @Transactional(readOnly = true)
    public Page<RecuperationDTO> getRecuperationsPourSiteDestination(Integer siteId, int page,
                                                                     int size, String statut) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateRecuperation").descending());
        boolean hasStatut = statut != null && !statut.isBlank();
        StatutRecuperation statutEnum = hasStatut ? StatutRecuperation.valueOf(statut) : null;

        // Récupérations DEPLACEMENT (siteDestination = siteId)
        Page<Recuperation> deplacement = hasStatut
                ? recuperationRepo.findRecuperationsPourSiteDestinationEtStatut(siteId, statutEnum, pageable)
                : recuperationRepo.findRecuperationsPourSiteDestination(siteId, pageable);

        // Récupérations RETOUR_STOCK (stock d'origine sur ce site)
        Page<Recuperation> retourStock = hasStatut
                ? recuperationRepo.findRetourStockPourSiteDestinationEtStatut(siteId, statutEnum, pageable)
                : recuperationRepo.findRetourStockPourSiteDestination(siteId, pageable);

        // Fusionner les deux listes en éliminant les doublons
        List<RecuperationDTO> combined = Stream.concat(
                        deplacement.getContent().stream(),
                        retourStock.getContent().stream()
                )
                .distinct()
                .map(r -> RecuperationDTO.fromEntityForSiteDestination(r, siteId))
                .collect(Collectors.toList());

        return new PageImpl<>(combined, pageable,
                deplacement.getTotalElements() + retourStock.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<RecuperationDTO> getRecuperationsByTicket(Integer ticketId) {
        return recuperationRepo.findByTicketId(ticketId).stream()
                .map(RecuperationDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  INSTANCES DISPONIBLES PAR MODÈLE
    //  Retourne les matériels FONCTIONNEL d'un site pour un modèle donné
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<MaterielDTO> getInstancesDisponibles(Integer modeleId, Integer siteId) {
        Modele modele = modeleRepo.findById(modeleId)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé : " + modeleId));
        Site site = siteRepo.findById(siteId)
                .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteId));

        return materielRepo.findByModeleAndSiteAndStatut(modele, site, StatutMateriel.FONCTIONNEL)
                .stream()
                .filter(m -> ligneRepo.findAllByMateriel(m).stream()
                        .noneMatch(l -> l.getRecuperation().getStatut() != StatutRecuperation.Receptionnee
                                && l.getRecuperation().getStatut() != StatutRecuperation.Annulee)
                )
                .map(MaterielDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION
    //  Le gestionnaire précise :
    //    - le titre et le type (DEPLACEMENT ou RETOUR_STOCK)
    //    - pour DEPLACEMENT uniquement : le site destination
    //    - les lignes : chaque ligne = un serielId de matériel
    //  Le modèle, le site source et le propriétaire sont déduits
    //  automatiquement depuis l'entité Materiel.
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public RecuperationDTO creerRecuperation(RecuperationDTO dto) {

        // ── Gestionnaire ──────────────────────────────────────────
        Utilisateur gestionnaire = utilisateurRepo.findById(dto.getGestionnaireId())
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("L'utilisateur n'est pas un gestionnaire de parc");

        // ── Ticket obligatoire (interne ou SMAX) ──────────────────
        if (dto.getTicketSm() == null
                && (dto.getNumeroTicketExterne() == null || dto.getNumeroTicketExterne().isBlank()))
            throw new RuntimeException(
                    "Ticket obligatoire — sélectionnez un ticket interne ou saisissez un numéro SMAX");

        // ── Au moins une ligne ─────────────────────────────────────
        if (dto.getLignes() == null || dto.getLignes().isEmpty())
            throw new RuntimeException("La récupération doit contenir au moins une ligne");


        // ── Construction de l'entité ──────────────────────────────
        Recuperation r = new Recuperation();
        r.setGestionnaire(gestionnaire);
        r.setStatut(StatutRecuperation.Initiee);
        r.setDateRecuperation(LocalDate.now());
        r.setDateProchainRelance(LocalDateTime.now().plusHours(48));
        r.setNumeroRecuperation(genererNumeroRecuperation());

        TypeRecuperation type = dto.getTypeRecuperation() != null
                ? dto.getTypeRecuperation() : TypeRecuperation.DEPLACEMENT;
        r.setTypeRecuperation(type);

        // ── Destination selon le type ─────────────────────────────
        // DEPLACEMENT : un site destination est obligatoire.
        // RETOUR_STOCK : destination automatique depuis le stock d'origine — rien à saisir.
        if (type == TypeRecuperation.DEPLACEMENT) {
            if (dto.getSiteDestinationId() == null)
                throw new RuntimeException("Un site destination est obligatoire pour un déplacement");
            Site dest = siteRepo.findById(dto.getSiteDestinationId())
                    .orElseThrow(() -> new RuntimeException(
                            "Site destination non trouvé : " + dto.getSiteDestinationId()));
            r.setSiteDestination(dest);
        }
        // RETOUR_STOCK : siteDestination laissé null intentionnellement

        // ── Ticket ────────────────────────────────────────────────
        TicketSM ticket = null;
        if (dto.getTicketSm() != null) {
            ticket = ticketRepo.findById(dto.getTicketSm())
                    .orElseThrow(() -> new RuntimeException(
                            "Ticket non trouvé : " + dto.getTicketSm()));

            if (ticket.getStatut() == StatutTicket.en_cours) {
                Optional<Recuperation> recupActive = recuperationRepo
                        .findByTicketId(ticket.getId()).stream()
                        .filter(rc -> rc.getStatut() == StatutRecuperation.Initiee
                                || rc.getStatut() == StatutRecuperation.En_cours)
                        .findFirst();
                if (recupActive.isPresent())
                    throw new RecuperationConflictException(recupActive.get().getNumeroRecuperation());
            }

            if (ticket.getStatut() != StatutTicket.accepte
                    && ticket.getStatut() != StatutTicket.en_cours)
                throw new RuntimeException(
                        "Le ticket doit être en statut 'accepte' pour créer une récupération");

            r.setTicket(ticket);
        } else {
            String ext = dto.getNumeroTicketExterne().trim();
            recuperationRepo.findByNumeroTicketExterne(ext)
                    .filter(rc -> rc.getStatut() != StatutRecuperation.Annulee)
                    .ifPresent(rc -> {
                        throw new RecuperationConflictException(rc.getNumeroRecuperation());
                    });
            r.setNumeroTicketExterne(ext);
        }

        Recuperation saved = recuperationRepo.saveAndFlush(r);

        // ── Lignes ────────────────────────────────────────────────
        // Chaque ligne = un serielId → on résout le matériel.
        // Le site source est déduit directement depuis materiel.getSite().
        // On vérifie l'unicité des serielIds au sein de la même récupération.
        Set<String> serielIdsDuBatch = new HashSet<>();
        List<LigneRecuperation> lignes = new ArrayList<>();

        for (LigneRecuperationDTO ligneDto : dto.getLignes()) {
            String sid = ligneDto.getSerielId();
            if (sid == null || sid.isBlank())
                throw new RuntimeException("Chaque ligne doit avoir un numéro de série");

            sid = sid.trim();
            if (!serielIdsDuBatch.add(sid))
                throw new RuntimeException(
                        "Le numéro de série '" + sid + "' apparaît plusieurs fois dans la même récupération");

            // Résolution du matériel via serielId
            final String sidFinal = sid;
            Materiel mat = materielRepo.findBySerielId(sid)
                    .orElseThrow(() -> new RuntimeException(
                            "Matériel introuvable pour le serielId : " + sidFinal));

            // Le matériel doit être disponible (FONCTIONNEL)
            if (mat.getStatut() != StatutMateriel.FONCTIONNEL)
                throw new RuntimeException(
                        "Le matériel " + sid + " n'est pas disponible (statut : " + mat.getStatut() + ")");

            // Le matériel doit avoir un site assigné
            if (mat.getSite() == null)
                throw new RuntimeException("Le matériel " + sid + " n'a pas de site assigné");

            // Vérifier que ce matériel n'est pas déjà engagé dans une récupération active
            boolean dejàEngagé = ligneRepo.findAllByMateriel(mat).stream()
                    .anyMatch(l -> l.getRecuperation().getStatut() != StatutRecuperation.Receptionnee
                            && l.getRecuperation().getStatut() != StatutRecuperation.Annulee);
            if (dejàEngagé)
                throw new RuntimeException(
                        "Le matériel " + sidFinal + " est déjà engagé dans une récupération active");

            LigneRecuperation ligne = new LigneRecuperation();
            ligne.setRecuperation(saved);
            ligne.setMateriel(mat);
            // Site source non stocké : toujours déduit depuis mat.getSite()


            lignes.add(ligneRepo.saveAndFlush(ligne));
        }

        saved.getLignes().addAll(lignes);

        // ── Mise à jour statut ticket ─────────────────────────────
        final TicketSM ticketFinal = ticket;
        if (ticketFinal != null) {
            ticketFinal.setStatut(StatutTicket.en_cours);
            ticketRepo.save(ticketFinal);
        }

        Recuperation complete = recuperationRepo.findByIdWithLignes(saved.getId()).get();
        mailService.envoyerNotificationsCreation(complete);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
        return RecuperationDTO.fromEntity(complete);
    }

    // ══════════════════════════════════════════════════════════════
    //  PASSAGE EN COURS
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public RecuperationDTO passerEnCours(Integer id, Integer siteId) {
        Recuperation r = recuperationRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Récupération non trouvée"));

        if (r.getStatut() == StatutRecuperation.Annulee)
            throw new RuntimeException("Impossible de modifier une récupération annulée");
        if (r.getStatut() == StatutRecuperation.Receptionnee)
            throw new RuntimeException("La récupération est déjà réceptionnée");

        // Vérifier que le site appelant a bien des matériels dans cette récupération
        boolean aDesLignes = r.getLignes().stream()
                .anyMatch(l -> l.getMateriel().getSite() != null
                        && l.getMateriel().getSite().getId().equals(siteId));
        if (!aDesLignes)
            throw new RuntimeException("Ce site n'a aucune ligne dans cette récupération");

        if (r.getStatut() == StatutRecuperation.Initiee) {
            r.setStatut(StatutRecuperation.En_cours);
            recuperationRepo.save(r);

            for (LigneRecuperation ligne : r.getLignes()) {
                Materiel mat = ligne.getMateriel();
                mat.setStatut(StatutMateriel.EN_TRANSPORT);
                materielRepo.save(mat);
            }

            if (estInterSites(r)) {
                r.setStatut(StatutRecuperation.A_expedier);
                recuperationRepo.save(r);
                bonSortieService.genererBonSortiePourRecuperation(r);
                mailService.envoyerNotificationAExpedier(r);
            } else {
                mailService.envoyerNotificationEnCours(r);
            }
        }

        RecuperationDTO result = RecuperationDTO.fromEntity(recuperationRepo.save(r));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  CONFIRMER RÉCEPTION
    //  DEPLACEMENT    → matériel reste FONCTIONNEL, site mis à jour vers siteDestination
    //  RETOUR_STOCK   → matériel passe EN_STOCK, revient sur son site de stock d'origine,
    //                   le propriétaire (utilisateur) est mis à null
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public RecuperationDTO confirmerReception(Integer id, Integer utilisateurId,
                                              List<String> serielIdsSupplementaires) {
        Recuperation r = recuperationRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Récupération non trouvée"));

        Utilisateur utilisateur = utilisateurRepo.findById(utilisateurId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        // ── Autorisation : Correspondant_informatique OU Prestataire ──
        if (utilisateur.getRole() != Role.Correspondant_informatique
                && utilisateur.getRole() != Role.Prestataire)
            throw new RuntimeException(
                    "Seul un correspondant informatique ou un prestataire peut confirmer la réception");

        // ── Vérification cohérence rôle / type de récupération ────────
        // DEPLACEMENT        → Correspondant_informatique (site destination)
        // RETOUR_STOCK site  → Correspondant_informatique (site du stock d'origine)
        // RETOUR_STOCK fournisseur → Prestataire (fournisseur du stock d'origine)
        if (r.getTypeRecuperation() == TypeRecuperation.RETOUR_STOCK
                && utilisateur.getRole() == Role.Prestataire) {
            boolean aUneLigneChezCeFournisseur = r.getLignes().stream()
                    .anyMatch(l -> l.getMateriel().getStock() != null
                            && l.getMateriel().getStock().getFournisseur() != null
                            && l.getMateriel().getStock().getFournisseur().getId()
                            .equals(utilisateur.getFournisseur().getId()));
            if (!aUneLigneChezCeFournisseur)
                throw new RuntimeException(
                        "Ce prestataire n'a aucun matériel à réceptionner dans cette récupération");
        }

        if (r.getStatut() == StatutRecuperation.Annulee)
            throw new RuntimeException("Impossible de réceptionner une récupération annulée");
        if (r.getStatut() == StatutRecuperation.Receptionnee)
            throw new RuntimeException("La récupération est déjà réceptionnée");
        if (r.getStatut() == StatutRecuperation.A_expedier)
            throw new RuntimeException(
                    "Cette récupération est en attente d'expédition — le bon de sortie doit être validé");
        if (r.getStatut() != StatutRecuperation.En_cours
                && r.getStatut() != StatutRecuperation.Expedier)
            throw new RuntimeException(
                    "La réception ne peut être confirmée que depuis En_cours ou Expedier");

        Map<Integer, List<String>> serielIdsParLigne = new HashMap<>();

        for (LigneRecuperation ligne : r.getLignes()) {
            Materiel mat = ligne.getMateriel();

            switch (r.getTypeRecuperation()) {

                case DEPLACEMENT -> {
                    mat.setStatut(StatutMateriel.FONCTIONNEL);
                    if (r.getSiteDestination() != null)
                        mat.setSite(r.getSiteDestination());
                    materielRepo.save(mat);
                }

                case RETOUR_STOCK -> {
                    Stock stock = mat.getStock();
                    if (stock == null)
                        throw new RuntimeException(
                                "Aucun stock d'origine trouvé pour le matériel " + mat.getSerielId());

                    mat.setStatut(StatutMateriel.EN_STOCK);
                    mat.setUtilisateur(null);
                    mat.setLigneCommande(null);
                    mat.setStock(stock);

                    // Stock site  → on remet le matériel sur le site du stock d'origine
                    // Stock fournisseur → stock.getSite() est null,
                    //   on ne touche pas mat.getSite() pour éviter de le mettre à null
                    if (stock.getSite() != null)
                        mat.setSite(stock.getSite());

                    materielRepo.save(mat);
                    stockService.recalculerQteStock(stock);
                }
            }

            String sid = mat.getSerielId();
            serielIdsParLigne.put(ligne.getId(), sid != null ? List.of(sid) : List.of());
        }

        r.setCorrespondantReception(utilisateur);
        r.setStatut(StatutRecuperation.Receptionnee);
        r.setDateReception(LocalDate.now());
        recuperationRepo.save(r);

        if (r.getTicket() != null) {
            r.getTicket().setStatut(StatutTicket.traite);
            ticketRepo.save(r.getTicket());
        }

        mailService.envoyerNotificationsReception(r, serielIdsParLigne);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
        return RecuperationDTO.fromEntity(r);
    }

    // ══════════════════════════════════════════════════════════════
    //  ANNULATION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public RecuperationDTO annulerRecuperation(Integer id, Integer gestionnaireId, String motif) {
        Recuperation r = recuperationRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Récupération non trouvée"));

        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("Seul un gestionnaire de parc peut annuler une récupération");
        if (r.getStatut() == StatutRecuperation.Receptionnee)
            throw new RuntimeException("Impossible d'annuler une récupération déjà réceptionnée");
        if (r.getStatut() == StatutRecuperation.Annulee)
            throw new RuntimeException("La récupération est déjà annulée");

        Map<Integer, List<String>> serielIdsParLigne = new HashMap<>();
        for (LigneRecuperation ligne : r.getLignes()) {
            Materiel mat = ligne.getMateriel();
            String sid = mat.getSerielId();
            serielIdsParLigne.put(ligne.getId(), sid != null ? List.of(sid) : List.of());

            // Libérer le matériel : il reprend son statut FONCTIONNEL
            mat.setStatut(StatutMateriel.FONCTIONNEL);
            materielRepo.save(mat);
        }

        bonSortieService.annulerBonSortiePourRecuperation(r.getId());

        r.setStatut(StatutRecuperation.Annulee);
        recuperationRepo.save(r);

        if (r.getTicket() != null
                && r.getTicket().getStatut() == StatutTicket.en_cours) {
            r.getTicket().setStatut(StatutTicket.accepte);
            ticketRepo.save(r.getTicket());
        }

        mailService.envoyerNotificationsAnnulation(r, motif, serielIdsParLigne);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
        return RecuperationDTO.fromEntity(r);
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public void supprimerRecuperation(Integer id) {
        Recuperation r = recuperationRepo.findByIdWithLignes(id)
                .orElseThrow(() -> new RuntimeException("Récupération non trouvée : " + id));

        // Libérer les matériels si la récupération n'est pas encore terminée
        if (r.getStatut() != StatutRecuperation.Receptionnee
                && r.getStatut() != StatutRecuperation.Annulee) {
            for (LigneRecuperation ligne : r.getLignes()) {
                Materiel mat = ligne.getMateriel();
                mat.setStatut(StatutMateriel.FONCTIONNEL);
                materielRepo.save(mat);
            }
        }

        if (r.getTicket() != null
                && r.getTicket().getStatut() == StatutTicket.en_cours) {
            r.getTicket().setStatut(StatutTicket.accepte);
            ticketRepo.save(r.getTicket());
        }

        recuperationRepo.delete(r);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/recuperations", "refresh"));
    }

    // ══════════════════════════════════════════════════════════════
    //  SCHEDULER — relances
    // ══════════════════════════════════════════════════════════════

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void traiterRecuperationsExpirees() {
        List<Recuperation> aRelancer = recuperationRepo.findRecuperationsARelancer(LocalDateTime.now());
        for (Recuperation r : aRelancer) {
            mailService.envoyerNotificationsRelance(r);
            r.setDateProchainRelance(LocalDateTime.now().plusHours(48));
            recuperationRepo.save(r);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  STATISTIQUES
    // ══════════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        return Map.of(
                "total",        recuperationRepo.count(),
                "initiee",      recuperationRepo.countByStatut(StatutRecuperation.Initiee),
                "enCours",      recuperationRepo.countByStatut(StatutRecuperation.En_cours),
                "receptionnee", recuperationRepo.countByStatut(StatutRecuperation.Receptionnee),
                "annulee",      recuperationRepo.countByStatut(StatutRecuperation.Annulee)
        );
    }

    // ══════════════════════════════════════════════════════════════
    //  MÉTHODES PRIVÉES
    // ══════════════════════════════════════════════════════════════

    private String genererNumeroRecuperation() {
        LocalDateTime now = LocalDateTime.now();
        String datePart = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String prefix = "RC-" + datePart + "-%";

        List<Recuperation> derniere = recuperationRepo.findByNumeroPrefixOrderedDesc(
                prefix, PageRequest.of(0, 1));

        int prochainSeq = 1;
        if (!derniere.isEmpty()) {
            String dernierNumero = derniere.get(0).getNumeroRecuperation();
            String[] parts = dernierNumero.split("-");
            try {
                prochainSeq = Integer.parseInt(parts[parts.length - 1]) + 1;
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                prochainSeq = 1;
            }
        }
        return String.format("RC-%s-%04d", datePart, prochainSeq);
    }

    /**
     * Détermine si la récupération implique un mouvement inter-sites.
     * <p>
     * DEPLACEMENT : inter-sites si au moins un matériel provient d'un site
     *               différent du site destination.
     * RETOUR_STOCK : toujours considéré comme inter-sites car les matériels
     *                retournent vers leur site de stock d'origine.
     */
    private boolean estInterSites(Recuperation r) {
        if (r.getTypeRecuperation() == TypeRecuperation.RETOUR_STOCK)
            return true;

        // DEPLACEMENT : comparer le site actuel de chaque matériel avec le site destination
        if (r.getSiteDestination() == null) return false;
        return r.getLignes().stream()
                .filter(l -> l.getMateriel().getSite() != null)
                .anyMatch(l -> !l.getMateriel().getSite().getId()
                        .equals(r.getSiteDestination().getId()));
    }
}