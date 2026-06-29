package com.BAM.parcflow.ticket;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.recuperation.TypeRecuperation;
import com.BAM.parcflow.utilisateur.Role;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@Transactional
public class TicketService {

    private final TicketRepository ticketRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final ApplicationEventPublisher eventPublisher;

    private static final AtomicInteger ticketCompteur = new AtomicInteger(1);

    public TicketService(TicketRepository ticketRepo, UtilisateurRepository utilisateurRepo,
                         ApplicationEventPublisher eventPublisher) {
        this.ticketRepo      = ticketRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.eventPublisher  = eventPublisher;
    }

    // ==================== CRÉATION ====================

    @Transactional
    public TicketDTO creerTicket(TicketDTO dto) {
        Utilisateur demandeur = utilisateurRepo.findById(dto.getDemandeurId())
                .orElseThrow(() -> new RuntimeException("Demandeur non trouvé avec l'ID: " + dto.getDemandeurId()));

        if (demandeur.getRole() != Role.Demandeur)
            throw new RuntimeException("Seul un utilisateur de rôle Demandeur peut créer un ticket");

        TicketSM ticket = new TicketSM();
        ticket.setNumeroTicket(genererNumeroTicket());
        ticket.setDemandeur(demandeur);
        ticket.setType(dto.getType());
        ticket.setTitre(dto.getTitre());
        ticket.setDescription(dto.getDescription());
        ticket.setPriorite(dto.getPriorite());
        ticket.setStatut(StatutTicket.ouvert);

        appliquerSitesEtType(ticket, dto);

        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    // ==================== LECTURE ====================

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTickets(int page, int size, String sortBy, String direction,
                                      String search, String type, String statut) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasType   = type   != null && !type.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        TypeTicket   typeEnum   = hasType   ? TypeTicket.valueOf(type)     : null;
        StatutTicket statutEnum = hasStatut ? StatutTicket.valueOf(statut) : null;

        if (hasSearch && (hasType || hasStatut))
            return ticketRepo.searchAndFilterAll(search, typeEnum, statutEnum, pageable)
                    .map(TicketDTO::fromEntity);
        if (hasSearch)
            return ticketRepo.searchAll(search, pageable)
                    .map(TicketDTO::fromEntity);
        if (hasType || hasStatut)
            return ticketRepo.filterAll(typeEnum, statutEnum, pageable)
                    .map(TicketDTO::fromEntity);
        return ticketRepo.findAll(pageable).map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public TicketDTO getTicketById(Integer id) {
        return ticketRepo.findById(id)
                .map(TicketDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsByDemandeur(Integer demandeurId, int page, int size,
                                                 String search, String type, String statut) {
        Utilisateur demandeur = utilisateurRepo.findById(demandeurId)
                .orElseThrow(() -> new RuntimeException("Demandeur non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("dateCreation").descending());

        boolean hasSearch = search != null && !search.isBlank();
        boolean hasType   = type   != null && !type.isBlank();
        boolean hasStatut = statut != null && !statut.isBlank();

        TypeTicket   typeEnum   = hasType   ? TypeTicket.valueOf(type)     : null;
        StatutTicket statutEnum = hasStatut ? StatutTicket.valueOf(statut) : null;

        if (hasSearch && (hasType || hasStatut))
            return ticketRepo.searchAndFilterByDemandeur(demandeurId, search, typeEnum, statutEnum, pageable)
                    .map(TicketDTO::fromEntity);
        if (hasSearch)
            return ticketRepo.searchByDemandeur(demandeurId, search, pageable)
                    .map(TicketDTO::fromEntity);
        if (hasType || hasStatut)
            return ticketRepo.filterByDemandeur(demandeurId, typeEnum, statutEnum, pageable)
                    .map(TicketDTO::fromEntity);
        return ticketRepo.findByDemandeur(demandeur, pageable)
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsIncidentOuverts(int page, int size) {
        return ticketRepo.findByTypeAndStatut(
                        TypeTicket.incident, StatutTicket.ouvert,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsCommandeOuverts(int page, int size) {
        return ticketRepo.findByTypeAndStatut(
                        TypeTicket.commande, StatutTicket.ouvert,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsRecuperationOuverts(int page, int size) {
        return ticketRepo.findByTypeAndStatut(
                        TypeTicket.recuperation, StatutTicket.ouvert,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<TicketDTO> getTicketsRecuperationOuvertsList() {
        return ticketRepo.findByTypeAndStatut(TypeTicket.recuperation, StatutTicket.ouvert)
                .stream().map(TicketDTO::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsByCorrespondant(Integer correspondantId, int page, int size) {
        Utilisateur correspondant = utilisateurRepo.findById(correspondantId)
                .orElseThrow(() -> new RuntimeException("Correspondant non trouvé"));
        return ticketRepo.findByCorrespondant(correspondant,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsByGestionnaire(Integer gestionnaireId, int page, int size) {
        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        return ticketRepo.findByGestionnaire(gestionnaire,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<TicketDTO> getTicketsCommandeOuvertsList() {
        return ticketRepo.findByTypeAndStatut(TypeTicket.commande, StatutTicket.ouvert)
                .stream().map(TicketDTO::fromEntity).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<TicketDTO> getTicketsByStatut(StatutTicket statut, int page, int size) {
        return ticketRepo.findByStatut(statut,
                        PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(TicketDTO::fromEntity);
    }

    // ==================== MODIFICATION ====================

    @Transactional
    public TicketDTO modifierTicket(Integer id, TicketDTO dto) {
        TicketSM ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + id));

        if (ticket.getStatut() != StatutTicket.ouvert)
            throw new RuntimeException("Impossible de modifier un ticket dont le statut est: " + ticket.getStatut());

        if (dto.getType()        != null) ticket.setType(dto.getType());
        if (dto.getTitre()       != null) ticket.setTitre(dto.getTitre());
        if (dto.getDescription() != null) ticket.setDescription(dto.getDescription());
        if (dto.getPriorite()    != null) ticket.setPriorite(dto.getPriorite());

        appliquerSitesEtType(ticket, dto);

        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    // ==================== SUPPRESSION ====================

    @Transactional
    public void deleteTicket(Integer id) {
        TicketSM ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + id));

        if (ticket.getStatut() != StatutTicket.ouvert)
            throw new RuntimeException(
                    "Impossible de supprimer un ticket dont le statut est : " + ticket.getStatut()
                            + ". Seuls les tickets avec le statut 'ouvert' peuvent être supprimés.");

        ticketRepo.deleteById(id);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
    }

    // ==================== ACTIONS MÉTIER ====================

    @Transactional
    public TicketDTO accepterParCorrespondant(Integer ticketId, Integer correspondantId, String commentaire) {
        TicketSM ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + ticketId));

        if (ticket.getType() != TypeTicket.incident)
            throw new RuntimeException("Seul un ticket de type incident peut être accepté par le correspondant");
        if (ticket.getStatut() != StatutTicket.ouvert)
            throw new RuntimeException("Le ticket doit être ouvert pour être accepté");

        Utilisateur correspondant = utilisateurRepo.findById(correspondantId)
                .orElseThrow(() -> new RuntimeException("Correspondant non trouvé avec l'ID: " + correspondantId));

        if (correspondant.getRole() != Role.Correspondant_informatique)
            throw new RuntimeException("Seul un correspondant informatique peut accepter un ticket incident");

        ticket.setCorrespondant(correspondant);
        ticket.setStatut(StatutTicket.accepte);
        ticket.setCommentaireCorrespondant(commentaire);
        ticket.setDateTraitement(LocalDateTime.now());

        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    @Transactional
    public TicketDTO accepterParGestionnaire(Integer ticketId, Integer gestionnaireId) {
        TicketSM ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + ticketId));

        if (ticket.getType() != TypeTicket.commande && ticket.getType() != TypeTicket.recuperation)
            throw new RuntimeException("Seul un ticket de type commande ou récupération peut être accepté par le gestionnaire");
        if (ticket.getStatut() != StatutTicket.ouvert)
            throw new RuntimeException("Le ticket doit être ouvert pour être accepté");

        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé avec l'ID: " + gestionnaireId));

        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("Seul un gestionnaire de parc peut accepter un ticket commande");

        ticket.setGestionnaire(gestionnaire);
        ticket.setStatut(StatutTicket.accepte);
        ticket.setDateTraitement(LocalDateTime.now());

        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    @Transactional
    public TicketDTO refuser(Integer ticketId, Integer acteurId, String commentaire) {
        TicketSM ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + ticketId));

        if (ticket.getStatut() != StatutTicket.ouvert)
            throw new RuntimeException("Le ticket doit être ouvert pour être refusé");
        if (commentaire == null || commentaire.isBlank())
            throw new RuntimeException("Un commentaire est obligatoire pour refuser un ticket");

        Utilisateur acteur = utilisateurRepo.findById(acteurId)
                .orElseThrow(() -> new RuntimeException("Acteur non trouvé avec l'ID: " + acteurId));

        if (ticket.getType() == TypeTicket.incident
                && acteur.getRole() != Role.Correspondant_informatique)
            throw new RuntimeException("Seul un correspondant informatique peut refuser un ticket incident");
        if ((ticket.getType() == TypeTicket.commande || ticket.getType() == TypeTicket.recuperation)
                && acteur.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("Seul un gestionnaire peut refuser un ticket commande ou récupération");

        ticket.setStatut(StatutTicket.refuse);
        ticket.setCommentaireCorrespondant(commentaire);
        ticket.setDateCloture(LocalDateTime.now());

        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    @Transactional
    public TicketDTO passerEnCours(Integer id) {
        TicketSM ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + id));

        if (ticket.getStatut() != StatutTicket.accepte)
            throw new RuntimeException("Le ticket doit être accepté avant de passer en cours");
        if (ticket.getType() == TypeTicket.incident && ticket.getGestionnaire() == null)
            throw new RuntimeException("Le gestionnaire doit être assigné avant de passer en cours");

        ticket.setStatut(StatutTicket.en_cours);
        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    @Transactional
    public TicketDTO assignerGestionnaireIncident(Integer ticketId, Integer gestionnaireId) {
        TicketSM ticket = ticketRepo.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + ticketId));

        if (ticket.getType() != TypeTicket.incident)
            throw new RuntimeException("Cette action concerne uniquement les tickets incident");
        if (ticket.getStatut() != StatutTicket.accepte)
            throw new RuntimeException("Le ticket doit être accepté pour assigner un gestionnaire");

        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé avec l'ID: " + gestionnaireId));

        if (gestionnaire.getRole() != Role.Gestionnaire_parc)
            throw new RuntimeException("Seul un gestionnaire de parc peut être assigné");

        ticket.setGestionnaire(gestionnaire);
        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    @Transactional
    public TicketDTO marquerTraite(Integer id) {
        TicketSM ticket = ticketRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket non trouvé avec l'ID: " + id));

        if (ticket.getStatut() != StatutTicket.en_cours)
            throw new RuntimeException("Le ticket doit être en cours pour être marqué traité");

        ticket.setStatut(StatutTicket.traite);
        ticket.setDateCloture(LocalDateTime.now());
        TicketDTO result = TicketDTO.fromEntity(ticketRepo.save(ticket));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/tickets", "refresh"));
        return result;
    }

    public List<TicketDTO> getTicketsAcceptesParGestionnaire(Integer gestionnaireId) {
        Utilisateur gestionnaire = utilisateurRepo.findById(gestionnaireId)
                .orElseThrow(() -> new RuntimeException("Gestionnaire non trouvé"));
        return ticketRepo.findByGestionnaireAndStatutAndTypeIn(
                        gestionnaire, StatutTicket.accepte, List.of(TypeTicket.commande, TypeTicket.recuperation))
                .stream().map(TicketDTO::fromEntity).collect(Collectors.toList());
    }

    // ==================== STATISTIQUES ====================

    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total",         ticketRepo.count());
        stats.put("ouverts",       ticketRepo.countByStatut(StatutTicket.ouvert));
        stats.put("acceptes",      ticketRepo.countByStatut(StatutTicket.accepte));
        stats.put("enCours",       ticketRepo.countByStatut(StatutTicket.en_cours));
        stats.put("traites",       ticketRepo.countByStatut(StatutTicket.traite));
        stats.put("refuses",       ticketRepo.countByStatut(StatutTicket.refuse));
        stats.put("commandes",     ticketRepo.countByType(TypeTicket.commande));
        stats.put("incidents",     ticketRepo.countByType(TypeTicket.incident));
        stats.put("recuperations", ticketRepo.countByType(TypeTicket.recuperation));
        return stats;
    }

    // ==================== MÉTHODES PRIVÉES ====================

    /*
      Applique la validation et l'affectation des champs site/typeRecuperation
      selon le type du ticket. Utilisé à la création et à la modification.
     */
    private void appliquerSitesEtType(TicketSM ticket, TicketDTO dto) {
        TypeTicket type = ticket.getType();

        if (type == TypeTicket.commande || type == TypeTicket.incident) {
            if (dto.getSiteDestination() == null || dto.getSiteDestination().isBlank())
                throw new RuntimeException(
                        "Le site est obligatoire pour un ticket de type " + type);
            ticket.setSiteDestination(dto.getSiteDestination());
            ticket.setTypeRecuperation(null);   // non applicable

        } else if (type == TypeTicket.recuperation) {
            if (dto.getTypeRecuperation() == null)
                throw new RuntimeException(
                        "Le type de récupération est obligatoire (DEPLACEMENT ou RETOUR_STOCK)");

            ticket.setTypeRecuperation(dto.getTypeRecuperation());

            if (dto.getTypeRecuperation() == TypeRecuperation.DEPLACEMENT) {
                if (dto.getSiteDestination() == null || dto.getSiteDestination().isBlank())
                    throw new RuntimeException(
                            "Le site destination est obligatoire pour une récupération de type DEPLACEMENT");
                ticket.setSiteDestination(dto.getSiteDestination());

            } else {
                // RETOUR_STOCK — destination calculée automatiquement, aucun site à saisir
                ticket.setSiteDestination(null);
            }

        } else {
            ticket.setSiteDestination(null);
            ticket.setTypeRecuperation(null);
        }
    }

    private String genererNumeroTicket() {
        LocalDateTime now = LocalDateTime.now();
        String datePart = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String prefix = "TK-" + datePart + "-%";

        List<TicketSM> derniere = ticketRepo.findByNumeroPrefixOrderedDesc(
                prefix, PageRequest.of(0, 1));

        int prochainSeq = 1;
        if (!derniere.isEmpty()) {
            String dernierNumero = derniere.get(0).getNumeroTicket();
            String[] parts = dernierNumero.split("-");
            prochainSeq = Integer.parseInt(parts[parts.length - 1]) + 1;
        }
        return String.format("TK-%s-%03d", datePart, prochainSeq);
    }
}