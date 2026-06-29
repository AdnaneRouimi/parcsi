package com.BAM.parcflow.utilisateur;


import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(UtilisateurRepository repo, PasswordEncoder passwordEncoder) {
        return args -> {
            if (repo.findByEmail("admin@parcflow.com").isEmpty()) {
                Utilisateur admin = new Utilisateur();
                admin.setNom("Admin");
                admin.setPrenom("System");
                admin.setEmail("admin@parcflow.com");
                admin.setPassword(passwordEncoder.encode("123456"));
                admin.setRole(Role.Admin);
                admin.setStatut(CompteStatut.ACTIF);

                repo.save(admin);

                System.out.println(" Admin créé avec mot de passe hashé !");
            }
        };
    }
}