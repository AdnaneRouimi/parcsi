package com.BAM.parcflow.materiel;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.modele.ModeleRepository;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.site.SiteRepository;
import com.BAM.parcflow.stock.Stock;
import com.BAM.parcflow.stock.StockRepository;
import com.BAM.parcflow.utilisateur.Utilisateur;
import com.BAM.parcflow.utilisateur.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class MaterielService {

    // Statuts visibles dans la vue gestionnaire (parc global).
    private static final List<StatutMateriel> STATUTS_GESTIONNAIRE = List.of(
            StatutMateriel.FONCTIONNEL,
            StatutMateriel.EN_MAINTENANCE,
            StatutMateriel.REFORME
    );

    private static final List<StatutMateriel> STATUTS_EXCLUS_GESTIONNAIRE = List.of(
            StatutMateriel.EN_STOCK,
            StatutMateriel.EN_RESERVE
    );

    private final MaterielRepository     repo;
    private final StockRepository        stockRepo;
    private final ModeleRepository       modeleRepo;
    private final SiteRepository         siteRepo;
    private final UtilisateurRepository  utilisateurRepo;
    private final ApplicationEventPublisher eventPublisher;

    public MaterielService(MaterielRepository repo,
                           StockRepository stockRepo,
                           ModeleRepository modeleRepo,
                           SiteRepository siteRepo,
                           UtilisateurRepository utilisateurRepo,
                           ApplicationEventPublisher eventPublisher) {
        this.repo            = repo;
        this.stockRepo       = stockRepo;
        this.modeleRepo      = modeleRepo;
        this.siteRepo        = siteRepo;
        this.utilisateurRepo = utilisateurRepo;
        this.eventPublisher  = eventPublisher;
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE — vue gestionnaire (parc global)
    // ══════════════════════════════════════════════════════════════

    /*
      Tous les matériels actifs du parc (FONCTIONNEL + EN_MAINTENANCE + REFORME).
     */
    public Page<MaterielDTO> getAllMaterielsGestionnaire(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        List<StatutMateriel> exclus = List.of(StatutMateriel.EN_STOCK, StatutMateriel.EN_RESERVE);

        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            return repo.searchGestionnaire(search, exclus, pageable)
                    .map(MaterielDTO::fromEntity);
        }
        return repo.findByStatutNotIn(exclus, pageable)
                .map(MaterielDTO::fromEntity);
    }

    /*
      Matériels actifs filtrés par un statut précis.
     */
    @Transactional(readOnly = true)
    public Page<MaterielDTO> getMaterielsByStatutGestionnaire(StatutMateriel statut,
                                                              int page, int size,
                                                              String search) {
        List<StatutMateriel> actifs = List.of(
                StatutMateriel.FONCTIONNEL,
                StatutMateriel.EN_MAINTENANCE,
                StatutMateriel.REFORME);
        if (!actifs.contains(statut)) {
            throw new RuntimeException("Statut non autorisé pour la vue gestionnaire : " + statut);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        boolean hasSearch = search != null && !search.isBlank();
        if (hasSearch) {
            return repo.searchGestionnaireByStatut(search, List.of(statut), pageable)
                    .map(MaterielDTO::fromEntity);
        }
        return repo.findByStatutIn(List.of(statut), pageable)
                .map(MaterielDTO::fromEntity);
    }

    // ══════════════════════════════════════════════════════════════
    //  LECTURE — usage interne / autres vues
    // ══════════════════════════════════════════════════════════════

    /*
     Instances d'un stock filtrées par statuts — vue admin drawer.
     */
    public Page<MaterielDTO> getMaterielsByStockEtStatuts(
            Integer stockId, List<StatutMateriel> statuts, int page, int size) {
        Stock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Stock introuvable : " + stockId));
        Pageable pageable = PageRequest.of(page, size);
        return repo.findByStockAndStatutIn(stock, statuts, pageable)
                .map(MaterielDTO::fromEntity);
    }


    @Transactional(readOnly = true)
    public Page<MaterielDTO> getMaterielsByStock(Integer stockId, int page, int size) {
        Stock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé : " + stockId));
        return repo.findByStock(stock, PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(MaterielDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<MaterielDTO> getMaterielsByStockEtStatut(Integer stockId, StatutMateriel statut,
                                                         int page, int size) {
        Stock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé : " + stockId));
        return repo.findByStockAndStatut(stock, statut, PageRequest.of(page, size))
                .map(MaterielDTO::fromEntity);
    }


    @Transactional(readOnly = true)
    public Page<MaterielDTO> getAllMateriels(int page, int size) {
        return repo.findAll(PageRequest.of(page, size, Sort.by("dateCreation").descending()))
                .map(MaterielDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<MaterielDTO> getMaterielsByStatut(StatutMateriel statut, int page, int size) {
        return repo.findByStatut(statut, PageRequest.of(page, size))
                .map(MaterielDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public MaterielDTO getMaterielById(Integer id) {
        return repo.findById(id)
                .map(MaterielDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + id));
    }

    @Transactional(readOnly = true)
    public Page<MaterielDTO> getMaterielsBySite(Integer siteId, StatutMateriel statut,
                                                int page, int size, String search) {
        Site site = siteRepo.findById(siteId)
                .orElseThrow(() -> new RuntimeException("Site non trouvé"));
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        List<StatutMateriel> exclus = List.of(StatutMateriel.EN_STOCK, StatutMateriel.EN_RESERVE);

        boolean hasSearch = search != null && !search.isBlank();

        if (statut != null) {
            if (hasSearch) {
                return repo.searchBySiteAndStatut(site, search, statut, pageable)
                        .map(MaterielDTO::fromEntity);
            }
            return repo.findBySiteAndStatut(site, statut, pageable)
                    .map(MaterielDTO::fromEntity);
        }
        if (hasSearch) {
            return repo.searchBySite(site, search, exclus, pageable)
                    .map(MaterielDTO::fromEntity);
        }
        return repo.findBySiteAndStatutNotIn(site, exclus, pageable)
                .map(MaterielDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public MaterielDTO rechercherParSerielId(String serielId) {
        return repo.findBySerielId(serielId)
                .map(MaterielDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : serielId=" + serielId));
    }

    // ══════════════════════════════════════════════════════════════
    //  CRÉATION — appelé depuis StockService lors de addStock / ajouterQuantite
    //  Crée N instances Materiel pour un stock donné.
    //  Les serielIds sont obligatoires.
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public List<MaterielDTO> creerInstancesStock(Integer stockId,
                                                 int quantite,
                                                 List<String> serielIds) {
        Stock stock = stockRepo.findById(stockId)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé : " + stockId));

        if (serielIds == null || serielIds.isEmpty())
            throw new RuntimeException("Les serielIds sont obligatoires : veuillez fournir " + quantite + " numéro(s) de série");
        if (serielIds.size() != quantite)
            throw new RuntimeException("Le nombre de serielIds (" + serielIds.size() + ") doit correspondre exactement à la quantité (" + quantite + ")");
        for (int i = 0; i < serielIds.size(); i++) {
            String sid = serielIds.get(i);
            if (sid == null || sid.isBlank())
                throw new RuntimeException("Le serielId à la position " + (i + 1) + " est vide — tous les numéros de série sont obligatoires");
            if (repo.existsBySerielId(sid))
                throw new RuntimeException("SerielId déjà existant : " + sid);
        }

        List<Materiel> materiels = new ArrayList<>();
        for (int i = 0; i < quantite; i++) {
            Materiel m = new Materiel();
            m.setModele(stock.getModele());
            m.setStock(stock);
            m.setSite(stock.getSite());
            m.setStatut(StatutMateriel.EN_STOCK);
            m.setSerielId(serielIds.get(i));
            materiels.add(m);
        }

        List<MaterielDTO> result = repo.saveAll(materiels).stream()
                .map(MaterielDTO::fromEntity)
                .collect(Collectors.toList());
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  RÉCEPTION D'UN MATÉRIEL
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public MaterielDTO recevoirMateriel(ReceptionMaterielRequest req) {
        if (req.getMaterielId() == null)
            throw new RuntimeException("materielId est obligatoire");

        Materiel materiel = repo.findById(req.getMaterielId())
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + req.getMaterielId()));

        if (materiel.getStatut() != StatutMateriel.EN_STOCK)
            throw new RuntimeException(
                    "Ce matériel n'est pas en stock (statut actuel : " + materiel.getStatut() + ")");

        if (req.getSerielId() != null && !req.getSerielId().isBlank()) {
            if (materiel.getSerielId() == null) {
                if (repo.existsBySerielId(req.getSerielId()))
                    throw new RuntimeException("SerielId déjà utilisé : " + req.getSerielId());
                materiel.setSerielId(req.getSerielId());
            }
        }

        materiel.setStatut(StatutMateriel.FONCTIONNEL);
        materiel.setDateMiseEnService(LocalDateTime.now());

        if (req.getSiteDestinationId() != null) {
            Site site = siteRepo.findById(req.getSiteDestinationId())
                    .orElseThrow(() -> new RuntimeException("Site non trouvé : " + req.getSiteDestinationId()));
            materiel.setSite(site);
        }

        if (req.getUtilisateurId() != null) {
            Utilisateur user = utilisateurRepo.findById(req.getUtilisateurId())
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + req.getUtilisateurId()));
            materiel.setUtilisateur(user);
        }

        if (materiel.getStock() != null) {
            Stock stock = materiel.getStock();
            stock.setQte(Math.max(0, stock.getQte() - 1));
            stock.setQteReservee(Math.max(0, stock.getQteReservee() - 1));
            stock.recalculerDisponible();
            stockRepo.save(stock);
        }

        MaterielDTO result = MaterielDTO.fromEntity(repo.save(materiel));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  COMPLÉTER UN SERIEL ID MANQUANT
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public MaterielDTO saisirSerielId(Integer id, String serielId) {
        if (serielId == null || serielId.isBlank())
            throw new RuntimeException("Le serielId ne peut pas être vide");
        if (repo.existsBySerielId(serielId))
            throw new RuntimeException("SerielId déjà utilisé : " + serielId);

        Materiel m = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + id));
        m.setSerielId(serielId);
        MaterielDTO result = MaterielDTO.fromEntity(repo.save(m));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  CHANGER STATUT
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public MaterielDTO changerStatut(Integer id, StatutMateriel nouveauStatut) {
        Materiel m = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + id));

        m.setStatut(nouveauStatut);

        if (nouveauStatut == StatutMateriel.REFORME)
            m.setDateReforme(LocalDateTime.now());

        if (nouveauStatut == StatutMateriel.FONCTIONNEL && m.getDateMiseEnService() == null)
            m.setDateMiseEnService(LocalDateTime.now());

        MaterielDTO result = MaterielDTO.fromEntity(repo.save(m));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  MOUVEMENT — changer le site d'un matériel
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public MaterielDTO deplacerVers(Integer id, Integer siteDestinationId) {
        Materiel m = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + id));
        Site site = siteRepo.findById(siteDestinationId)
                .orElseThrow(() -> new RuntimeException("Site non trouvé : " + siteDestinationId));
        m.setSite(site);
        MaterielDTO result = MaterielDTO.fromEntity(repo.save(m));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  AFFECTER À UN UTILISATEUR
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public MaterielDTO affecterUtilisateur(Integer id, Integer utilisateurId) {
        Materiel m = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + id));
        Utilisateur user = utilisateurRepo.findById(utilisateurId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé : " + utilisateurId));
        m.setUtilisateur(user);
        MaterielDTO result = MaterielDTO.fromEntity(repo.save(m));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public void deleteMateriel(Integer id) {
        if (!repo.existsById(id))
            throw new RuntimeException("Matériel non trouvé : " + id);
        repo.deleteById(id);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/materiels", "refresh"));
    }
}