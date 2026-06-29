package com.BAM.parcflow.utilisateur;

public enum MiniRole {
    Standard,                  // gestionnaire normal (défaut)
    Approbateur_departement, // niveau 1 — valide les bons de sortie
    Approbateur_direction    // niveau 2 — valide après niv 1
}