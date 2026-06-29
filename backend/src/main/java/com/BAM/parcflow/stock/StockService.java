package com.BAM.parcflow.stock;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.fournisseur.Fournisseur;
import com.BAM.parcflow.fournisseur.FournisseurDTO;
import com.BAM.parcflow.fournisseur.FournisseurRepository;
import com.BAM.parcflow.materiel.Materiel;
import com.BAM.parcflow.materiel.MaterielRepository;
import com.BAM.parcflow.materiel.StatutMateriel;
import com.BAM.parcflow.modele.Modele;
import com.BAM.parcflow.modele.ModeleRepository;
import com.BAM.parcflow.site.Site;
import com.BAM.parcflow.site.SiteDTO;
import com.BAM.parcflow.site.SiteRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class StockService {

    private final StockRepository       repo;
    private final ModeleRepository      modeleRepo;
    private final SiteRepository        siteRepo;
    private final FournisseurRepository fournisseurRepo;
    private final MaterielRepository    materielRepo;
    private final ApplicationEventPublisher eventPublisher;

    public StockService(StockRepository repo,
                        ModeleRepository modeleRepo,
                        SiteRepository siteRepo,
                        FournisseurRepository fournisseurRepo,
                        MaterielRepository materielRepo,
                        ApplicationEventPublisher eventPublisher) {
        this.repo            = repo;
        this.modeleRepo      = modeleRepo;
        this.siteRepo        = siteRepo;
        this.fournisseurRepo = fournisseurRepo;
        this.materielRepo    = materielRepo;
        this.eventPublisher  = eventPublisher;
    }


    //  LECTURE


    public Page<StockDTO> getStocks(int page, int size, String sortBy, String direction) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        return repo.findAll(PageRequest.of(page, size, sort)).map(StockDTO::fromEntity);
    }

    public StockDTO getStockById(Integer id) {
        return repo.findById(id)
                .map(StockDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));
    }

    public Page<StockDTO> getStocksByModele(Integer modeleId, int page, int size) {
        Modele modele = modeleRepo.findById(modeleId)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + modeleId));
        return repo.findByModele(modele, PageRequest.of(page, size)).map(StockDTO::fromEntity);
    }

    public Page<StockDTO> getStocksBySite(int page, int size, String sortBy, String direction, Integer siteId, String search) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        String s = (search != null && !search.isBlank()) ? search : null;
        return repo.findBySiteWithSearch(siteId, s, pageable).map(StockDTO::fromEntity);
    }

    public Page<StockDTO> getStocksByFournisseur(int page, int size, String sortBy, String direction, Integer fournisseurId, String search) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        String s = (search != null && !search.isBlank()) ? search : null;
        return repo.findByFournisseurWithSearch(fournisseurId, s, pageable).map(StockDTO::fromEntity);
    }



    //  CRÉATION


    @Transactional
    public StockDTO addStock(Stock stock, Integer modeleId, Integer sourceId,
                             Integer fournisseurId, List<String> serielIds) {

        if (sourceId == null && fournisseurId == null)
            throw new RuntimeException("Un stock doit avoir une source (site) ou un fournisseur");
        if (stock.getQte() < 0)
            throw new RuntimeException("La quantité doit être un entier positif ou nul");
        if (stock.getQte() > 0) {
            if (serielIds == null || serielIds.isEmpty())
                throw new RuntimeException("Les serielIds sont obligatoires : veuillez fournir " + stock.getQte() + " numéro(s) de série");
            if (serielIds.size() != stock.getQte())
                throw new RuntimeException("Le nombre de serielIds (" + serielIds.size() + ") doit correspondre exactement à la quantité (" + stock.getQte() + ")");
            for (int i = 0; i < serielIds.size(); i++) {
                String sid = serielIds.get(i);
                if (sid == null || sid.isBlank())
                    throw new RuntimeException("Le serielId à la position " + (i + 1) + " est vide — tous les numéros de série sont obligatoires");
            }
        }

        Modele modele = modeleRepo.findById(modeleId)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + modeleId));
        stock.setModele(modele);

        // Vérification de doublon : modele + site
        if (sourceId != null) {
            if (repo.existsByModeleIdAndSiteId(modeleId, sourceId))
                throw new RuntimeException(
                        "Un stock pour ce modèle existe déjà dans ce site (modeleId=" + modeleId + ", siteId=" + sourceId + ")");
            Site source = siteRepo.findById(sourceId)
                    .orElseThrow(() -> new RuntimeException("Site source non trouvé avec l'ID: " + sourceId));
            stock.setSite(source);
        }

        // Vérification de doublon : modele + fournisseur
        if (fournisseurId != null) {
            if (repo.existsByModeleIdAndFournisseurId(modeleId, fournisseurId))
                throw new RuntimeException(
                        "Un stock pour ce modèle existe déjà chez ce fournisseur (modeleId=" + modeleId + ", fournisseurId=" + fournisseurId + ")");
            Fournisseur fournisseur = fournisseurRepo.findById(fournisseurId)
                    .orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + fournisseurId));
            stock.setFournisseur(fournisseur);
        }

        stock.setQteReservee(0);
        stock.recalculerDisponible();

        Stock saved = repo.save(stock);

        if (saved.getQte() > 0)
            creerMaterielsPourStock(saved, saved.getQte(), serielIds);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return StockDTO.fromEntity(saved);
    }

    private void creerMaterielsPourStock(Stock stock, int quantite, List<String> serielIds) {
        // serielIds est obligatoire : doit être fourni, complet et non vide
        if (serielIds == null || serielIds.isEmpty())
            throw new RuntimeException("Les serielIds sont obligatoires : veuillez fournir " + quantite + " numéro(s) de série");
        if (serielIds.size() != quantite)
            throw new RuntimeException("Le nombre de serielIds (" + serielIds.size() + ") doit correspondre exactement à la quantité (" + quantite + ")");
        for (int i = 0; i < serielIds.size(); i++) {
            String sid = serielIds.get(i);
            if (sid == null || sid.isBlank())
                throw new RuntimeException("Le serielId à la position " + (i + 1) + " est vide — tous les numéros de série sont obligatoires");
            if (materielRepo.existsBySerielId(sid))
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
        materielRepo.saveAll(materiels);
    }


    //  MISE À JOUR


    @Transactional
    public StockDTO updateStock(Integer id, Stock stock, Integer modeleId, Integer sourceId, Integer fournisseurId) {
        Stock existing = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));

        if (sourceId == null && fournisseurId == null)
            throw new RuntimeException("Un stock doit avoir une source (site) ou un fournisseur");
        if (stock.getQte() < 0)
            throw new RuntimeException("La quantité ne peut pas être négative");

        Integer effectiveModeleId = modeleId != null ? modeleId
                : (existing.getModele() != null ? existing.getModele().getId() : null);

        if (effectiveModeleId == null)
            throw new RuntimeException("Le modèle est obligatoire");

        // Vérification de doublon : modele + site (en excluant le stock courant)
        if (sourceId != null && repo.existsByModeleIdAndSiteIdExcluding(effectiveModeleId, sourceId, id))
            throw new RuntimeException(
                    "Un autre stock pour ce modèle existe déjà dans ce site (modeleId=" + effectiveModeleId + ", siteId=" + sourceId + ")");

        // Vérification de doublon : modele + fournisseur (en excluant le stock courant)
        if (fournisseurId != null && repo.existsByModeleIdAndFournisseurIdExcluding(effectiveModeleId, fournisseurId, id))
            throw new RuntimeException(
                    "Un autre stock pour ce modèle existe déjà chez ce fournisseur (modeleId=" + effectiveModeleId + ", fournisseurId=" + fournisseurId + ")");

        existing.setQte(stock.getQte());

        if (modeleId != null) {
            Modele modele = modeleRepo.findById(modeleId)
                    .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + modeleId));
            existing.setModele(modele);
        }

        existing.setSite(sourceId != null
                ? siteRepo.findById(sourceId).orElseThrow(() -> new RuntimeException("Site non trouvé avec l'ID: " + sourceId))
                : null);

        existing.setFournisseur(fournisseurId != null
                ? fournisseurRepo.findById(fournisseurId).orElseThrow(() -> new RuntimeException("Fournisseur non trouvé avec l'ID: " + fournisseurId))
                : null);

        existing.recalculerDisponible();

        StockDTO result = StockDTO.fromEntity(repo.save(existing));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return result;
    }


    /*
      Recalcule qte, qteReservee et qteDisponible d'un Stock
      À appeler chaque fois qu'un matériel change de statut.
     */
    @Transactional
    public void recalculerQteStock(Stock stock) {
        List<Materiel> materiels = materielRepo.findByStock(stock);

        int qteEnStock  = (int) materiels.stream()
                .filter(m -> m.getStatut() == StatutMateriel.EN_STOCK)
                .count();
        int qteReservee = (int) materiels.stream()
                .filter(m -> m.getStatut() == StatutMateriel.EN_RESERVE)
                .count();

        stock.setQte(qteEnStock + qteReservee);
        stock.setQteReservee(qteReservee);
        stock.setQteDisponible(qteEnStock);

        repo.save(stock);
    }

    @Transactional
    public void recalculerQteParModeleEtSite(Modele modele, Site site) {
        Stock stock = repo.findByModeleAndSite(modele, site)
                .orElseGet(() -> {
                    Stock s = new Stock();
                    s.setModele(modele);
                    s.setSite(site);
                    s.setQte(0);
                    s.setQteReservee(0);
                    s.setQteDisponible(0);
                    return repo.save(s);
                });
        recalculerQteStock(stock);
    }


    //  GESTION QUANTITÉ


    @Transactional
    public StockDTO ajouterQuantite(Integer id, int delta, List<String> serielIds) {
        Stock stock = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));
        if (delta <= 0) throw new RuntimeException("Le delta doit être positif");

        stock.setQte(stock.getQte() + delta);
        stock.recalculerDisponible();
        Stock saved = repo.save(stock);

        creerMaterielsPourStock(saved, delta, serielIds);

        StockDTO result = StockDTO.fromEntity(saved);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return result;
    }

    @Transactional
    public StockDTO retirerQuantite(Integer id, int delta, List<Integer> materielIds) {
        Stock stock = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));
        if (delta <= 0) throw new RuntimeException("Le delta doit être positif");

        if (materielIds == null || materielIds.isEmpty())
            throw new RuntimeException("Veuillez sélectionner " + delta + " matériel(s) à retirer");
        if (materielIds.size() != delta)
            throw new RuntimeException("Le nombre de matériels sélectionnés (" + materielIds.size() + ") doit correspondre au delta (" + delta + ")");

        int nouvelleQte = stock.getQte() - delta;
        if (nouvelleQte < 0)
            throw new RuntimeException("Stock insuffisant. Quantité disponible : " + stock.getQte());

        for (Integer materielId : materielIds) {
            Materiel m = materielRepo.findById(materielId)
                    .orElseThrow(() -> new RuntimeException("Matériel non trouvé : " + materielId));
            if (!m.getStock().getId().equals(id))
                throw new RuntimeException("Matériel #" + materielId + " n'appartient pas à ce stock");
            if (m.getStatut() != StatutMateriel.EN_STOCK)
                throw new RuntimeException("Matériel #" + materielId + " ne peut pas être retiré (statut : " + m.getStatut() + ")");

            // Retirer de la collection en mémoire AVANT la suppression
            stock.getMateriels().remove(m);
            m.setStock(null); // éviter la cascade inverse
            materielRepo.delete(m);
        }

        materielRepo.flush(); // forcer l'écriture avant le save du stock

        stock.setQte(nouvelleQte);
        stock.recalculerDisponible();
        StockDTO result = StockDTO.fromEntity(repo.save(stock));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return result;
    }

    // ══════════════════════════════════════════════════════════════
    //  SUPPRESSION
    // ══════════════════════════════════════════════════════════════

    @Transactional
    public void deleteStock(Integer id) {
        Stock stock = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));

        // Bloquer si des Matériels de ce stock sont déjà en service
        boolean hasActiveMateriels = materielRepo.findByStock(stock).stream()
                .anyMatch(m -> m.getStatut() != StatutMateriel.EN_STOCK);
        if (hasActiveMateriels)
            throw new RuntimeException(
                    "Impossible de supprimer : des matériels de ce stock sont déjà en service");

        // Supprimer les instances Materiel EN_STOCK avant le stock
        materielRepo.deleteAll(materielRepo.findByStock(stock));
        repo.deleteById(id);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
    }



    @Transactional
    public StockDTO resetStock(Integer id) {
        Stock stock = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Stock non trouvé avec l'ID: " + id));

        stock.setQteReservee(0);
        stock.recalculerDisponible(); // qteDisponible = qte - 0 = qte

        StockDTO result = StockDTO.fromEntity(repo.save(stock));
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return result;
    }


    @Transactional
    public int resetTousLesStocks() {
        List<Stock> tous = repo.findAll();
        for (Stock stock : tous) {
            stock.setQteReservee(0);
            stock.recalculerDisponible();
        }
        repo.saveAll(tous);
        eventPublisher.publishEvent(new DataChangedEvent("/topic/stocks", "refresh"));
        return tous.size();
    }

    // ══════════════════════════════════════════════════════════════
    //  DISPONIBILITÉ — utilisé par CommandeService à la création
    // ══════════════════════════════════════════════════════════════

    public List<SiteDTO> getSitesAvecStockSuffisant(Integer modeleId, int qte) {
        return repo.findByModeleId(modeleId).stream()
                .filter(s -> s.getSite() != null)
                .filter(s -> s.getQteDisponible() >= qte)
                .map(s -> SiteDTO.fromEntity(s.getSite()))
                .collect(Collectors.toList());
    }

    public List<FournisseurDTO> getFournisseursAvecStock(Integer modeleId, int qte) {
        return repo.findByModeleId(modeleId).stream()
                .filter(s -> s.getFournisseur() != null)
                .filter(s -> s.getQteDisponible() >= qte)
                .map(s -> FournisseurDTO.fromEntity(s.getFournisseur()))
                .collect(Collectors.toList());
    }



    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTopModelesByQte(int limit) {
        return repo.findTopModelesByQte(PageRequest.of(0, limit));
    }




    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalStocks",          repo.count());
        stats.put("totalQuantite",        repo.sumQte());
        stats.put("totalReservee",        repo.sumQteReservee());
        stats.put("totalDisponible",      repo.sumQteDisponible());
        stats.put("stocksParSite",        repo.countBySiteIsNotNull());
        stats.put("stocksParFournisseur", repo.countByFournisseurIsNotNull());
        stats.put("stocksCritiques",      repo.countByQteDisponible(0));

        return stats;
    }
}