package com.BAM.parcflow.typemateriel;

import com.BAM.parcflow.config.DataChangedEvent;
import com.BAM.parcflow.modele.ModeleRepository;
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
public class TypeMaterielService {

    private final TypeMaterielRepository repo;
    private final ModeleRepository modeleRepo;
    private final ApplicationEventPublisher eventPublisher;

    public TypeMaterielService(TypeMaterielRepository repo,
                               ModeleRepository modeleRepo,
                               ApplicationEventPublisher eventPublisher) {
        this.repo = repo;
        this.modeleRepo = modeleRepo;
        this.eventPublisher = eventPublisher;
    }

    // ── Lecture ────────────────────────────────────────────────────

    public Page<TypeMaterielDTO> getTypes(int page, int size, String sortBy, String direction, String search) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        if (search != null && !search.isBlank())
            return repo.searchTypes(search, pageable).map(TypeMaterielDTO::fromEntity);
        return repo.findAll(pageable).map(TypeMaterielDTO::fromEntity);
    }

    public TypeMaterielDTO getTypeById(Integer id) {
        return repo.findById(id)
                .map(TypeMaterielDTO::fromEntity)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + id));
    }

    public List<TypeMaterielDTO> getTypesByNom(String nom) {
        return repo.findByNomContainingIgnoreCase(nom)
                .stream()
                .map(TypeMaterielDTO::fromEntity)
                .collect(Collectors.toList());
    }

    // ── Création ───────────────────────────────────────────────────

    @Transactional
    public TypeMaterielDTO addType(TypeMateriel type) {
        if (repo.existsByNom(type.getNom()))
            throw new RuntimeException("Un type de matériel avec ce nom existe déjà");

        TypeMaterielDTO result = TypeMaterielDTO.fromEntity(repo.save(type));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
        return result;
    }

    // ── Mise à jour ────────────────────────────────────────────────

    @Transactional
    public TypeMaterielDTO updateType(Integer id, TypeMateriel type) {
        TypeMateriel existing = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + id));

        if (!existing.getNom().equals(type.getNom()) && repo.existsByNom(type.getNom()))
            throw new RuntimeException("Un type de matériel avec ce nom existe déjà");

        existing.setNom(type.getNom());

        TypeMaterielDTO result = TypeMaterielDTO.fromEntity(repo.save(existing));

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
        return result;
    }

    // ── Suppression ────────────────────────────────────────────────

    public int countModelesLies(Integer typeId) {
        TypeMateriel type = repo.findById(typeId)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + typeId));
        return modeleRepo.findByType(type).size();
    }

    @Transactional
    public void deleteType(Integer id) {
        TypeMateriel type = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("TypeMateriel non trouvé avec l'ID: " + id));

        int nbModeles = modeleRepo.findByType(type).size();
        if (nbModeles > 0)
            throw new RuntimeException(
                    "Impossible de supprimer le type '" + type.getNom() + "' : "
                            + nbModeles + " modèle(s) y sont encore rattaché(s). "
                            + "Veuillez d'abord supprimer ou réaffecter ces modèles."
            );

        repo.delete(type);

        eventPublisher.publishEvent(new DataChangedEvent("/topic/catalogues", "refresh"));
    }
}