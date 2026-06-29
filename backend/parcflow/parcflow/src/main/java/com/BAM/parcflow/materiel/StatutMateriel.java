package com.BAM.parcflow.materiel;

public enum StatutMateriel {
    /** Le matériel est disponible dans le stock, prêt à être commandé */
    EN_STOCK,

    /*
      Le gestionnaire a explicitement choisi cette instance lors de la création d'une commande. La réservation est levée à la livraison (→ FONCTIONNEL) ou à l'annulation (→ EN_STOCK).
     */
    EN_RESERVE,

    /* Livré et en service chez un utilisateur / sur un site */
    FONCTIONNEL,

    /* En cours de réparation */
    EN_MAINTENANCE,

    /* En cours de recuperation */
    EN_TRANSPORT,

    /* Retiré définitivement du parc */
    REFORME
}