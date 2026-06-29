package com.BAM.parcflow.recuperation;

/*
 Levée lorsqu'une récupération active existe déjà pour le même ticket.
 */
public class RecuperationConflictException extends RuntimeException {

    private final String numeroExistant;

    public RecuperationConflictException(String numeroExistant) {
        super("Une récupération active existe déjà pour ce ticket : " + numeroExistant);
        this.numeroExistant = numeroExistant;
    }

    public String getNumeroExistant() {
        return numeroExistant;
    }
}