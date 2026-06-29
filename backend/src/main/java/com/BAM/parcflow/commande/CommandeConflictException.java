package com.BAM.parcflow.commande;

public class CommandeConflictException extends RuntimeException {

    private final String numeroCommande;

    public CommandeConflictException(String numeroCommande) {
        super("COMMANDE_ACTIVE_EXISTS:" + numeroCommande);
        this.numeroCommande = numeroCommande;
    }

    public String getNumeroCommande() {
        return numeroCommande;
    }
}