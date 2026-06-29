package com.BAM.parcflow.commande;

public enum StatutCommande {
    Commandee,   // créée par le gestionnaire de parc
    En_cours,    // au moins un correspondant a commencé la préparation
    A_expedier,  // inter-sites, bon de sortie généré, en attente validation
    Expedier,    //  bon validé par agent sécurité, matériel en transit
    Livree,      // confirmée par le correspondant_direction
    Annulee      // annulée manuellement par le gestionnaire de parc
}