package com.BAM.parcflow.recuperation;


public enum StatutRecuperation {

    /* Récupération créée, en attente de prise en charge. */
    Initiee,

    /* En cours de traitement. */
    En_cours,

    /*
      Inter-sites : bon de sortie généré, matériel en attente d'expédition depuis le site source.
     */
    A_expedier,

    /* Matériel expédié depuis le site source. */
    Expedier,

    /* Récupération terminée — matériel réceptionné au site destination. */
    Receptionnee,

    /* Récupération annulée. */
    Annulee
}