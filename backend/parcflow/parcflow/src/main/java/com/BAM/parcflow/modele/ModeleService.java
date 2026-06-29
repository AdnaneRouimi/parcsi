package com.BAM.parcflow.modele;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.stock.StockRepository;
import com.BAM.parcflow.typemateriel.TypeMateriel;
import com.BAM.parcflow.typemateriel.TypeMaterielRepository;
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
public class ModeleService {

    private final ModeleRepository repo;
    private final TypeMaterielRepository typeRepo;
    private final StockRepository stockRepo;
    private final ApplicationEventPublisher eventPublisher;

    public ModeleService(ModeleRepository repo,
                         TypeMaterielRepository typeRepo,
                         StockRepository stockRepo,
                         ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.typeRepo = typeRepo;
        this.stockRepo = stockRepo;
        this.eventPublisher = eventPublisher;
    }

    // ── Lecture ────────────────────────────────────────────────────

    public Page<ModeleDTO> getModeles(int page, int size, String sortBy, String direction, String search, Integer typeId) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        boolean hasSearch = search != null && !search.isBlank();
        boolean hasType   = typeId != null;

        if (hasSearch || hasType)
            return repo.searchModeles(hasSearch ? search : null, hasType ? typeId : null, pageable)
                    .map(ModeleDTO::fromEntity);
        return repo.findAll(pageable).map(ModeleDTO::fromEntity);
    }

    public ModeleDTO getModeleById(Integer id) {
        return repo.findById(id)
                .map(ModeleDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + id));
    }

    public List<ModeleDTO> getModelesByNom(String nom) {
        return repo.findByNomContainingIgnoreCase(nom)
                .stream()
                .map(ModeleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    public Page<ModeleDTO> getModelesByType(Integer typeId, int page, int size) {
        TypeMateriel type = typeRepo.findById(typeId)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + typeId));
        Pageable pageable = PageRequest.of(page, size, Sort.by("nom").ascending());
        return repo.findByType(type, pageable).map(ModeleDTO::fromEntity);
    }

    // ── Création ───────────────────────────────────────────────────

    @Transactional
    public ModeleDTO addModele(Modele modele, Integer typeId) {
        TypeMateriel type = typeRepo.findById(typeId)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + typeId));

        if (repo.existsByNomAndType(modele.getNom(), type))
            throw new RuntimeException("Un modèle avec ce nom existe déjà pour ce type");

        modele.setType(type);
        ModeleDTO result = ModeleDTO.fromEntity(repo.save(modele));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
        return result;
    }

    // ── Mise à jour ────────────────────────────────────────────────

    @Transactional
    public ModeleDTO updateModele(Integer id, Modele modele, Integer typeId) {
        Modele existing = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + id));

        TypeMateriel type = typeRepo.findById(typeId)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + typeId));

        if (!existing.getNom().equals(modele.getNom()) || !existing.getType().getId().equals(typeId)) {
            if (repo.existsByNomAndType(modele.getNom(), type))
                throw new RuntimeException("Un modèle avec ce nom existe déjà pour ce type");
        }

        existing.setNom(modele.getNom());
        existing.setType(type);
        ModeleDTO result = ModeleDTO.fromEntity(repo.save(existing));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
        return result;
    }

    // ── Suppression ────────────────────────────────────────────────

    public int countStocksLies(Integer modeleId) {
        Modele modele = repo.findById(modeleId)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + modeleId));
        return stockRepo.findByModele(modele).size();
    }

    @Transactional
    public void deleteModele(Integer id) {
        Modele modele = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Modèle non trouvé avec l'ID: " + id));

        int nbStocks = stockRepo.findByModele(modele).size();
        if (nbStocks > 0)
            throw new RuntimeException(
                    "Impossible de supprimer le modèle '" + modele.getNom() + "' : "
                            + nbStocks + " entrée(s) de stock y sont encore rattachées."
            );

        repo.delete(modele);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
    }
}