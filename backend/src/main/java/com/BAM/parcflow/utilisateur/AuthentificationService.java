package com.BAM.parcflow.utilisateur;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class AuthentificationService {

    private final UtilisateurRepository repo;
    private final PasswordEncoder passwordEncoder;

    public AuthentificationService(UtilisateurRepository repo, PasswordEncoder passwordEncoder) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
    }


    public Optional<UtilisateurDTO> login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }


        Utilisateur user = repo.findByEmailWithRelations(email.trim().toLowerCase()).orElse(null);

        if (user == null) {
            return Optional.empty();
        }


        if (user.getStatut() != CompteStatut.ACTIF) {
            throw new CompteInactifException("Votre compte n'est pas activé.");
        }


        if (!passwordEncoder.matches(password, user.getPassword())) {
            return Optional.empty();
        }

        return Optional.of(UtilisateurDTO.fromEntity(user));
    }
}